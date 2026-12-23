package top.hugstars.phonestatus

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.delay
import top.hugstars.phonestatus.collect.CollectSnapshot
import top.hugstars.phonestatus.collect.StatusCollector
import top.hugstars.phonestatus.net.StatusUploader

/**
 * 一次完整采集上传的结果
 */
data class UploadOutcome(
    val success: Boolean,
    val httpCode: Int?,
    val message: String,
    val durationMs: Long,
    val snapshot: CollectSnapshot? = null
)

/**
 * 协调“采集 -> 上传 -> 记录日志”
 * @param context 应用上下文
 */
class StatusUploadManager(private val context: Context) {
    /**
     * 执行一次采集并上传
     * @param trigger 触发来源：manual / schedule_bg / schedule_lock（兼容旧值 schedule）
     * @returns 上传结果
     */
    suspend fun runUpload(trigger: String): UploadOutcome {
        val config = AppGraph.configStore.state.value
        val now = System.currentTimeMillis()
        val scheduled = trigger.startsWith("schedule")
        if (scheduled && config.enabledItems.isNotEmpty() &&
            config.enabledItems.all { config.quietConfig.isItemBlocked(it, now) }
        ) {
            return UploadOutcome(true, null, "静默时段，跳过本次采集", 0L, null)
        }
        val snapshot = StatusCollector.collect(
            context = context,
            config = config,
            now = now,
            bypassQuiet = !scheduled
        )
        val payloadText = snapshot.payload.toString()
        val pretty = runCatching { snapshot.payload.toString(2) }.getOrDefault(payloadText)
        val started = SystemClock.elapsedRealtime()

        if (!snapshot.hasUploadableData) {
            val message = buildString {
                append("没有可上传数据")
                if (snapshot.issues.isNotEmpty()) {
                    append("：")
                    append(snapshot.issues.joinToString("；"))
                }
            }
            val duration = SystemClock.elapsedRealtime() - started
            recordFailure(trigger, config.endpointUrl, message, duration, pretty)
            return UploadOutcome(false, null, message, duration, snapshot)
        }

        if (!StatusUploader.isValidEndpoint(config.endpointUrl)) {
            val message = "未配置合法的上传地址"
            val duration = SystemClock.elapsedRealtime() - started
            recordFailure(trigger, config.endpointUrl, message, duration, pretty)
            return UploadOutcome(false, null, message, duration, snapshot)
        }

        var http = StatusUploader.upload(config.endpointUrl, payloadText, config.timeoutSeconds)
        if (!http.success && http.isTimeout && scheduled) {
            // 锁屏 / Doze 下首次网络连接可能较慢，定时上传超时后短暂等待重试一次
            delay(1500L)
            http = StatusUploader.upload(config.endpointUrl, payloadText, config.timeoutSeconds)
        }
        val message = buildString {
            append(http.message)
            if (snapshot.issues.isNotEmpty()) {
                append("（")
                append(snapshot.issues.joinToString("；"))
                append("）")
            }
        }
        AppGraph.historyStore.addResult(
            trigger = trigger,
            success = http.success,
            httpCode = http.httpCode,
            durationMs = http.durationMs,
            endpoint = config.endpointUrl,
            message = message,
            payload = pretty,
            response = http.response
        )
        return UploadOutcome(http.success, http.httpCode, message, http.durationMs, snapshot)
    }

    /**
     * 记录一次未发出请求的失败结果
     * @param trigger 触发来源
     * @param endpoint 上传地址
     * @param message 失败原因
     * @param durationMs 耗时毫秒
     * @param payload 上传 JSON
     */
    private fun recordFailure(
        trigger: String,
        endpoint: String,
        message: String,
        durationMs: Long,
        payload: String
    ) {
        AppGraph.historyStore.addResult(
            trigger = trigger,
            success = false,
            httpCode = null,
            durationMs = durationMs,
            endpoint = endpoint,
            message = message,
            payload = payload,
            response = ""
        )
    }
}
