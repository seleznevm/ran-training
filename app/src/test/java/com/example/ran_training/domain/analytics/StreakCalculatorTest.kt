package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.timer.TimeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class StreakCalculatorTest {

    private val utc = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 6, 15)
    private val nowEpochMs = epochMsFor(today, hour = 14)

    private val calculator = StreakCalculator(object : TimeProvider {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun currentTimeMillis(): Long = nowEpochMs
    })

    @Test
    fun calculate_emptySessions_returnsZeroStreak() {
        val info = calculator.calculate(emptyList(), nowEpochMs = nowEpochMs, zoneId = utc)
        assertEquals(0, info.currentStreakDays)
        assertEquals(0, info.longestStreakDays)
        assertFalse(info.practicedToday)
        assertEquals(0, info.sessionsToday)
    }

    @Test
    fun calculate_consecutiveDaysEndingToday_countsFullStreak() {
        val sessions = listOf(
            sessionOn(today.minusDays(3)),
            sessionOn(today.minusDays(2)),
            sessionOn(today.minusDays(1)),
            sessionOn(today)
        )

        val info = calculator.calculate(sessions, nowEpochMs = nowEpochMs, zoneId = utc)

        assertEquals(4, info.currentStreakDays)
        assertEquals(4, info.longestStreakDays)
        assertTrue(info.practicedToday)
        assertEquals(1, info.sessionsToday)
    }

    @Test
    fun calculate_consecutiveDaysEndingYesterday_keepsActiveStreakAlive() {
        val sessions = listOf(
            sessionOn(today.minusDays(3)),
            sessionOn(today.minusDays(2)),
            sessionOn(today.minusDays(1))
        )

        val info = calculator.calculate(sessions, nowEpochMs = nowEpochMs, zoneId = utc)

        assertEquals(3, info.currentStreakDays)
        assertEquals(3, info.longestStreakDays)
        assertFalse(info.practicedToday)
        assertEquals(0, info.sessionsToday)
    }

    @Test
    fun calculate_brokenStreak_resetsCurrentButPreservesLongest() {
        val sessions = listOf(
            // Historical 4-day streak
            sessionOn(today.minusDays(10)),
            sessionOn(today.minusDays(9)),
            sessionOn(today.minusDays(8)),
            sessionOn(today.minusDays(7)),
            // Gap of several days, last practice 2 days ago -> current streak is 0
            sessionOn(today.minusDays(2))
        )

        val info = calculator.calculate(sessions, nowEpochMs = nowEpochMs, zoneId = utc)

        assertEquals(0, info.currentStreakDays)
        assertEquals(4, info.longestStreakDays)
        assertFalse(info.practicedToday)
    }

    @Test
    fun calculate_multipleSessionsOnSameDay_countsDayOnceAndTracksSessionsToday() {
        val sessions = listOf(
            sessionOn(today.minusDays(1), hour = 9),
            sessionOn(today.minusDays(1), hour = 18),
            sessionOn(today, hour = 8),
            sessionOn(today, hour = 11),
            sessionOn(today, hour = 13)
        )

        val info = calculator.calculate(sessions, nowEpochMs = nowEpochMs, zoneId = utc)

        assertEquals(2, info.currentStreakDays)
        assertEquals(2, info.longestStreakDays)
        assertTrue(info.practicedToday)
        assertEquals(3, info.sessionsToday)
    }

    private fun epochMsFor(date: LocalDate, hour: Int = 10): Long =
        date.atTime(hour, 0).toInstant(utc).toEpochMilli()

    private fun sessionOn(date: LocalDate, hour: Int = 10, durationMs: Long = 30_000L) = SessionRecord(
        id = 0L,
        profileId = 1L,
        timestampEpochMs = epochMsFor(date, hour),
        category = StimulusCategory.LETTERS,
        trainingMode = TrainingMode.STANDARD_RAN,
        language = StimulusLanguage.EN,
        rows = 5,
        columns = 10,
        totalItems = 50,
        completedItems = 50,
        durationMs = durationMs,
        errorCount = 0,
        itemsPerSecond = 1.67,
        avgTimePerItemMs = 600.0,
        accuracyPercent = 100.0,
        matrixSeed = 1L
    )
}
