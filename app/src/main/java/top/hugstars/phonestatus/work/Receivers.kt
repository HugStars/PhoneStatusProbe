package top.hugstars.phonestatus.work

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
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
                when (LockUploadGate.decide(context, config.lockScreenUploadOnce)) {
                    LockGateDecision.SKIP_FIRST -> {
                        AppGraph.wakeupStore.record(
                            WakeupType.LOCK_SKIP,
                            null,
                            "锁屏后仅上传一次：已暂停自动采集，解锁后恢复"
                        )
                        // 锁屏期间只记录首次暂停，后续触发继续静默跳过，等待亮屏或解锁恢复
                        return@launch
                    }
                    LockGateDecision.SKIP -> return@launch
                    LockGateDecision.PROCEED -> Unit
                }
                val trigger = if (isScreenLocked(context)) "schedule_lock" else "schedule_bg"
                val result = runCatching { AppGraph.uploadManager.runUpload(trigger) }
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
 * 判断当前是否处于锁屏或息屏状态
 * @param context 应用上下文
 * @returns 锁屏或息屏时返回 true
 */
private fun isScreenLocked(context: Context): Boolean = runCatching {
    val power = context.getSystemService(PowerManager::class.java)
    val keyguard = context.getSystemService(KeyguardManager::class.java)
    power?.isInteractive == false || keyguard?.isKeyguardLocked == true
}.getOrDefault(false)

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

/**
 * 解除锁屏恢复接收器：清除锁屏上传限制，并按上次上传时间重建闹钟或补做一次定时探测
 */
class ScreenUnlockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_USER_PRESENT) return
        if (!markHandled()) return
        val pendingResult = goAsync()
        AppGraph.init(context)
        LockUploadGate.onUnlocked(context)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val config = AppGraph.configStore.state.value
                if (!config.isRunning) {
                    ScheduleManager.reschedule(context, config)
                    return@launch
                }
                val now = System.currentTimeMillis()
                val intervalMs = config.intervalMinutes * 60_000L
                val lastAttempt = AppGraph.historyStore.state.value.stats.lastAttemptAt
                val nextAt = if (lastAttempt > 0L) lastAttempt + intervalMs else now + intervalMs
                if (nextAt > now) {
                    // 按上次上传时间对齐并重建闹钟，避免旧闹钟被系统延迟后无法恢复
                    ScheduleManager.reschedule(context, config, nextAt)
                    return@launch
                }
                val result = runCatching { AppGraph.uploadManager.runUpload("schedule_unlock") }
                val outcome = result.getOrNull()
                val success = outcome?.success ?: false
                val detail = outcome?.message
                    ?: "解锁恢复异常：${result.exceptionOrNull()?.message ?: "未知错误"}"
                AppGraph.wakeupStore.record(WakeupType.UNLOCK, success, detail)
                ScheduleManager.reschedule(context, AppGraph.configStore.state.value)
            } catch (_: Throwable) {
                // 恢复失败不阻止后续定时调度
                ScheduleManager.reschedule(context, AppGraph.configStore.state.value)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        private const val DEBOUNCE_MS = 1500L
        private val handledLock = Any()
        private var lastHandledAt = 0L

        /** 动态与清单注册同时收到同一广播时去重，返回本次是否应处理 */
        private fun markHandled(): Boolean = synchronized(handledLock) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastHandledAt < DEBOUNCE_MS) {
                false
            } else {
                lastHandledAt = now
                true
            }
        }
    }
}
