package com.example.deepfocus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.deepfocus.data.PomodoroPhase
import com.example.deepfocus.data.Store
import com.example.deepfocus.timer.SessionMode
import com.example.deepfocus.ui.components.FocusRing
import com.example.deepfocus.ui.components.PomoBadge
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@Composable
fun ActiveScreen(
    store: Store,
    title: String,
    onDone: () -> Unit,
    onHome: (() -> Unit)? = null,
) {
    var session by remember { mutableStateOf(store.active()) }
    var left by remember { mutableLongStateOf(session?.let(store::remaining) ?: 0) }
    var confirm by remember { mutableStateOf(false) }
    var phaseLabel by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            session = store.active()
            val s = session
            if (s == null) {
                // Session ended — if Pomodoro, advance phase
                val prev = store.active() // already null here; we need to check mode differently
                break
            }
            left = store.remaining(s)
            // Update phase label
            phaseLabel = when {
                s.mode == SessionMode.POMODORO && s.onBreak ->
                    if (s.pomoCycle % 4 == 0) "Long break — rest well" else "Short break — breathe"
                s.mode == SessionMode.POMODORO ->
                    "Cycle ${s.pomoCycle} of ${s.pomoTotal} — deep work"
                s.strict -> "Strict mode — no exit"
                else -> "Stay committed"
            }
            delay(500)
        }
        onDone()
    }

    val s = session ?: return
    val totalMs = s.minutes * 60_000L
    val progress = if (totalMs > 0) left.toFloat() / totalMs else 0f
    val secs = (left + 999) / 1000

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Title
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )

        // Pomodoro cycle dots
        if (s.mode == SessionMode.POMODORO && s.pomoCycle > 0) {
            PomoBadge(cycle = s.pomoCycle, total = s.pomoTotal)
        }

        // Ring with countdown
        FocusRing(progress) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "%02d:%02d".format(secs / 60, secs % 60),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "remaining",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Phase / motivational label
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Text(
                phaseLabel,
                Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        // Session meta
        Text(
            "Started ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.start))}  ·  ${store.blocked.size} apps blocked",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        // Actions
        if (onHome != null) {
            Button(onHome, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(14.dp)) {
                Text("Go to home screen")
            }
        } else when {
            s.mode == SessionMode.STRICT -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        "🔒  Strict mode — this session cannot be ended early.",
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            s.mode == SessionMode.POMODORO -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        "Pomodoro in progress — finish the cycle.",
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            else -> {
                OutlinedButton(
                    onClick = { confirm = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("End session early")
                }
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("End session?") },
            text = { Text("This will be recorded as interrupted.") },
            confirmButton = {
                TextButton(onClick = { store.stopNormal(); confirm = false }) { Text("End session") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text("Keep focusing") }
            },
        )
    }
}
