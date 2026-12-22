package top.hugstars.phonestatus

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * 控制桌面启动图标（LauncherAlias 的启用/禁用）的工具
 */
object LauncherIconManager {
    private const val ALIAS_NAME = ".LauncherAlias"

    /**
     * 应用桌面图标显示状态
     * @param context 应用上下文
     * @param hidden 是否隐藏
     */
    fun apply(context: Context, hidden: Boolean) {
        val app = context.applicationContext
        val component = ComponentName(app.packageName, app.packageName + ALIAS_NAME)
        val pm = app.packageManager
        val current = runCatching { pm.getComponentEnabledSetting(component) }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        if (hidden) {
            if (current != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        } else {
            if (current != PackageManager.COMPONENT_ENABLED_STATE_ENABLED &&
                current != PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            ) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
