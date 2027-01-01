package dev.pocs.spend

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.pocs.core.AccessRequest
import dev.pocs.core.hasNotificationAccess

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) { App() }
        }
    }
}

@Composable
private fun App() {
    val context = LocalContext.current
    var access by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        access = hasNotificationAccess(context, SpendListener::class.java)
        onPauseOrDispose {}
    }
    Scaffold { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (!access) AccessRequest("Spend Log needs notification access to record bank spends.")
            PrimaryTabRow(selectedTabIndex = tab) {
                listOf("Spend", "Unrecognised", "Apps").forEachIndexed { i, name ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(name) })
                }
            }
            if (tab == 2) Apps() else Table(unrecognised = tab == 1)
        }
    }
}

@Composable
private fun Table(unrecognised: Boolean) {
    val context = LocalContext.current
    val store = remember { Store.get(context) }
    val version by store.changes.collectAsState()
    val rows = remember(version, unrecognised) { store.rows().filter { (it.value == null) == unrecognised } }

    if (rows.isEmpty()) Text("Nothing yet.", Modifier.padding(16.dp))
    else if (!unrecognised) Line("Bank", "Description", "Value", FontWeight.Bold)
    LazyColumn {
        items(rows, key = { it.id }) { row ->
            if (unrecognised) {
                ListItem(
                    headlineContent = { Text(Parser.mask(row.raw)) },
                    supportingContent = { Text("${row.bank} · tap to share") },
                    modifier = Modifier.clickable { share(context, "${row.bank}: ${Parser.mask(row.raw)}") },
                )
            } else {
                val time = DateUtils.formatDateTime(
                    context, row.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME
                )
                Line(row.bank, "${row.description}\n$time", row.value.orEmpty())
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun Line(bank: String, description: String, value: String, weight: FontWeight? = null) {
    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(bank, Modifier.weight(1f), fontWeight = weight)
        Text(description, Modifier.weight(2f), fontWeight = weight)
        Text(value, Modifier.weight(1.3f), fontWeight = weight)
    }
}

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share notification text"))
}

@Composable
private fun Apps() {
    val context = LocalContext.current
    val apps = remember {
        val pm = context.packageManager
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .sortedWith(compareBy({ Parser.bankIn(it.second) == null }, { it.second.lowercase() }))
    }
    var selected by remember { mutableStateOf(selectedApps(context)) }
    Text(
        "Tick your HSBC, RAKBANK and Wio apps. If a bank alerts you by SMS, also tick your messaging app.",
        Modifier.padding(16.dp),
    )
    LazyColumn {
        items(apps, key = { it.first }) { (pkg, label) ->
            fun toggle() {
                selected = if (pkg in selected) selected - pkg else selected + pkg
                saveSelectedApps(context, selected)
            }
            Row(Modifier.fillMaxWidth().clickable { toggle() }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = pkg in selected, onCheckedChange = { toggle() })
                Text(label)
            }
        }
    }
}
