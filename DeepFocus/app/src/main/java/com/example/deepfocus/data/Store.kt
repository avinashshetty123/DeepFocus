package com.example.deepfocus.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.example.deepfocus.timer.*
import java.time.*

class Store(private val context: Context) {
    private val prefs = context.getSharedPreferences("deepfocus", Context.MODE_PRIVATE)
    private fun boot() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    var blocked: Set<String>
        get() = prefs.getStringSet("blocked", emptySet())!!.toSet()
        set(v) { prefs.edit().putStringSet("blocked", v).apply() }

    /** Start a normal or strict session. */
    fun start(minutes: Int, mode: SessionMode) {
        if (active() != null) return
        val now    = System.currentTimeMillis()
        val length = minutes * 60_000L
        val strict = mode == SessionMode.STRICT
        // format: start,end,boot,elapsedEnd,minutes,strict,mode,pomoCycle,pomoTotal,onBreak
        prefs.edit().putString(
            "session",
            "$now,${now + length},${boot()},${SystemClock.elapsedRealtime() + length},$minutes,$strict,${mode.name},0,4,false"
        ).commit()
    }

    /** Start a Pomodoro session (cycle 1 of [total]). */
    fun startPomodoro(workMinutes: Int = 25, total: Int = 4) {
        if (active() != null) return
        val now    = System.currentTimeMillis()
        val length = workMinutes * 60_000L
        prefs.edit().putString(
            "session",
            "$now,${now + length},${boot()},${SystemClock.elapsedRealtime() + length},$workMinutes,false,${SessionMode.POMODORO.name},1,$total,false"
        ).commit()
    }

    private fun saved(): Session? = prefs.getString("session", null)?.split(",")?.let { p ->
        if (p.size < 6) return null
        val mode       = if (p.size > 6) runCatching { SessionMode.valueOf(p[6]) }.getOrDefault(SessionMode.NORMAL) else SessionMode.NORMAL
        val pomoCycle  = if (p.size > 7) p[7].toIntOrNull() ?: 0 else 0
        val pomoTotal  = if (p.size > 8) p[8].toIntOrNull() ?: 4 else 4
        val onBreak    = if (p.size > 9) p[9].toBooleanStrictOrNull() ?: false else false
        Session(p[0].toLong(), p[1].toLong(), p[2].toInt(), p[3].toLong(), p[4].toInt(),
                p[5].toBoolean(), mode, pomoCycle, pomoTotal, onBreak)
    }

    fun remaining(s: Session) = s.remaining(System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot())

    @Synchronized
    fun active(): Session? {
        val s = saved() ?: return null
        if (remaining(s) > 0) return s
        finish(s, true)
        return null
    }

    fun stopNormal() { active()?.takeIf { !it.strict && it.mode != SessionMode.POMODORO }?.let { finish(it, false) } }

    /**
     * Called when a Pomodoro work block ends naturally.
     * Advances to break, or to next cycle, or finishes the full set.
     * Returns the next phase description, or null if the full set is done.
     */
    @Synchronized
    fun advancePomodoro(): PomodoroPhase {
        val s = saved() ?: return PomodoroPhase.Done
        if (s.mode != SessionMode.POMODORO) return PomodoroPhase.Done
        val isLongBreak = s.pomoCycle % 4 == 0
        return if (!s.onBreak) {
            // transition to break
            val breakMins = if (isLongBreak) 15 else 5
            val now    = System.currentTimeMillis()
            val length = breakMins * 60_000L
            prefs.edit().putString(
                "session",
                "$now,${now + length},${boot()},${SystemClock.elapsedRealtime() + length},$breakMins,false,${SessionMode.POMODORO.name},${s.pomoCycle},${s.pomoTotal},true"
            ).commit()
            if (isLongBreak) PomodoroPhase.LongBreak(breakMins) else PomodoroPhase.ShortBreak(breakMins)
        } else {
            // break ended — start next cycle or finish
            val nextCycle = s.pomoCycle + 1
            if (nextCycle > s.pomoTotal) {
                prefs.edit().remove("session").commit()
                recordPomodoro(s)
                PomodoroPhase.Done
            } else {
                val workMins = 25
                val now    = System.currentTimeMillis()
                val length = workMins * 60_000L
                prefs.edit().putString(
                    "session",
                    "$now,${now + length},${boot()},${SystemClock.elapsedRealtime() + length},$workMins,false,${SessionMode.POMODORO.name},$nextCycle,${s.pomoTotal},false"
                ).commit()
                PomodoroPhase.Work(nextCycle, s.pomoTotal)
            }
        }
    }

    private fun recordPomodoro(s: Session) {
        val history = prefs.getString("history", "")!!
        prefs.edit().putString("history", history + "${s.start},${s.pomoTotal * 25},true\n").commit()
    }

    private fun finish(s: Session, completed: Boolean) {
        val history = prefs.getString("history", "")!!
        prefs.edit().remove("session")
            .putString("history", history + "${s.start},${s.minutes},$completed\n").commit()
    }

    fun logAttempt(pkg: String) {
        val now  = System.currentTimeMillis()
        val last = attempts().lastOrNull { it.second == pkg }?.first ?: 0L
        if (now - last < 10_000) return
        val lines = prefs.getString("attempts", "")!!.lines().filter { it.isNotBlank() }.takeLast(999)
        prefs.edit().putString("attempts", (lines + "$now,$pkg").joinToString("\n")).apply()
    }

    fun attempts(): List<Pair<Long, String>> = prefs.getString("attempts", "")!!.lines()
        .filter { it.isNotBlank() }.map { it.substringBefore(',').toLong() to it.substringAfter(',') }

    fun records(): List<Record> = prefs.getString("history", "")!!.lines().filter { it.isNotBlank() }.map {
        val (start, minutes, completed) = it.split(",")
        val time = Instant.ofEpochMilli(start.toLong()).atZone(ZoneId.systemDefault())
        Record(time.toLocalDate(), minutes.toInt(), completed.toBoolean(), time.hour)
    }
}

sealed class PomodoroPhase {
    data class Work(val cycle: Int, val total: Int) : PomodoroPhase()
    data class ShortBreak(val minutes: Int) : PomodoroPhase()
    data class LongBreak(val minutes: Int) : PomodoroPhase()
    object Done : PomodoroPhase()
}
