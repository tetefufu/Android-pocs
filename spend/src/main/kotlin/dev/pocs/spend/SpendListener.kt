package dev.pocs.spend

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.pocs.core.appLabel
import dev.pocs.core.body
import dev.pocs.core.title

/** The apps the user ticked; nothing else is read. */
fun selectedApps(context: Context): Set<String> =
    context.getSharedPreferences("apps", Context.MODE_PRIVATE).getStringSet("selected", emptySet()).orEmpty()

fun saveSelectedApps(context: Context, apps: Set<String>) =
    context.getSharedPreferences("apps", Context.MODE_PRIVATE).edit().putStringSet("selected", apps).apply()

class SpendListener : NotificationListenerService() {
    override fun onListenerConnected() {
        activeNotifications?.forEach(::record)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = record(sbn)

    private fun record(sbn: StatusBarNotification) {
        if (sbn.packageName !in selectedApps(this)) return
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        // For an SMS app the bank is named by the sender, so other messages are dropped here.
        val bank = Parser.bankIn(appLabel(this, sbn.packageName)) ?: Parser.bankIn(sbn.title) ?: return
        val text = listOf(sbn.title, sbn.body).filter { it.isNotBlank() }.joinToString("\n")
        if (text.isBlank() || Parser.isSecret(text)) return
        val spend = Parser.parse(text)
        Store.get(this).add(
            bank = bank,
            description = spend?.description ?: "Not recognised",
            value = spend?.let { "${it.currency} ${it.value.toPlainString()}" },
            time = sbn.postTime,
            raw = text,
        )
    }
}
