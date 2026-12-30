package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TrainingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SessionMetricsCalculatorTest {

    private lateinit var calculator: SessionMetricsCalculator

    @Before
    fun setUp() {
        calculator = SessionMetricsCalculator()
    }

    @Test
    fun calculateItemsPerSecond_handlesNormalAndNonPositiveDuration() {
        assertEquals(2.0, calculator.calculateItemsPerSecond(50, 25_000L), 0.0001)
        assertEquals(0.0, calculator.calculateItemsPerSecond(50, 0L), 0.0001)
        assertEquals(0.0, calculator.calculateItemsPerSecond(50, -500L), 0.0001)
        assertEquals(0.0, calculator.calculateItemsPerSecond(0, 10_000L), 0.0001)
    }

    @Test
    fun calculateAvgTimePerItemMs_handlesNormalAndEdgeCases() {
        assertEquals(500.0, calculator.calculateAvgTimePerItemMs(50, 25_000L), 0.0001)
        assertEquals(0.0, calculator.calculateAvgTimePerItemMs(0, 25_000L), 0.0001)
        assertEquals(0.0, calculator.calculateAvgTimePerItemMs(50, 0L), 0.0001)
    }

    @Test
    fun calculateAccuracyPercent_computesAndClampsCorrectly() {
        assertEquals(100.0, calculator.calculateAccuracyPercent(50, 0), 0.0001)
        assertEquals(94.0, calculator.calculateAccuracyPercent(50, 3), 0.0001)
        assertEquals(0.0, calculator.calculateAccuracyPercent(50, 60), 0.0001)
        assertEquals(100.0, calculator.calculateAccuracyPercent(50, -2), 0.0001)
        assertEquals(0.0, calculator.calculateAccuracyPercent(0, 0), 0.0001)
    }

    @Test
    fun compareWithHistory_firstSession_isNewPersonalBest() {
        val current = makeSession(id = 1L, itemsPerSec = 2.0, durationMs = 25_000L, timestamp = 1_000L)

        val comparison = calculator.compareWithHistory(current, emptyList())

        assertTrue(comparison.isNewPersonalBest)
        assertEquals(current, comparison.personalBest)
        assertNull(comparison.deltaFromBestItemsPerSec)
        assertNull(comparison.recentAverageItemsPerSec)
        assertEquals(0, comparison.recentSampleSize)
    }

    @Test
    fun compareWithHistory_detectsNewPersonalBestAndComputesDeltas() {
        val prior1 = makeSession(id = 1L, itemsPerSec = 1.5, durationMs = 33_333L, timestamp = 1_000L)
        val prior2 = makeSession(id = 2L, itemsPerSec = 2.0, durationMs = 25_000L, timestamp = 2_000L)
        val current = makeSession(id = 3L, itemsPerSec = 2.5, durationMs = 20_000L, timestamp = 3_000L)

        val comparison = calculator.compareWithHistory(current, listOf(prior1, prior2))

        assertTrue(comparison.isNewPersonalBest)
        assertEquals(current, comparison.personalBest)
        assertEquals(0.5, comparison.deltaFromBestItemsPerSec!!, 0.0001)
        assertEquals(-5_000L, comparison.deltaFromBestDurationMs)
        assertEquals(1.75, comparison.recentAverageItemsPerSec!!, 0.0001)
        assertEquals(0.75, comparison.deltaFromRecentAvgItemsPerSec!!, 0.0001)
        assertEquals(2, comparison.recentSampleSize)
    }

    @Test
    fun compareWithHistory_slowerThanBest_notNewPersonalBest() {
        val best = makeSession(id = 1L, itemsPerSec = 2.5, durationMs = 20_000L, timestamp = 1_000L)
        val current = makeSession(id = 2L, itemsPerSec = 2.0, durationMs = 25_000L, timestamp = 2_000L)

        val comparison = calculator.compareWithHistory(current, listOf(best))

        assertFalse(comparison.isNewPersonalBest)
        assertEquals(best, comparison.personalBest)
        assertEquals(-0.5, comparison.deltaFromBestItemsPerSec!!, 0.0001)
        assertEquals(5_000L, comparison.deltaFromBestDurationMs)
    }

    @Test
    fun compareWithHistory_rollingAverageUsesLast5InSameModeAndGridOnly() {
        // 7 prior sessions in same mode/grid: oldest 2 have very low speed (0.5, 0.5),
        // most recent 5 have speeds 1.0, 2.0, 3.0, 2.0, 2.0 -> avg = 2.0
        val sameModeHistory = listOf(
            makeSession(id = 1L, itemsPerSec = 0.5, durationMs = 100_000L, timestamp = 100L),
            makeSession(id = 2L, itemsPerSec = 0.5, durationMs = 100_000L, timestamp = 200L),
            makeSession(id = 3L, itemsPerSec = 1.0, durationMs = 50_000L, timestamp = 300L),
            makeSession(id = 4L, itemsPerSec = 2.0, durationMs = 25_000L, timestamp = 400L),
            makeSession(id = 5L, itemsPerSec = 3.0, durationMs = 16_666L, timestamp = 500L),
            makeSession(id = 6L, itemsPerSec = 2.0, durationMs = 25_000L, timestamp = 600L),
            makeSession(id = 7L, itemsPerSec = 2.0, durationMs = 25_000L, timestamp = 700L)
        )
        // Distractor sessions with different grid, mode, or category that must be excluded
        val distractors = listOf(
            makeSession(id = 8L, itemsPerSec = 9.0, durationMs = 5_000L, timestamp = 800L, rows = 4, columns = 6),
            makeSession(id = 9L, itemsPerSec = 9.0, durationMs = 5_000L, timestamp = 850L, category = StimulusCategory.DIGITS),
            makeSession(id = 10L, itemsPerSec = 9.0, durationMs = 5_000L, timestamp = 900L, mode = TrainingMode.RAS_ALTERNATING)
        )
        val current = makeSession(id = 11L, itemsPerSec = 2.5, durationMs = 20_000L, timestamp = 1_000L)

        // Include current itself in history list to verify self-exclusion
        val comparison = calculator.compareWithHistory(
            current = current,
            historyInSameMode = sameModeHistory + distractors + current,
            recentWindow = 5
        )

        assertFalse(comparison.isNewPersonalBest) // id=5 had 3.0 items/sec
        assertEquals(5L, comparison.personalBest?.id)
        assertEquals(5, comparison.recentSampleSize)
        assertEquals(2.0, comparison.recentAverageItemsPerSec!!, 0.0001)
        assertEquals(0.5, comparison.deltaFromRecentAvgItemsPerSec!!, 0.0001)
    }

    private fun makeSession(
        id: Long,
        itemsPerSec: Double,
        durationMs: Long,
        timestamp: Long,
        rows: Int = 5,
        columns: Int = 10,
        category: StimulusCategory = StimulusCategory.LETTERS,
        mode: TrainingMode = TrainingMode.STANDARD_RAN
    ) = SessionRecord(
        id = id,
        profileId = 1L,
        timestampEpochMs = timestamp,
        category = category,
        trainingMode = mode,
        language = StimulusLanguage.EN,
        rows = rows,
        columns = columns,
        totalItems = rows * columns,
        completedItems = rows * columns,
        durationMs = durationMs,
        errorCount = 0,
        selfCorrectionCount = 0,
        itemsPerSecond = itemsPerSec,
        avgTimePerItemMs = if (rows * columns > 0) durationMs.toDouble() / (rows * columns) else 0.0,
        accuracyPercent = 100.0,
        matrixSeed = 1L
    )
}
