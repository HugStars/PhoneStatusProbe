package top.hugstars.phonestatus.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import top.hugstars.phonestatus.AppGraph
import top.hugstars.phonestatus.data.WakeupType

/**
 * 定时采集闹钟接收器
 */
class CollectAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        AppGraph.init(context)
        val wakeLock = runCatching {
            context.getSystemService(PowerManager::class.java)
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PhoneStatusProbe:upload")
                ?.apply {
                    setReferenceCounted(false)
                    acquire(60_000L)
                }
        }.getOrNull()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val config = AppGraph.configStore.state.value
                if (LockUploadGate.shouldSkip(context, config.lockScreenUploadOnce)) {
                    // 锁屏期间已经上传过一次，等待亮屏后再恢复
                    return@launch
                }
                val result = runCatching { AppGraph.uploadManager.runUpload("schedule") }
                val outcome = result.getOrNull()
                val success = outcome?.success ?: false
                val detail = outcome?.message
                    ?: "闹钟唤醒异常：${result.exceptionOrNull()?.message ?: "未知错误"}"
                AppGraph.wakeupStore.record(WakeupType.ALARM, success, detail)
            } catch (_: Throwable) {
                // 单次异常不阻止下一次调度
            } finally {
                runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                ScheduleManager.reschedule(context, AppGraph.configStore.state.value)
                pendingResult.finish()
            }
        }
    }
}

/**
 * 开机或应用更新后恢复定时任务
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AppGraph.init(context)
        val config = AppGraph.configStore.state.value
        ScheduleManager.reschedule(context, config)
        val type = if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            WakeupType.UPDATE
        } else {
            WakeupType.BOOT
        }
        val detail = if (config.isRunning) {
            "已恢复定时任务 · 每 ${config.intervalMinutes} 分钟"
        } else {
            "自动采集未开启，未安排定时任务"
        }
        AppGraph.wakeupStore.record(type, null, detail)
    }
}
