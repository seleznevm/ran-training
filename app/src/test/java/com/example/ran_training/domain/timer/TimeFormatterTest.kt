package com.example.ran_training.domain.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun formatElapsed_tenthsAndHundredths() {
        assertEquals("00:00.0", TimeFormatter.formatElapsed(0L, showHundredths = false))
        assertEquals("00:00.00", TimeFormatter.formatElapsed(0L, showHundredths = true))
        assertEquals("00:00.0", TimeFormatter.formatElapsed(-150L, showHundredths = false))

        assertEquals("00:24.8", TimeFormatter.formatElapsed(24_830L, showHundredths = false))
        assertEquals("00:24.83", TimeFormatter.formatElapsed(24_830L, showHundredths = true))

        assertEquals("02:05.9", TimeFormatter.formatElapsed(125_990L, showHundredths = false))
        assertEquals("02:05.99", TimeFormatter.formatElapsed(125_990L, showHundredths = true))
    }

    @Test
    fun formatCountdown_ceilAbove10SecondsAndTenthsBelow10Seconds() {
        assertEquals("01:00", TimeFormatter.formatCountdown(60_000L))
        assertEquals("00:11", TimeFormatter.formatCountdown(10_100L))
        assertEquals("00:09.8", TimeFormatter.formatCountdown(9_850L))
        assertEquals("00:00", TimeFormatter.formatCountdown(0L))
    }

    @Test
    fun formatDurationShort_formatsSecondsAndMinutes() {
        assertEquals("24.8s", TimeFormatter.formatDurationShort(24_800L))
        assertEquals("1m 12s", TimeFormatter.formatDurationShort(72_000L))
    }

    @Test
    fun calculateCountdownProgress_andTargetPace() {
        assertEquals(0f, TimeFormatter.calculateCountdownProgress(0L, 0L), 0.001f)
        assertEquals(0.5f, TimeFormatter.calculateCountdownProgress(5_000L, 10_000L), 0.001f)
        assertEquals(1f, TimeFormatter.calculateCountdownProgress(15_000L, 10_000L), 0.001f)

        assertEquals(2.5, TimeFormatter.calculateTargetPace(50, 20_000L), 0.0001)
        assertEquals(0.0, TimeFormatter.calculateTargetPace(50, 0L), 0.0001)
    }
}
