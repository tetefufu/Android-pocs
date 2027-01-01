@file:OptIn(ExperimentalMaterial3Api::class)

package dev.pocs.snoozer

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.service.notification.StatusBarNotification
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.pocs.core.*
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {
    private var snoozeLatest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) snoozeLatest = intent.action == ACTION_SNOOZE_LATEST
        setContent {
            MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                App(snoozeLatest) { snoozeLatest = false }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        snoozeLatest = intent.action == ACTION_SNOOZE_LATEST
    }
}

@Composable
private fun App(snoozeLatest: Boolean, latestHandled: () -> Unit) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<String?>(null) }
    val shade by SnoozeListener.shade.collectAsState()
    LifecycleResumeEffect(Unit) {
        access = hasNotificationAccess(context, SnoozeListener::class.java)
        SnoozeListener.instance?.refresh()
        onPauseOrDispose {}
    }
    val askToPost = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        SnoozeListener.instance?.refresh()
    }
    LaunchedEffect(Unit) { askToPost.launch(Manifest.permission.POST_NOTIFICATIONS) }
    // Wait for the list to load before opening the choices for the newest notification.
    LaunchedEffect(snoozeLatest, shade.active) {
        if (snoozeLatest) latest(shade.active)?.let {
            chosen = it.key
            latestHandled()
        }
    }
    Scaffold { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (!access) {
                AccessRequest("Snoozer needs notification access to list and snooze notifications.")
                return@Column
            }
            PrimaryTabRow(selectedTabIndex = tab) {
                listOf("Active", "Snoozed").forEachIndexed { i, name ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(name) })
                }
            }
            val list = if (tab == 0) shade.active else shade.snoozed
            if (list.isEmpty()) Text("Nothing here.", Modifier.padding(16.dp))
            LazyColumn {
                items(list, key = { it.key }) { sbn ->
                    Item(sbn, snoozed = tab == 1) { chosen = sbn.key }
                    HorizontalDivider()
                }
            }
        }
    }
    chosen?.let { key -> SnoozeSheet(key) { chosen = null } }
}

@Composable
private fun Item(sbn: StatusBarNotification, snoozed: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val until = SnoozeListener.wakeTimes(context).getLong(sbn.key, 0)
    ListItem(
        overlineContent = { Text(appLabel(context, sbn.packageName)) },
        headlineContent = { Text(sbn.title.ifBlank { "(no title)" }) },
        supportingContent = {
            Column {
                Text(sbn.body, maxLines = 2)
                if (snoozed && until > 0) Text("Returns ${format(context, until)}")
            }
        },
        modifier = if (snoozed) Modifier else Modifier.clickable(onClick = onClick),
    )
}

private fun format(context: android.content.Context, time: Long) =
    DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)

@Composable
private fun SnoozeSheet(key: String, done: () -> Unit) {
    val context = LocalContext.current
    var pickDate by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf<Long?>(null) }

    fun snooze(until: Long) {
        val listener = SnoozeListener.instance
        val message = when {
            until <= System.currentTimeMillis() -> "Pick a time in the future"
            listener == null -> "Notification access is not connected"
            else -> {
                listener.snooze(key, until)
                "Snoozed until ${format(context, until)}"
            }
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        done()
    }

    ModalBottomSheet(onDismissRequest = done) {
        presets(ZonedDateTime.now()).forEach { preset ->
            val time = preset.at.toInstant().toEpochMilli()
            ListItem(
                headlineContent = { Text(preset.label) },
                trailingContent = { Text(format(context, time)) },
                modifier = Modifier.clickable { snooze(time) },
            )
        }
        ListItem(
            headlineContent = { Text("Pick date and time") },
            modifier = Modifier.clickable { pickDate = true },
        )
    }

    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    date = state.selectedDateMillis
                    pickDate = false
                }) { Text("Next") }
            },
        ) { DatePicker(state) }
    }

    date?.let { day ->
        val now = LocalTime.now()
        val state = rememberTimePickerState(now.hour, now.minute, DateFormat.is24HourFormat(context))
        AlertDialog(
            onDismissRequest = { date = null },
            confirmButton = {
                TextButton(onClick = {
                    // The date picker reports midnight UTC of the chosen day.
                    val at = Instant.ofEpochMilli(day).atZone(ZoneOffset.UTC).toLocalDate()
                        .atTime(state.hour, state.minute).atZone(ZoneId.systemDefault())
                    date = null
                    snooze(at.toInstant().toEpochMilli())
                }) { Text("Snooze") }
            },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(state) } },
        )
    }
}
