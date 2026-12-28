package com.example.deepfocus.timer

import java.time.LocalDate

/** Session modes */
enum class SessionMode { NORMAL, STRICT, POMODORO }

data class Session(
    val start: Long,
    val end: Long,
    val boot: Int,
    val elapsedEnd: Long,
    val minutes: Int,
    val strict: Boolean,
    val mode: SessionMode = SessionMode.NORMAL,
    /** Which Pomodoro cycle we are on (1-based). 0 = not a pomo session. */
    val pomoCycle: Int = 0,
    /** Total pomo cycles planned (default 4). */
    val pomoTotal: Int = 4,
    /** True when we are in a short break between pomo cycles. */
    val onBreak: Boolean = false,
) {
    /** Within one boot use the monotonic clock so changing the phone time has no effect. */
    fun remaining(now: Long, elapsed: Long, bootNow: Int): Long =
        (if (bootNow == boot) elapsedEnd - elapsed else end - now).coerceIn(0, minutes * 60_000L)
}

data class Record(val day: LocalDate, val minutes: Int, val completed: Boolean, val hour: Int = 0)

data class Stats(
    val today: Int,
    val week: Int,
    val total: Int,
    val completed: Int,
    val interrupted: Int,
    val longest: Int,
    val streak: Int,
    val days: List<Int>,
)

fun stats(records: List<Record>, today: LocalDate): Stats {
    val done = records.filter { it.completed }
    val days = done.map { it.day }.toSet()
    var day = if (today in days) today else today.minusDays(1)
    var streak = 0
    while (day in days) { streak++; day = day.minusDays(1) }
    return Stats(
        today       = done.filter { it.day == today }.sumOf { it.minutes },
        week        = done.filter { it.day > today.minusDays(7) }.sumOf { it.minutes },
        total       = done.sumOf { it.minutes },
        completed   = done.size,
        interrupted = records.size - done.size,
        longest     = done.maxOfOrNull { it.minutes } ?: 0,
        streak      = streak,
        days        = (6 downTo 0).map { ago ->
            done.filter { it.day == today.minusDays(ago.toLong()) }.sumOf { it.minutes }
        },
    )
}
