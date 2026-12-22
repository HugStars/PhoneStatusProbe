package top.hugstars.phonestatus.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 后台唤醒与恢复事件类型 */
object WakeupType {
    const val ALARM = "alarm"
    const val BOOT = "boot"
    const val UPDATE = "update"
}

/**
 * 单条后台唤醒记录
 * @property id 唯一递增编号
 * @property timestamp 发生时间戳
 * @property type 事件类型：alarm / boot / update
 * @property success 定时采集结果，恢复类事件为 null
 * @property message 结果说明
 */
data class WakeupRecord(
    val id: Long,
    val timestamp: Long,
    val type: String,
    val success: Boolean?,
    val message: String
)

/**
 * 唤醒统计
 * @property totalCount 累计唤醒次数
 * @property todayCount 今日唤醒次数
 * @property lastWakeAt 上次唤醒时间戳
 * @property lastType 上次唤醒类型
 * @property lastSuccess 上次结果，恢复类事件为 null
 * @property lastMessage 上次结果说明
 * @property dayKey 今日计数对应的日期键
 */
data class WakeupStats(
    val totalCount: Int = 0,
    val todayCount: Int = 0,
    val lastWakeAt: Long = 0L,
    val lastType: String = "",
    val lastSuccess: Boolean? = null,
    val lastMessage: String = "",
    val dayKey: String = ""
)

/**
 * 唤醒与恢复记录状态
 * @property stats 唤醒统计
 * @property records 时间倒序的唤醒记录
 */
data class WakeupState(
    val stats: WakeupStats = WakeupStats(),
    val records: List<WakeupRecord> = emptyList()
)

/**
 * 后台唤醒与恢复记录存储，基于 SharedPreferences
 * @param context 应用上下文
 */
class WakeupStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<WakeupState> = _state.asStateFlow()

    /**
     * 记录一次后台唤醒或恢复事件并持久化
     * @param type 事件类型：alarm / boot / update
     * @param success 定时采集是否成功；恢复类事件传 null
     * @param message 结果说明
     */
    @Synchronized
    fun record(type: String, success: Boolean?, message: String) {
        val now = System.currentTimeMillis()
        val today = dayKey(now)
        val current = _state.value
        val sameDay = current.stats.dayKey == today
        val stats = current.stats.copy(
            totalCount = current.stats.totalCount + 1,
            todayCount = if (sameDay) current.stats.todayCount + 1 else 1,
            lastWakeAt = now,
            lastType = type,
            lastSuccess = success,
            lastMessage = message.take(MAX_MESSAGE),
            dayKey = today
        )
        val id = maxOf(now, (current.records.maxOfOrNull { it.id } ?: 0L) + 1L)
        val record = WakeupRecord(
            id = id,
            timestamp = now,
            type = type,
            success = success,
            message = message.take(MAX_MESSAGE)
        )
        val records = (listOf(record) + current.records).take(MAX_RECORDS)
        save(stats, records)
        _state.value = WakeupState(stats, records)
    }

    /**
     * 读取本地唤醒记录与统计
     * @returns 唤醒状态
     */
    private fun load(): WakeupState {
        val today = dayKey(System.currentTimeMillis())
        val savedDay = prefs.getString(KEY_DAY, "") ?: ""
        val lastSuccessCode = prefs.getInt(KEY_LAST_SUCCESS, -1)
        val stats = WakeupStats(
            totalCount = prefs.getInt(KEY_TOTAL, 0),
            todayCount = if (savedDay == today) prefs.getInt(KEY_TODAY, 0) else 0,
            lastWakeAt = prefs.getLong(KEY_LAST_AT, 0L),
            lastType = prefs.getString(KEY_LAST_TYPE, "") ?: "",
            lastSuccess = when (lastSuccessCode) {
                1 -> true
                0 -> false
                else -> null
            },
            lastMessage = prefs.getString(KEY_LAST_MESSAGE, "") ?: "",
            dayKey = today
        )
        val records = mutableListOf<WakeupRecord>()
        val raw = prefs.getString(KEY_RECORDS, null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    records += WakeupRecord(
                        id = item.optLong("id"),
                        timestamp = item.optLong("timestamp"),
                        type = item.optString("type"),
                        success = if (item.has("success") && !item.isNull("success")) {
                            item.optBoolean("success")
                        } else {
                            null
                        },
                        message = item.optString("message")
                    )
                }
            }
        }
        return WakeupState(stats, records)
    }

    /**
     * 持久化唤醒统计与记录
     * @param stats 统计数据
     * @param records 记录列表
     */
    private fun save(stats: WakeupStats, records: List<WakeupRecord>) {
        val array = JSONArray()
        records.forEach { record ->
            array.put(JSONObject().apply {
                put("id", record.id)
                put("timestamp", record.timestamp)
                put("type", record.type)
                put("success", record.success ?: JSONObject.NULL)
                put("message", record.message)
            })
        }
        val lastSuccessCode = when (stats.lastSuccess) {
            true -> 1
            false -> 0
            null -> -1
        }
        prefs.edit()
            .putInt(KEY_TOTAL, stats.totalCount)
            .putInt(KEY_TODAY, stats.todayCount)
            .putString(KEY_DAY, stats.dayKey)
            .putLong(KEY_LAST_AT, stats.lastWakeAt)
            .putString(KEY_LAST_TYPE, stats.lastType)
            .putInt(KEY_LAST_SUCCESS, lastSuccessCode)
            .putString(KEY_LAST_MESSAGE, stats.lastMessage)
            .putString(KEY_RECORDS, array.toString())
            .apply()
    }

    /**
     * 生成日期键，用于判断今日计数是否跨天
     * @param timestamp 时间戳
     * @returns yyyy-MM-dd 格式日期
     */
    private fun dayKey(timestamp: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(timestamp))
    }

    private companion object {
        const val PREFS_NAME = "phonestatus_wakeups"
        const val KEY_TOTAL = "total_count"
        const val KEY_TODAY = "today_count"
        const val KEY_DAY = "day_key"
        const val KEY_LAST_AT = "last_wake_at"
        const val KEY_LAST_TYPE = "last_type"
        const val KEY_LAST_SUCCESS = "last_success"
        const val KEY_LAST_MESSAGE = "last_message"
        const val KEY_RECORDS = "records"
        const val MAX_RECORDS = 30
        const val MAX_MESSAGE = 240
    }
}
