package com.example.deepfocus.ui.screens

import android.app.usage.UsageStatsManager
import android.app.usage.UsageEvents
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.deepfocus.data.Store
import com.example.deepfocus.timer.*
import com.example.deepfocus.ui.components.StatCard
import java.time.*

private fun readUsage(context: Context): Usage {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    val from = LocalDate.now().minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
    val source = context.getSystemService(UsageStatsManager::class.java).queryEvents(from, now)
    val events = mutableListOf<Event>()
    val e = UsageEvents.Event()
    while (source.getNextEvent(e)) {
        if (e.eventType in listOf(1, 2, 16)) events += Event(e.packageName, e.eventType, e.timeStamp)
    }
    val home = context.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
        .map { it.activityInfo.packageName }.toSet()
    val result = usage(events, now, zone)
    // Home screen time is not app use, so leave it out of the app list.
    return result.copy(apps = result.apps.filterKeys { it !in home })
}

private fun appName(context: Context, pkg: String): String = try {
    context.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() }
} catch (e: android.content.pm.PackageManager.NameNotFoundException) { pkg }

private fun clock(hour: Int) = "%02d:00".format(hour)

@Composable
private fun HourChart(title: String, values: List<Long>) {
    val max = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(3.dp), Alignment.Bottom) {
                values.forEach {
                    Box(Modifier.weight(1f).height((3 + 77f * it / max).dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape))
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                listOf("00", "06", "12", "18", "23").forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@Composable
fun Insights(store: Store) {
    val context = LocalContext.current
    var data by remember { mutableStateOf<Usage?>(null) }
    LifecycleResumeEffect(Unit) {
        data = readUsage(context)
        onPauseOrDispose {}
    }
    val records = store.records()
    val attempts = store.attempts()
    val done = records.filter { it.completed }
    val average = if (done.isEmpty()) 0 else done.sumOf { it.minutes } / done.size
    val rate = if (records.isEmpty()) 0 else done.size * 100 / records.size
    val focusHour = done.groupBy { it.hour }.maxByOrNull { e -> e.value.sumOf { it.minutes } }?.key
    val temptation = attempts.groupingBy { it.second }.eachCount().maxByOrNull { it.value }
    val tryHour = attempts.groupingBy { Instant.ofEpochMilli(it.first).atZone(ZoneId.systemDefault()).hour }
        .eachCount().maxByOrNull { it.value }?.key
    val top = data?.apps?.entries?.sortedByDescending { it.value }?.take(6).orEmpty()

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard("Average session", Durations.format(average), Modifier.weight(1f))
        StatCard("Completion rate", if (records.isEmpty()) "None yet" else "$rate%", Modifier.weight(1f))
    }
    HourChart("When you focus", (0..23).map { h -> done.filter { it.hour == h }.sumOf { it.minutes }.toLong() })

    if (top.isEmpty()) {
        Text("To see which apps you use and when, allow usage access for DeepFocus. If you already have, there is no activity yet.")
        Button({ context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) { Text("Open usage access") }
    } else {
        Text("Most used apps, last 7 days", style = MaterialTheme.typography.titleMedium)
        top.forEach { (pkg, ms) ->
            Column {
                Text("${appName(context, pkg)}: ${Durations.format((ms / 60_000).toInt())}")
                LinearProgressIndicator({ ms.toFloat() / top.first().value }, Modifier.fillMaxWidth())
            }
        }
        HourChart("When you use your phone", data!!.hours)
    }

    val tips = buildList {
        if (records.size < 3) add("Finish a few sessions to get better suggestions.")
        else if (rate < 70) add("You finish $rate% of sessions. Try shorter ones, around 25 minutes.")
        focusHour?.let { add("Most of your focused time starts around ${clock(it)}. Plan hard work there.") }
        temptation?.let { add("You tried to open ${appName(context, it.key)} ${it.value} times while focusing.") }
        tryHour?.let { add("Urges peak around ${clock(it)}. Start a Strict session just before.") }
        top.firstOrNull()?.takeIf { it.key !in store.blocked }?.let {
            add("${appName(context, it.key)} is your most used app and is not blocked.")
        }
    }
    Text("What to improve", style = MaterialTheme.typography.titleMedium)
    tips.forEach { Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(16.dp)) } }
}
