package dev.pocs.snoozer

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.service.notification.StatusBarNotification
import dev.pocs.core.appLabel
import dev.pocs.core.title

const val ACTION_SNOOZE_LATEST = "dev.pocs.snoozer.SNOOZE_LATEST"

/** The newest notification worth snoozing; [active] is already sorted newest first. */
fun latest(active: List<StatusBarNotification>): StatusBarNotification? =
    active.firstOrNull { it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }

/** The notification that stays in the shade as a shortcut into the app. */
object Pinned {
    private const val ID = 1
    private const val CHANNEL = "pinned"

    fun show(context: Context, active: List<StatusBarNotification>) {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Pinned shortcut", NotificationManager.IMPORTANCE_LOW)
        )
        val newest = latest(active)
        val text = newest?.let { "Latest: ${appLabel(context, it.packageName)} · ${it.title}" } ?: "Nothing to snooze"
        val open = open(context, null)
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(dev.pocs.core.R.drawable.ic_app)
            .setContentTitle("Snoozer")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
        if (newest != null) builder.addAction(action(context, "Snooze latest", open(context, ACTION_SNOOZE_LATEST)))
        builder.addAction(action(context, "Open", open))
        manager.notify(ID, builder.build())
    }

    fun hide(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(ID)

    private fun open(context: Context, action: String?) = PendingIntent.getActivity(
        context,
        if (action == null) 0 else 1,
        Intent(context, MainActivity::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(context: Context, label: String, intent: PendingIntent) = Notification.Action.Builder(
        Icon.createWithResource(context, dev.pocs.core.R.drawable.ic_app), label, intent
    ).build()
}
