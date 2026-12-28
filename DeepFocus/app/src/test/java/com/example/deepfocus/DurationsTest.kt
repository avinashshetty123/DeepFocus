package com.example.deepfocus

import com.example.deepfocus.timer.Durations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DurationsTest {
    @Test fun acceptsValidInput() = assertEquals(30, Durations.parse(" 30 "))

    @Test fun rejectsInvalidInput() {
        listOf("", "0", "-5", "721", "1.5", "abc").forEach { assertNull(it, Durations.parse(it)) }
    }

    @Test fun formatsHoursAndMinutes() {
        assertEquals("45 min", Durations.format(45))
        assertEquals("2 h", Durations.format(120))
        assertEquals("1 h 30 min", Durations.format(90))
    }
}
