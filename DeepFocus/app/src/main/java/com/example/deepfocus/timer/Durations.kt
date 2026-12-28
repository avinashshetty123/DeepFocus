package com.example.deepfocus.timer

object Durations {
    val presets = listOf(15, 25, 45, 60, 90, 120)
    const val DEFAULT = 25
    private const val MIN = 1
    private const val MAX = 720

    /** Returns the minutes if the text is a whole number in range, otherwise null. */
    fun parse(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in MIN..MAX }

    fun format(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "$h h"
            else -> "$h h $m min"
        }
    }
}
