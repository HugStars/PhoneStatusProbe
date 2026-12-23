package top.hugstars.phonestatus.config

/**
 * 可独立开关的采集项
 * @property key 配置持久化键
 * @property title 卡片标题
 * @property description 卡片说明
 */
enum class CollectItem(val key: String, val title: String, val description: String) {
    PHONE_BATTERY("phone_battery", "手机电量", "电量、充电状态与电池温度"),
    NETWORK("network", "网络状态", "WiFi / 移动网络类型与运营商"),
    LOCATION("location", "位置信息", "GPS 优先，不可用时回退网络定位"),
    AUDIO("audio", "音量与勿扰", "音量、铃声模式、震动与勿扰"),
    EARPHONE("earphone", "耳机状态", "已连接耳机名称与电量"),
    MEDIA("media", "媒体播放", "当前歌曲、歌手与暂停状态"),
    WATCH("watch", "手表电量", "从本机小米运动健康读取"),
    HEART_RATE("heart_rate", "心率", "经 Shizuku 读取本机小米运动健康")
}

/**
 * 外观主题模式
 * @property key 配置持久化键
 * @property label 显示文案
 */
enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "亮色"),
    DARK("dark", "暗色");

    companion object {
        /**
         * 从持久化键解析主题模式，未知值回退为跟随系统
         * @param key 持久化键
         * @returns 主题模式
         */
        fun fromKey(key: String?): ThemeMode = values().firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * 应用配置
 * @property autoCollectEnabled 是否启用后台自动采集与上传
 * @property intervalMinutes 上传间隔（分钟）
 * @property endpointUrl 上传接口完整地址
 * @property source 上传数据中的来源标识
 * @property timeoutSeconds HTTP 请求超时（秒）
 * @property hideFromRecents 是否在最近任务中隐藏
 * @property hideLauncherIcon 是否隐藏桌面图标
 * @property lockScreenUploadOnce 锁屏后仅允许一次定时上传，等待亮屏后恢复
 * @property themeMode 外观主题模式
 * @property quietConfig 全局与分项静默时段规则
 * @property enabledItems 已开启的采集项
 */
data class AppConfig(
    val autoCollectEnabled: Boolean = false,
    val intervalMinutes: Int = 5,
    val endpointUrl: String = "",
    val source: String = "phone",
    val timeoutSeconds: Int = 10,
    val hideFromRecents: Boolean = false,
    val hideLauncherIcon: Boolean = false,
    val lockScreenUploadOnce: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val quietConfig: QuietConfig = QuietConfig(),
    val enabledItems: Set<CollectItem> = CollectItem.values().toSet()
) {
    /** 是否存在任何已开启的采集项 */
    val anyItemEnabled: Boolean
        get() = enabledItems.isNotEmpty()

    /** 自动采集是否处于实际运行状态 */
    val isRunning: Boolean
        get() = autoCollectEnabled && anyItemEnabled && endpointUrl.isNotBlank()

    /** 规范化后的配置副本 */
    fun normalized(): AppConfig = copy(
        intervalMinutes = intervalMinutes.coerceIn(1, 1440),
        timeoutSeconds = timeoutSeconds.coerceIn(1, 120),
        endpointUrl = endpointUrl.trim(),
        source = source.trim().ifBlank { "phone" },
        quietConfig = quietConfig.normalized()
    )
}
