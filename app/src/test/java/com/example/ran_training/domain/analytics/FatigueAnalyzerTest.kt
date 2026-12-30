package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FatigueAnalyzerTest {

    private val analyzer = FatigueAnalyzer()

    @Test
    fun detectsFatigueSignalWhenLateRowsDominateErrors() {
        val s1 = sampleSession(id = 1L, category = StimulusCategory.LETTERS, errors = 5)
        // Row 4 (indices 30..39) and Row 5 (indices 40..49) have 4 of 5 errors -> 80%
        val insights = analyzer.analyze(
            sessions = listOf(s1),
            errorIndicesBySession = mapOf(1L to setOf(2, 31, 35, 42, 48))
        )

        assertEquals(5, insights.totalMarkedErrors)
        assertEquals(listOf(1, 0, 0, 2, 2), insights.rowErrorCounts)
        assertEquals(80, insights.lateRowErrorSharePercent)
        assertTrue(insights.hasFatigueSignal)
    }

    @Test
    fun noFatigueSignalWhenErrorsAreUniformOrEarly() {
        val s1 = sampleSession(id = 1L, category = StimulusCategory.DIGITS, errors = 5)
        val insights = analyzer.analyze(
            sessions = listOf(s1),
            errorIndicesBySession = mapOf(1L to setOf(0, 11, 22, 33, 44))
        )

        assertEquals(listOf(1, 1, 1, 1, 1), insights.rowErrorCounts)
        assertEquals(40, insights.lateRowErrorSharePercent)
        assertFalse(insights.hasFatigueSignal)
    }

    private fun sampleSession(
        id: Long,
        category: StimulusCategory,
        errors: Int
    ) = SessionRecord(
        id = id,
        profileId = 1L,
        timestampEpochMs = 1_000L,
        category = category,
        trainingMode = TrainingMode.STANDARD_RAN,
        language = StimulusLanguage.RU,
        rows = 5,
        columns = 10,
        totalItems = 50,
        completedItems = 50,
        durationMs = 25_000L,
        errorCount = errors,
        selfCorrectionCount = 0,
        itemsPerSecond = 2.0,
        avgTimePerItemMs = 500.0,
        accuracyPercent = 90.0,
        matrixSeed = 1L,
        timerMode = TimerMode.STOPWATCH
    )
}
