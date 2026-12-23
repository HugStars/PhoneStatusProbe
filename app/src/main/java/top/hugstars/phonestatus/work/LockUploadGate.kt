package top.hugstars.phonestatus.work

import android.content.Context
import android.content.SharedPreferences
import android.os.PowerManager

/**
 * 锁屏期间仅允许一次定时上传的门控
 */
object LockUploadGate {
    private const val PREFS_NAME = "phonestatus_lock_gate"
    private const val KEY_LOCK_UPLOADED = "lock_uploaded"

    /**
     * 判断本次定时上传是否应跳过；锁屏后首次调用允许上传，后续调用跳过
     * @param context 应用上下文
     * @param enabled 是否开启锁屏仅上传一次
     * @returns 是否跳过本次定时上传
     */
    fun shouldSkip(context: Context, enabled: Boolean): Boolean {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!enabled) {
            clearUploaded(prefs)
            return false
        }
        val power = app.getSystemService(PowerManager::class.java)
        if (power?.isInteractive == true) {
            clearUploaded(prefs)
            return false
        }
        val uploaded = prefs.getBoolean(KEY_LOCK_UPLOADED, false)
        if (uploaded) return true
        prefs.edit().putBoolean(KEY_LOCK_UPLOADED, true).apply()
        return false
    }

    /**
     * 解除锁屏后清除本阶段上传标记，恢复下一次定时上传
     * @param context 应用上下文
     */
    fun onUnlocked(context: Context) {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        clearUploaded(prefs)
    }

    private fun clearUploaded(prefs: SharedPreferences) {
        prefs.edit().remove(KEY_LOCK_UPLOADED).apply()
    }
}
