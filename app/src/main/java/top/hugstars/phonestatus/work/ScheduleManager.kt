package top.hugstars.phonestatus.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import top.hugstars.phonestatus.config.AppConfig

/**
 * 基于 AlarmManager 的定时采集调度器
 */
object ScheduleManager {
    private const val REQUEST_CODE = 1001
    private const val PREFS_NAME = "phonestatus_runtime"
    private const val KEY_NEXT_ALARM = "next_alarm_at"

    private val _nextAlarmAt = MutableStateFlow(0L)

    /** 下次触发时间戳流，未调度时为 0 */
    val nextAlarmAtFlow: StateFlow<Long> = _nextAlarmAt.asStateFlow()

    /**
     * 从本地偏好同步下次触发时间到状态流
     * @param context 应用上下文
     */
    fun sync(context: Context) {
        _nextAlarmAt.value = nextAlarmAt(context)
    }

    /**
     * 根据配置重新安排下一次采集；关闭时取消已有闹钟
     * @param context 应用上下文
     * @param config 当前配置
     * @param triggerAt 下次触发时间戳，默认当前时间加采集间隔
     */
    fun reschedule(
        context: Context,
        config: AppConfig,
        triggerAt: Long = System.currentTimeMillis() + config.intervalMinutes * 60_000L
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(appContext)
        alarmManager.cancel(pendingIntent)

        if (!config.isRunning) {
            saveNextAlarm(appContext, 0L)
            return
        }

        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (exact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
        saveNextAlarm(appContext, triggerAt)
    }

    /**
     * 读取预计的下次触发时间
     * @param context 应用上下文
     * @returns 时间戳，未调度返回 0
     */
    fun nextAlarmAt(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_NEXT_ALARM, 0L)
    }

    /**
     * 判断采集闹钟是否仍处于已注册状态
     * @param context 应用上下文
     * @returns 是否存在对应的 PendingIntent
     */
    fun isScheduled(context: Context): Boolean {
        val app = context.applicationContext
        val intent = Intent(app, CollectAlarmReceiver::class.java).apply {
            action = ACTION_COLLECT
        }
        val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        return runCatching {
            PendingIntent.getBroadcast(app, REQUEST_CODE, intent, flags) != null
        }.getOrDefault(false)
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, CollectAlarmReceiver::class.java).apply {
            action = ACTION_COLLECT
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
    }

    private fun saveNextAlarm(context: Context, timestamp: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_NEXT_ALARM, timestamp)
            .apply()
        _nextAlarmAt.value = timestamp
    }

    const val ACTION_COLLECT = "top.hugstars.phonestatus.action.COLLECT"
}
