package com.example.deepfocus.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.deepfocus.data.Store
import com.example.deepfocus.timer.Durations
import com.example.deepfocus.timer.Stats
import com.example.deepfocus.ui.components.StatCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private data class App(val pkg: String, val name: String, val icon: android.graphics.drawable.Drawable)

private fun loadApps(context: Context): List<App> {
    val pm    = context.packageManager
    val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(query, 0)
        .filter { it.activityInfo.packageName !in setOf(context.packageName, "com.android.settings") }
        .map { App(it.activityInfo.packageName, it.loadLabel(pm).toString(), it.loadIcon(pm)) }
        .distinctBy { it.pkg }.sortedBy { it.name.lowercase() }
}

@Composable
fun AppsScreen(store: Store) {
    val context  = LocalContext.current
    var apps     by remember { mutableStateOf<List<App>>(emptyList()) }
    var selected by remember { mutableStateOf(store.blocked) }
    var search   by remember { mutableStateOf("") }
    val locked   = store.active() != null

    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { loadApps(context) } }
    fun save(v: Set<String>) { selected = v; store.blocked = v }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        Text("Blocked apps", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            if (locked) "🔒 Locked during a session" else "${selected.size} app${if (selected.size == 1) "" else "s"} selected",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search apps") },
            singleLine = true,
            shape = RoundedCornerShape(50),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton({ save(apps.map { it.pkg }.toSet()) }, enabled = !locked) { Text("Select all") }
            TextButton({ save(emptySet()) }, enabled = !locked) { Text("Clear all") }
        }
        if (apps.isEmpty()) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(apps.filter { it.name.contains(search, true) }, key = { it.pkg }) { app ->
                val on = app.pkg in selected
                Card(
                    modifier = Modifier.fillMaxWidth().toggleable(on, enabled = !locked) {
                        save(if (it) selected + app.pkg else selected - app.pkg)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (on) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                         else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            remember(app.pkg) { app.icon.toBitmap(96, 96).asImageBitmap() },
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(app.name, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                            Text(app.pkg, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(on, null, enabled = !locked)
                    }
                }
            }
        }
    }
}

@Composable
fun StatsScreen(s: Stats, store: Store) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Statistics", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        // Weekly bar chart
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(Durations.format(s.week), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Focused in the last 7 days", color = MaterialTheme.colorScheme.onSurfaceVariant)
                val max = (s.days.maxOrNull() ?: 0).coerceAtLeast(1)
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                    s.days.forEachIndexed { i, minutes ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.width(28.dp).height((4 + 120 * minutes / max).dp)
                                    .background(
                                        if (minutes > 0) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        RoundedCornerShape(6.dp),
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                LocalDate.now().minusDays(6L - i).dayOfWeek
                                    .getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }

        listOf(
            ("Total focused" to Durations.format(s.total)) to ("Today" to Durations.format(s.today)),
            ("Completed" to "${s.completed}") to ("Interrupted" to "${s.interrupted}"),
            ("Longest" to Durations.format(s.longest)) to ("Streak" to "${s.streak} days"),
        ).forEach { (a, b) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(a.first, a.second, Modifier.weight(1f))
                StatCard(b.first, b.second, Modifier.weight(1f))
            }
        }

        Insights(store)
    }
}

@Composable
fun SettingsScreen(enabled: Boolean) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        // Accessibility service status
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (enabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                 else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
            ),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Blocking service: ${if (enabled) "✅ ON" else "❌ OFF"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Text(
                    "DeepFocus uses an accessibility service to detect which app is in the foreground. It reads no screen content and sends nothing off your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Open accessibility settings") }
            }
        }

        // Battery optimisation
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Battery optimisation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "If blocking stops by itself, disable battery restrictions for DeepFocus so Android doesn't kill the service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Battery settings") }
            }
        }

        // Uninstall protection
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🔒 Uninstall protection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "To make DeepFocus harder to remove during a session, set it as a Device Admin app. This prevents uninstalling without first revoking admin rights.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        val intent = Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(
                                android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                                android.content.ComponentName(context, com.example.deepfocus.blocking.DeepFocusAdminReceiver::class.java),
                            )
                            putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                "Prevents uninstalling DeepFocus while a session is active.")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Activate device admin") }
                Text(
                    "To uninstall: Settings → Security → Device admin apps → DeepFocus → Deactivate, then uninstall.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Limits notice
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Text(
                "Known limits: safe mode, ADB, and factory reset bypass all blocking. Device admin does not survive a factory reset.",
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
