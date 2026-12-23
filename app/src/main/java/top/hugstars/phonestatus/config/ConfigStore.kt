package top.hugstars.phonestatus.config

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 配置持久化存储，基于 SharedPreferences
 * @param context 应用上下文
 */
class ConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppConfig> = _state.asStateFlow()

    /**
     * 更新配置并持久化
     * @param transform 基于当前配置生成新配置
     * @return 更新后的配置
     */
    @Synchronized
    fun update(transform: (AppConfig) -> AppConfig): AppConfig {
        val next = transform(_state.value).normalized()
        save(next)
        _state.value = next
        return next
    }

    /**
     * 读取本地配置
     * @returns 配置对象
     */
    private fun load(): AppConfig {
        val enabled = CollectItem.values().filter { item ->
            prefs.getBoolean(KEY_ITEM_PREFIX + item.key, true)
        }.toSet()
        return AppConfig(
            autoCollectEnabled = prefs.getBoolean(KEY_AUTO, false),
            intervalMinutes = prefs.getInt(KEY_INTERVAL, 5).coerceIn(1, 1440),
            endpointUrl = prefs.getString(KEY_ENDPOINT, "") ?: "",
            source = prefs.getString(KEY_SOURCE, "phone") ?: "phone",
            timeoutSeconds = prefs.getInt(KEY_TIMEOUT, 10).coerceIn(1, 120),
            hideFromRecents = prefs.getBoolean(KEY_HIDE_RECENTS, false),
            hideLauncherIcon = prefs.getBoolean(KEY_HIDE_LAUNCHER_ICON, false),
            lockScreenUploadOnce = prefs.getBoolean(KEY_LOCK_SCREEN_UPLOAD_ONCE, false),
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)),
            quietConfig = QuietConfig.fromJson(prefs.getString(KEY_QUIET_CONFIG, null)),
            enabledItems = enabled
        ).normalized()
    }

    /**
     * 写入配置
     * @param config 待保存配置
     */
    private fun save(config: AppConfig) {
        prefs.edit()
            .putBoolean(KEY_AUTO, config.autoCollectEnabled)
            .putInt(KEY_INTERVAL, config.intervalMinutes)
            .putString(KEY_ENDPOINT, config.endpointUrl)
            .putString(KEY_SOURCE, config.source)
            .putInt(KEY_TIMEOUT, config.timeoutSeconds)
            .putBoolean(KEY_HIDE_RECENTS, config.hideFromRecents)
            .putBoolean(KEY_HIDE_LAUNCHER_ICON, config.hideLauncherIcon)
            .putBoolean(KEY_LOCK_SCREEN_UPLOAD_ONCE, config.lockScreenUploadOnce)
            .putString(KEY_THEME_MODE, config.themeMode.key)
            .putString(KEY_QUIET_CONFIG, config.quietConfig.toJson())
            .apply {
                CollectItem.values().forEach { item ->
                    putBoolean(KEY_ITEM_PREFIX + item.key, item in config.enabledItems)
                }
            }
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "phonestatus_config"
        const val KEY_AUTO = "auto_collect_enabled"
        const val KEY_INTERVAL = "interval_minutes"
        const val KEY_ENDPOINT = "endpoint_url"
        const val KEY_SOURCE = "source"
        const val KEY_TIMEOUT = "timeout_seconds"
        const val KEY_HIDE_RECENTS = "hide_from_recents"
        const val KEY_HIDE_LAUNCHER_ICON = "hide_launcher_icon"
        const val KEY_LOCK_SCREEN_UPLOAD_ONCE = "lock_screen_upload_once"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_QUIET_CONFIG = "quiet_config"
        const val KEY_ITEM_PREFIX = "item_"
    }
}
