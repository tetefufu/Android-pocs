package dev.pocs.core

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

fun hasNotificationAccess(context: Context, service: Class<out NotificationListenerService>): Boolean =
    context.getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(ComponentName(context, service))

val StatusBarNotification.title: String
    get() = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()

val StatusBarNotification.body: String
    get() = (notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
        ?: notification.extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()

fun appLabel(context: Context, packageName: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
}.getOrDefault(packageName)

@Composable
fun AccessRequest(reason: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(reason)
        Text(
            "If Android says the setting is restricted: open this app's App info, tap the top-right menu, " +
                "choose \"Allow restricted settings\", then try again."
        )
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
            Text("Grant notification access")
        }
    }
}
