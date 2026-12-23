package top.hugstars.phonestatus.work

import android.content.Context
import android.content.SharedPreferences
import android.os.PowerManager

/** 锁屏上传门控决策 */
enum class LockGateDecision {
    /** 正常执行本次采集上传 */
    PROCEED,
    /** 锁屏已上传过一次，跳过本次 */
    SKIP,
    /** 首次触发跳过，需要记录一次「锁屏暂停」唤醒事件 */
    SKIP_FIRST
}

/**
 * 锁屏期间仅允许一次定时上传的门控
 */
object LockUploadGate {
    private const val PREFS_NAME = "phonestatus_lock_gate"
    private const val KEY_LOCK_UPLOADED = "lock_uploaded"
    private const val KEY_SKIP_NOTED = "lock_skip_noted"

    /**
     * 判断本次定时上传如何处理；锁屏后首次调用允许上传，后续调用跳过
     * @param context 应用上下文
     * @param enabled 是否开启锁屏仅上传一次
     * @returns 门控决策；同一锁屏阶段只在首次跳过时返回 SKIP_FIRST
     */
    fun decide(context: Context, enabled: Boolean): LockGateDecision {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!enabled) {
            clearState(prefs)
            return LockGateDecision.PROCEED
        }
        val power = app.getSystemService(PowerManager::class.java)
        if (power?.isInteractive == true) {
            clearState(prefs)
            return LockGateDecision.PROCEED
        }
        if (!prefs.getBoolean(KEY_LOCK_UPLOADED, false)) {
            prefs.edit()
                .putBoolean(KEY_LOCK_UPLOADED, true)
                .putBoolean(KEY_SKIP_NOTED, false)
                .apply()
            return LockGateDecision.PROCEED
        }
        if (!prefs.getBoolean(KEY_SKIP_NOTED, false)) {
            prefs.edit().putBoolean(KEY_SKIP_NOTED, true).apply()
            return LockGateDecision.SKIP_FIRST
        }
        return LockGateDecision.SKIP
    }

    /**
     * 解除锁屏后清除本阶段上传与跳过提示标记，恢复下一次定时上传
     * @param context 应用上下文
     */
    fun onUnlocked(context: Context) {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        clearState(prefs)
    }

    private fun clearState(prefs: SharedPreferences) {
        prefs.edit()
            .remove(KEY_LOCK_UPLOADED)
            .remove(KEY_SKIP_NOTED)
            .apply()
    }
}
