package top.hugstars.phonestatus.collect

import android.service.notification.NotificationListenerService

/**
 * 仅用于获得 MediaSessionManager.getActiveSessions 所需的通知监听授权
 */
class MediaNotificationListener : NotificationListenerService()
