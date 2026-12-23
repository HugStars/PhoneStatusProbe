package top.hugstars.phonestatus.collect

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import top.hugstars.phonestatus.IHeartRateUserService

/**
 * 运行在 shell 身份下的 Shizuku 用户服务，用于读取小米运动健康本地心率
 */
@Keep
class HeartRateUserService : IHeartRateUserService.Stub {
    /**
     * Shizuku v13 优先使用的带 Context 构造函数
     * @param context Shizuku 为用户服务创建的 Context
     */
    @Keep
    constructor(context: Context) : super()

    /** 兼容旧版 Shizuku 的无参构造函数 */
    constructor() : super()

    /**
     * 读取最新心率，返回「bpm|timestamp」文本
     * @returns 心率与测量时间（毫秒），无数据时返回空字符串
     */
    override fun queryLatestHeartRate(): String {
        val bpmOutput = queryColumn("hrm") ?: return ""
        val bpm = VALUE_PATTERN.find(bpmOutput)?.groupValues?.get(1) ?: return ""
        val timeOutput = queryColumn("timestamp")
        val time = TIME_PATTERN.find(timeOutput.orEmpty())?.groupValues?.get(1)
        return if (time.isNullOrBlank()) bpm else "$bpm|$time"
    }

    /** 结束用户服务进程，由 Shizuku 在解绑时调用 */
    override fun destroy() {
        System.exit(0)
    }

    /**
     * 通过 shell 命令查询小米运动健康 Provider 的指定列
     * @param column 列名
     * @returns 命令输出，失败返回 null
     */
    private fun queryColumn(column: String): String? {
        val command = "/system/bin/content query --uri $HEART_RATE_URI --projection $column"
        return try {
            val process = ProcessBuilder("/system/bin/sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            if (process.waitFor() == 0) {
                output
            } else {
                Log.w(TAG, "查询 $column 失败：${output.trim().take(160)}")
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "执行查询失败：${e.javaClass.simpleName} ${e.message}")
            null
        }
    }

    companion object {
        private const val TAG = "HeartRateUserService"
        private const val HEART_RATE_URI = "content://com.mi.health.provider.main/heartrate/recent"
        private val VALUE_PATTERN = Regex("""hrm=(-?\d+)""")
        private val TIME_PATTERN = Regex("""timestamp=(\d+)""")
    }
}
