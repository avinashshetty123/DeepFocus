# DeepFocus

A personal Android focus/productivity app that blocks distracting apps while you work, with a Pomodoro mode, strict mode, session statistics, and device-admin uninstall protection.

---

## Features

| Feature | Details |
|---|---|
| **App blocking** | Blocks any installed app you choose via an Accessibility Service. The moment a blocked app opens, DeepFocus replaces it with a lock screen showing the remaining time. |
| **Normal mode** | Standard focus session with a configurable duration (1–720 min). You can end it early. |
| **Strict mode** | No stop button. Once started, the session runs to completion. The only exits are force-stop, ADB, or safe mode (see Limits). |
| **Pomodoro mode** | 4 × 25-minute work blocks separated by 5-minute short breaks, with a 15-minute long break after the 4th cycle. Cycle progress is shown as dots on the active screen. |
| **Countdown timer** | Large MM:SS countdown with an animated tick ring that drains as time passes. A soft glow pulses behind the ring. |
| **Uninstall protection** | Activate DeepFocus as a Device Admin app (Settings screen). This prevents uninstalling without first manually revoking admin rights in Android settings. During a strict session, a warning is shown when you try to deactivate admin. |
| **Statistics** | Daily bar chart (7 days), total focused time, completed/interrupted counts, longest session, day streak. |
| **Insights** | Most-used apps, hourly phone-use chart, hourly focus chart, personalised tips (completion rate, best focus hour, most-tempting app). |
| **Clock-change proof** | Uses the monotonic elapsed-realtime clock within a boot, so changing the phone's clock does not affect the countdown. After a reboot the wall clock is used. |
| **Dark theme** | Deep indigo/violet palette, OLED-friendly near-black background. |

---

## Requirements

- Android 8.0 (API 26) or higher
- JDK 17
- Android SDK (install via Android Studio or the command-line tools)

---

## Setup (one time)

1. **Install JDK 17** — [Adoptium](https://adoptium.net/) or any distribution.

2. **Install the Android SDK** — easiest way is to install [Android Studio](https://developer.android.com/studio) and open it once so it downloads the SDK.

3. **Create `local.properties`** in the `DeepFocus/` folder (same level as `build.gradle.kts`):

   ```
   # Windows
   sdk.dir=C\:\\Users\\YOUR_NAME\\AppData\\Local\\Android\\Sdk

   # macOS
   sdk.dir=/Users/YOUR_NAME/Library/Android/sdk

   # Linux
   sdk.dir=/home/YOUR_NAME/Android/Sdk
   ```

4. **Enable USB debugging on your phone:**
   - Settings → About phone → tap **Build number** 7 times
   - Settings → Developer options → enable **USB debugging**
   - Connect via USB and accept the prompt on the phone

---

## Build & install

```bash
# Windows
.\gradlew.bat testDebugUnitTest installDebug

# macOS / Linux
chmod +x gradlew
./gradlew testDebugUnitTest installDebug
```

The APK is also at `app/build/outputs/apk/debug/app-debug.apk` if you want to sideload it manually.

> **Android 13+ sideload note:** If Android blocks the accessibility service for sideloaded apps, open App info for DeepFocus → three-dot menu → **Allow restricted settings**.

---

## First-run checklist

1. **Enable the accessibility service**
   Settings tab → tap **Open accessibility settings** → find DeepFocus → toggle on.

2. **Disable battery optimisation** (optional but recommended)
   Settings tab → **Battery settings** → find DeepFocus → set to "Unrestricted" or "Don't optimise".

3. **Activate device admin** (optional, for uninstall protection)
   Settings tab → **Activate device admin** → confirm.
   To undo: Android Settings → Security → Device admin apps → DeepFocus → Deactivate.

4. **Pick apps to block**
   Blocked tab → tick the apps you want blocked during sessions.

5. **Start a session**
   Home tab → choose a mode → tap **Start Focus** or **Start Pomodoro**.

---

## Session modes explained

### Normal
- Choose any duration from the presets (15, 25, 45, 60, 90, 120 min) or enter a custom value.
- An "End session early" button is available; ending early records the session as interrupted.

### Strict
- Same duration picker as Normal.
- No stop button is shown once the session starts.
- The device admin warning fires if you try to deactivate admin rights mid-session.

### Pomodoro
- Fixed 25-minute work blocks.
- After each work block: 5-minute short break (15-minute long break after every 4th cycle).
- 4 cycles total (100 minutes of focused work + breaks).
- Cycle progress shown as dots (●●○○) on the active screen.
- Cannot be ended early.

---

## Architecture

```
app/src/main/java/com/example/deepfocus/
├── blocking/
│   ├── BlockActivity.kt          # Full-screen lock shown when a blocked app opens
│   ├── BlockerService.kt         # Accessibility service — reads foreground package name only
│   └── DeepFocusAdminReceiver.kt # Device admin receiver for uninstall protection
├── data/
│   └── Store.kt                  # All persistence (SharedPreferences), session lifecycle
├── timer/
│   ├── Durations.kt              # Preset list, parse/format helpers
│   ├── Session.kt                # Session data class, Stats, stats()
│   └── Usage.kt                  # Phone usage event processing
├── ui/
│   ├── components/
│   │   └── Components.kt         # FocusRing, StatCard, PomoBadge
│   ├── navigation/
│   │   └── DeepFocusApp.kt       # Nav scaffold, session start/advance logic
│   ├── screens/
│   │   ├── ActiveScreen.kt       # Running session UI (timer, ring, phase label)
│   │   ├── HomeScreen.kt         # Mode selector, duration picker, start button
│   │   ├── Insights.kt           # Usage stats, tips
│   │   └── OtherScreens.kt       # Blocked apps, Statistics, Settings
│   └── theme/
│       └── Theme.kt              # Dark colour scheme (deep indigo/violet)
└── MainActivity.kt
```

**Key design decisions:**
- No ViewModel, no Room, no Hilt — kept intentionally minimal.
- Storage is `SharedPreferences` with synchronous `commit()` for session state so a crash or kill doesn't lose the session.
- The monotonic clock (`SystemClock.elapsedRealtime`) is used within a boot to make the countdown immune to clock changes. After a reboot the wall clock takes over.
- The accessibility service is bound by Android and restarts after reboot automatically — no separate foreground service or boot receiver needed.

---

## Limits

These are hard Android limits that cannot be worked around without root or Device Owner mode:

| Bypass | Effect |
|---|---|
| Force stop | Kills the accessibility service; blocking stops until the app is reopened |
| Uninstall (without device admin) | Removes the app entirely |
| Uninstall (with device admin) | Requires manual deactivation in Android Settings first |
| Safe mode | Third-party accessibility services are disabled |
| ADB (`adb uninstall`) | Bypasses device admin |
| Factory reset | Removes everything |
| Turning off accessibility service manually | Stops blocking |

---

## Not included (intentional)

- Room / DataStore
- Hilt / dependency injection
- ViewModels
- Notifications
- Light theme
- UsageStatsManager-based blocking (accessibility service is used instead)
- Instrumented / UI tests
- Device Owner mode (would require enterprise enrolment)

---

## License

Personal use. No licence granted for redistribution.
