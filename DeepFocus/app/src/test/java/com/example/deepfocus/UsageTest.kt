package com.example.deepfocus

import com.example.deepfocus.timer.*
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset

class UsageTest {
    @Test fun splitsTimeByHourAndStopsAtScreenOff() {
        val result = usage(listOf(Event("a", 1, 3_000_000), Event("", 16, 4_200_000)), 9_000_000, ZoneOffset.UTC)
        assertEquals(1_200_000L, result.apps["a"])
        assertEquals(600_000L, result.hours[0])
        assertEquals(600_000L, result.hours[1])
    }
}
