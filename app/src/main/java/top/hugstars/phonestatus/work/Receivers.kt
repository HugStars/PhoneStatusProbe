package top.hugstars.phonestatus.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import top.hugstars.phonestatus.AppGraph

/**
 * 定时采集闹钟接收器
 */
class CollectAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        AppGraph.init(context)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                AppGraph.uploadManager.runUpload("schedule")
            } catch (_: Throwable) {
                // 单次异常不阻止下一次调度
            } finally {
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
        ScheduleManager.reschedule(context, AppGraph.configStore.state.value)
    }
}
