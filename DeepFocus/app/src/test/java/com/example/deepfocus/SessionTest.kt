package com.example.deepfocus

import com.example.deepfocus.timer.*
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SessionTest {
    private val s = Session(0, 60_000, 1, 500_000, 1, false)

    @Test fun clockChangeIgnoredWithinBoot() = assertEquals(40_000L, s.remaining(999_999, 460_000, 1))
    @Test fun usesWallClockAfterReboot() = assertEquals(20_000L, s.remaining(40_000, 5, 2))
    @Test fun expiredIsZero() = assertEquals(0L, s.remaining(90_000, 600_000, 1))

    @Test fun countsStreakAndInterruptions() {
        val today = LocalDate.of(2026, 1, 10)
        val result = stats(listOf(Record(today, 25, true), Record(today.minusDays(1), 15, true),
            Record(today, 60, false)), today)
        assertEquals(2, result.streak)
        assertEquals(25, result.today)
        assertEquals(1, result.interrupted)
    }
}
