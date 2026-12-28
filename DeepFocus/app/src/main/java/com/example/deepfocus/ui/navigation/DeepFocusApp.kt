package com.example.deepfocus.ui.navigation

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.deepfocus.blocking.isBlockerEnabled
import com.example.deepfocus.data.PomodoroPhase
import com.example.deepfocus.data.Store
import com.example.deepfocus.timer.SessionMode
import com.example.deepfocus.timer.stats
import com.example.deepfocus.ui.screens.*
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Filled.Home),
    Blocked("blocked", "Blocked", Icons.Filled.Lock),
    Statistics("statistics", "Stats", Icons.Filled.DateRange),
    Settings("settings", "Settings", Icons.Filled.Settings),
}

@Composable
fun DeepFocusApp() {
    val navController = rememberNavController()
    val currentRoute  = navController.currentBackStackEntryAsState().value?.destination?.route
    val context       = LocalContext.current
    val store         = remember { Store(context.applicationContext) }
    val snackbar      = remember { SnackbarHostState() }
    val scope         = rememberCoroutineScope()

    var running by remember { mutableStateOf(store.active() != null) }
    var enabled by remember { mutableStateOf(isBlockerEnabled(context)) }
    var mode    by rememberSaveable { mutableStateOf(SessionMode.NORMAL) }

    LifecycleResumeEffect(Unit) {
        running = store.active() != null
        enabled = isBlockerEnabled(context)
        onPauseOrDispose {}
    }

    if (running) {
        Column {
            if (!enabled) Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
            ) { Text("Blocking is OFF — tap to enable") }

            ActiveScreen(
                store = store,
                title = when (store.active()?.mode) {
                    SessionMode.POMODORO -> "Pomodoro session"
                    SessionMode.STRICT   -> "Strict focus"
                    else                 -> "Focus mode"
                },
                onDone = {
                    // If Pomodoro, advance phase; otherwise just mark done
                    val s = store.active()
                    if (s?.mode == SessionMode.POMODORO) {
                        when (val phase = store.advancePomodoro()) {
                            is PomodoroPhase.Done -> running = false
                            else -> { /* still running — LaunchedEffect will pick up new session */ }
                        }
                    } else {
                        running = false
                    }
                },
            )
        }
        return
    }

    val summary = stats(store.records(), LocalDate.now())

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = Destination.Home.route, Modifier.padding(padding)) {
            composable(Destination.Home.route) {
                HomeScreen(summary, mode, { mode = it }) { minutes, selectedMode ->
                    val problem = when {
                        !enabled -> "Turn on the blocking service in Settings first."
                        store.blocked.isEmpty() -> "Pick at least one app under Blocked."
                        else -> null
                    }
                    if (problem == null) {
                        if (selectedMode == SessionMode.POMODORO) store.startPomodoro()
                        else store.start(minutes, selectedMode)
                        running = true
                    } else scope.launch { snackbar.showSnackbar(problem) }
                }
            }
            composable(Destination.Blocked.route) { AppsScreen(store) }
            composable(Destination.Statistics.route) { StatsScreen(summary, store) }
            composable(Destination.Settings.route) { SettingsScreen(enabled) }
        }
    }
}
