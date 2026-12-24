package com.example.orion.system

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class BridgedAndroidNotification(
    val packageName: String,
    val title: String,
    val message: String,
    val timestamp: Long
)

object OrionNotificationBridge {
    private val _events = MutableSharedFlow<BridgedAndroidNotification>(extraBufferCapacity = 32)
    val events: SharedFlow<BridgedAndroidNotification> = _events.asSharedFlow()

    fun emit(item: BridgedAndroidNotification) {
        _events.tryEmit(item)
    }
}

class OrionNotificationListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val item = sbn ?: return
        if (item.packageName == packageName) return
        val extras = item.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return
        OrionNotificationBridge.emit(
            BridgedAndroidNotification(
                packageName = item.packageName,
                title = title.ifEmpty { item.packageName },
                message = text,
                timestamp = item.postTime
            )
        )
    }
}
