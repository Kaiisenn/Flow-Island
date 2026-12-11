package com.aura.island.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class IslandNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val notification = sbn.notification
        val title = notification.extras.getCharSequence("android.title")?.toString()
            ?: sbn.packageName.substringAfterLast('.')
        val text = notification.extras.getCharSequence("android.text")?.toString()
            ?: notification.extras.getCharSequence("android.bigText")?.toString()
            ?: "New notification"
        IslandEventHub.post(title.take(48), text.take(100), 0xFFFF9500)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (activeNotifications.isNullOrEmpty()) IslandEventHub.clear()
    }
}
