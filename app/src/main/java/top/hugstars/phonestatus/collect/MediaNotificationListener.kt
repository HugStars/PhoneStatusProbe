package top.hugstars.phonestatus.collect

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * 当前媒体通知中的标题与文本缓存
 * @property id 通知编号
 * @property title 通知标题
 * @property text 通知正文
 * @property subText 通知副标题
 */
data class MediaNotificationInfo(
    val id: Int,
    val title: String,
    val text: String,
    val subText: String
)

/**
 * 缓存媒体通知文本，用于蓝牙歌词模式替换 MediaSession 标题时回退读取歌名
 */
object MediaNotificationCache {
    private val cache = HashMap<String, MediaNotificationInfo>()

    /**
     * 更新指定应用的媒体通知缓存
     * @param packageName 应用包名
     * @param info 通知信息
     */
    @Synchronized
    fun update(packageName: String, info: MediaNotificationInfo) {
        cache[packageName] = info
    }

    /**
     * 移除指定应用的媒体通知缓存；id 不匹配时保留
     * @param packageName 应用包名
     * @param id 被移除的通知编号
     */
    @Synchronized
    fun remove(packageName: String, id: Int) {
        if (cache[packageName]?.id == id) {
            cache.remove(packageName)
        }
    }

    /**
     * 读取指定应用最新的媒体通知缓存
     * @param packageName 应用包名
     * @returns 通知信息或 null
     */
    @Synchronized
    fun get(packageName: String): MediaNotificationInfo? = cache[packageName]

    /** 清空全部缓存 */
    @Synchronized
    fun clear() {
        cache.clear()
    }
}

/**
 * 监听系统通知以获取媒体通知标题，也用于获得 MediaSessionManager.getActiveSessions 授权
 */
class MediaNotificationListener : NotificationListenerService() {
    private val labelCache = HashMap<String, String>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaNotificationCache.clear()
        runCatching {
            activeNotifications?.forEach { sbn -> handlePosted(sbn) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MediaNotificationCache.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        handlePosted(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        MediaNotificationCache.remove(sbn.packageName, sbn.id)
    }

    /**
     * 解析媒体类通知并写入缓存
     * @param sbn 状态栏通知
     */
    private fun handlePosted(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val isMedia = notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MediaStyle") == true
        if (!isMedia) return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
            ?.takeIf { it.isNotBlank() && it != appLabel(sbn.packageName) }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        MediaNotificationCache.update(
            packageName = sbn.packageName,
            info = MediaNotificationInfo(
                id = sbn.id,
                title = title,
                text = text,
                subText = subText
            )
        )
    }

    /**
     * 读取应用名称，用于过滤把应用名当通知标题的媒体通知
     * @param packageName 应用包名
     * @returns 应用名称
     */
    private fun appLabel(packageName: String): String {
        labelCache[packageName]?.let { return it }
        val label = runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")
        labelCache[packageName] = label
        return label
    }
}
