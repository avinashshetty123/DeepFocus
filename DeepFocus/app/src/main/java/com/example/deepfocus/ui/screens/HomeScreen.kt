package com.example.deepfocus.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.deepfocus.timer.Durations
import com.example.deepfocus.timer.SessionMode
import com.example.deepfocus.timer.Stats
import com.example.deepfocus.ui.components.FocusRing
import com.example.deepfocus.ui.components.StatCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    stats: Stats,
    mode: SessionMode,
    onMode: (SessionMode) -> Unit,
    onStartFocus: (Int, SessionMode) -> Unit,
) {
    var minutes by rememberSaveable { mutableIntStateOf(Durations.DEFAULT) }
    var showCustom by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
    val isPomodoro = mode == SessionMode.POMODORO

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "DeepFocus",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(date, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Ring — shows pomo 25 min fixed or selected minutes
        FocusRing(if (isPomodoro) 1f else minutes / 120f) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isPomodoro) {
                    Text("25", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                    Text("min × 4 cycles", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("$minutes", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                    Text("minutes", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Duration chips — hidden in Pomodoro mode
        AnimatedVisibility(!isPomodoro) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Durations.presets.forEach { preset ->
                    FilterChip(
                        selected = minutes == preset,
                        onClick = { minutes = preset },
                        label = { Text(Durations.format(preset)) },
                        shape = RoundedCornerShape(50),
                    )
                }
                FilterChip(
                    selected = minutes !in Durations.presets,
                    onClick = { showCustom = true },
                    label = { Text("Custom") },
                    shape = RoundedCornerShape(50),
                )
            }
        }

        // Mode selector
        ModeSelector(mode, onMode)

        // Start button
        Button(
            onClick = { onStartFocus(if (isPomodoro) 25 else minutes, mode) },
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                if (isPomodoro) "Start Pomodoro" else "Start Focus",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Stats row
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Today", Durations.format(stats.today), Modifier.weight(1f))
            StatCard("Sessions", "${stats.completed}", Modifier.weight(1f))
            StatCard("Streak", "${stats.streak} d", Modifier.weight(1f))
        }
    }

    if (showCustom) {
        CustomDurationDialog(
            onDismiss = { showCustom = false },
            onConfirm = { minutes = it; showCustom = false },
        )
    }
}

@Composable
private fun ModeSelector(current: SessionMode, onSelect: (SessionMode) -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Session mode", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ModeRow(
                title = "Normal",
                subtitle = "You can end the session early",
                selected = current == SessionMode.NORMAL,
                onClick = { onSelect(SessionMode.NORMAL) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            ModeRow(
                title = "Strict",
                subtitle = "No stop button — commit fully",
                selected = current == SessionMode.STRICT,
                onClick = { onSelect(SessionMode.STRICT) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            ModeRow(
                title = "Pomodoro",
                subtitle = "25 min work · 5 min break · 4 cycles",
                selected = current == SessionMode.POMODORO,
                onClick = { onSelect(SessionMode.POMODORO) },
            )
        }
    }
}

@Composable
private fun ModeRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun CustomDurationDialog(onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val parsed = Durations.parse(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Custom duration") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Minutes (1–720)") },
                isError = text.isNotEmpty() && parsed == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
            )
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let(onConfirm) }, enabled = parsed != null) { Text("Set") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
