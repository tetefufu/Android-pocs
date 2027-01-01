package dev.pocs.snoozer

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow

data class Shade(val active: List<StatusBarNotification> = emptyList(), val snoozed: List<StatusBarNotification> = emptyList())

class SnoozeListener : NotificationListenerService() {
    override fun onListenerConnected() {
        instance = this
        refresh()
    }

    override fun onListenerDisconnected() {
        instance = null
        Pinned.hide(this)
        shade.value = Shade()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != packageName) refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName != packageName) refresh()
    }

    fun refresh() {
        shade.value = Shade(
            active = activeNotifications.orEmpty().filter { it.isClearable }.sortedByDescending { it.postTime },
            snoozed = snoozedNotifications.orEmpty().toList(),
        )
        Pinned.show(this, shade.value.active)
    }

    fun snooze(key: String, until: Long) {
        val duration = until - System.currentTimeMillis()
        if (duration <= 0) return
        // Android does not report the wake time, so keep our own copy.
        wakeTimes(this).edit().putLong(key, until).apply()
        snoozeNotification(key, duration)
        Handler(Looper.getMainLooper()).postDelayed({ if (instance === this) refresh() }, 500)
    }

    companion object {
        var instance: SnoozeListener? = null
            private set
        val shade = MutableStateFlow(Shade())
        fun wakeTimes(context: Context) = context.getSharedPreferences("wake", Context.MODE_PRIVATE)
    }
}
