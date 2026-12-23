package top.hugstars.phonestatus.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * 上传统计
 */
data class UploadStats(
    val attempts: Int = 0,
    val success: Int = 0,
    val failure: Int = 0,
    val lastAttemptAt: Long = 0L,
    val lastSuccessAt: Long = 0L,
    val lastHttpCode: Int? = null,
    val lastDurationMs: Long = 0L,
    val lastEndpoint: String = "",
    val lastError: String = ""
) {
    /** 成功率，0..1 */
    val successRate: Float
        get() = if (attempts <= 0) 0f else success.toFloat() / attempts
}

/**
 * 单次上传日志
 */
data class UploadLog(
    val id: Long,
    val timestamp: Long,
    val trigger: String,
    val success: Boolean,
    val httpCode: Int?,
    val durationMs: Long,
    val endpoint: String,
    val message: String,
    val payload: String,
    val response: String
)

/**
 * 日志与统计聚合状态
 */
data class HistoryState(
    val stats: UploadStats = UploadStats(),
    val logs: List<UploadLog> = emptyList()
)

/**
 * 上传记录、统计和日志的本地存储
 * @param context 应用上下文
 */
class HistoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<HistoryState> = _state.asStateFlow()

    /**
     * 记录一次上传结果并持久化
     * @param trigger 触发方式：manual / schedule_bg / schedule_lock（兼容旧值 schedule）
     * @param success 是否成功
     * @param httpCode HTTP 状态码
     * @param durationMs 耗时毫秒
     * @param endpoint 请求地址
     * @param message 结果说明
     * @param payload 上传 JSON
     * @param response 响应摘要
     */
    @Synchronized
    fun addResult(
        trigger: String,
        success: Boolean,
        httpCode: Int?,
        durationMs: Long,
        endpoint: String,
        message: String,
        payload: String,
        response: String
    ) {
        val now = System.currentTimeMillis()
        val current = _state.value
        val id = maxOf(now, (current.logs.maxOfOrNull { it.id } ?: 0L) + 1L)
        val stats = current.stats.copy(
            attempts = current.stats.attempts + 1,
            success = current.stats.success + if (success) 1 else 0,
            failure = current.stats.failure + if (success) 0 else 1,
            lastAttemptAt = now,
            lastSuccessAt = if (success) now else current.stats.lastSuccessAt,
            lastHttpCode = httpCode,
            lastDurationMs = durationMs,
            lastEndpoint = endpoint,
            lastError = if (success) "" else message
        )
        val log = UploadLog(
            id = id,
            timestamp = now,
            trigger = trigger,
            success = success,
            httpCode = httpCode,
            durationMs = durationMs,
            endpoint = endpoint,
            message = message,
            payload = payload.take(MAX_LOG_TEXT),
            response = response.take(MAX_LOG_TEXT)
        )
        val logs = (listOf(log) + current.logs).take(MAX_LOGS)
        save(stats, logs)
        _state.value = HistoryState(stats, logs)
    }

    /** 清空日志列表（保留统计数据） */
    @Synchronized
    fun clearLogs() {
        val current = _state.value
        save(current.stats, emptyList())
        _state.value = HistoryState(current.stats, emptyList())
    }

    /**
     * 从偏好设置读取历史
     * @returns 历史状态
     */
    private fun load(): HistoryState {
        val stats = UploadStats(
            attempts = prefs.getInt(KEY_ATTEMPTS, 0),
            success = prefs.getInt(KEY_SUCCESS, 0),
            failure = prefs.getInt(KEY_FAILURE, 0),
            lastAttemptAt = prefs.getLong(KEY_LAST_ATTEMPT, 0L),
            lastSuccessAt = prefs.getLong(KEY_LAST_SUCCESS, 0L),
            lastHttpCode = prefs.getInt(KEY_LAST_CODE, -1).takeIf { it >= 0 },
            lastDurationMs = prefs.getLong(KEY_LAST_DURATION, 0L),
            lastEndpoint = prefs.getString(KEY_LAST_ENDPOINT, "") ?: "",
            lastError = prefs.getString(KEY_LAST_ERROR, "") ?: ""
        )
        val logs = mutableListOf<UploadLog>()
        val raw = prefs.getString(KEY_LOGS, null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    logs += UploadLog(
                        id = item.optLong("id"),
                        timestamp = item.optLong("timestamp"),
                        trigger = item.optString("trigger"),
                        success = item.optBoolean("success"),
                        httpCode = if (item.has("httpCode") && !item.isNull("httpCode")) item.optInt("httpCode") else null,
                        durationMs = item.optLong("durationMs"),
                        endpoint = item.optString("endpoint"),
                        message = item.optString("message"),
                        payload = item.optString("payload"),
                        response = item.optString("response")
                    )
                }
            }
        }
        return HistoryState(stats, logs)
    }

    /**
     * 持久化统计数据与日志
     * @param stats 统计数据
     * @param logs 日志列表
     */
    private fun save(stats: UploadStats, logs: List<UploadLog>) {
        val array = JSONArray()
        logs.forEach { log ->
            array.put(JSONObject().apply {
                put("id", log.id)
                put("timestamp", log.timestamp)
                put("trigger", log.trigger)
                put("success", log.success)
                put("httpCode", log.httpCode ?: JSONObject.NULL)
                put("durationMs", log.durationMs)
                put("endpoint", log.endpoint)
                put("message", log.message)
                put("payload", log.payload)
                put("response", log.response)
            })
        }
        prefs.edit()
            .putInt(KEY_ATTEMPTS, stats.attempts)
            .putInt(KEY_SUCCESS, stats.success)
            .putInt(KEY_FAILURE, stats.failure)
            .putLong(KEY_LAST_ATTEMPT, stats.lastAttemptAt)
            .putLong(KEY_LAST_SUCCESS, stats.lastSuccessAt)
            .putInt(KEY_LAST_CODE, stats.lastHttpCode ?: -1)
            .putLong(KEY_LAST_DURATION, stats.lastDurationMs)
            .putString(KEY_LAST_ENDPOINT, stats.lastEndpoint)
            .putString(KEY_LAST_ERROR, stats.lastError)
            .putString(KEY_LOGS, array.toString())
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "phonestatus_history"
        const val KEY_ATTEMPTS = "attempts"
        const val KEY_SUCCESS = "success"
        const val KEY_FAILURE = "failure"
        const val KEY_LAST_ATTEMPT = "last_attempt_at"
        const val KEY_LAST_SUCCESS = "last_success_at"
        const val KEY_LAST_CODE = "last_http_code"
        const val KEY_LAST_DURATION = "last_duration_ms"
        const val KEY_LAST_ENDPOINT = "last_endpoint"
        const val KEY_LAST_ERROR = "last_error"
        const val KEY_LOGS = "logs"
        const val MAX_LOGS = 60
        const val MAX_LOG_TEXT = 6000
    }
}
