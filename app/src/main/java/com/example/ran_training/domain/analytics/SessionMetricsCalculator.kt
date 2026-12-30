package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.SessionRecord

/**
 * Core per-session speed and accuracy metrics.
 */
data class ComputedSessionMetrics(
    val itemsPerSecond: Double,
    val avgTimePerItemMs: Double,
    val accuracyPercent: Double
)

/**
 * Post-session comparison against historical performance in the same mode and grid size.
 */
data class SessionComparison(
    val personalBest: SessionRecord? = null,
    val deltaFromBestItemsPerSec: Double? = null,
    val deltaFromBestDurationMs: Long? = null,
    val recentAverageItemsPerSec: Double? = null,
    val deltaFromRecentAvgItemsPerSec: Double? = null,
    val recentSampleSize: Int = 0,
    val isNewPersonalBest: Boolean = false
)

/**
 * Pure-Kotlin calculator for RAN/RAS/Stroop clinical speed, accuracy, and personal-best deltas.
 */
class SessionMetricsCalculator {

    fun calculateItemsPerSecond(completedItems: Int, durationMs: Long): Double {
        if (completedItems <= 0 || durationMs <= 0L) return 0.0
        return completedItems.toDouble() / (durationMs.toDouble() / 1000.0)
    }

    fun calculateAvgTimePerItemMs(completedItems: Int, durationMs: Long): Double {
        if (completedItems <= 0 || durationMs <= 0L) return 0.0
        return durationMs.toDouble() / completedItems.toDouble()
    }

    fun calculateAccuracyPercent(completedItems: Int, errorCount: Int): Double {
        if (completedItems <= 0) return 0.0
        val safeErrors = errorCount.coerceAtLeast(0)
        val correct = (completedItems - safeErrors).toDouble()
        return ((correct / completedItems.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    fun calculateMetrics(
        completedItems: Int,
        durationMs: Long,
        errorCount: Int
    ): ComputedSessionMetrics {
        return ComputedSessionMetrics(
            itemsPerSecond = calculateItemsPerSecond(completedItems, durationMs),
            avgTimePerItemMs = calculateAvgTimePerItemMs(completedItems, durationMs),
            accuracyPercent = calculateAccuracyPercent(completedItems, errorCount)
        )
    }

    /**
     * Compares [current] against prior sessions in [historyInSameMode] matching the same
     * category, training mode, and grid dimensions (`rows` x `columns`).
     */
    fun compareWithHistory(
        current: SessionRecord,
        historyInSameMode: List<SessionRecord>,
        recentWindow: Int = 5
    ): SessionComparison {
        val comparableHistory = historyInSameMode.filter { candidate ->
            (current.id == 0L || candidate.id != current.id) &&
                candidate.category == current.category &&
                candidate.trainingMode == current.trainingMode &&
                candidate.rows == current.rows &&
                candidate.columns == current.columns
        }

        if (comparableHistory.isEmpty()) {
            return SessionComparison(
                personalBest = if (current.itemsPerSecond > 0.0) current else null,
                deltaFromBestItemsPerSec = null,
                deltaFromBestDurationMs = null,
                recentAverageItemsPerSec = null,
                deltaFromRecentAvgItemsPerSec = null,
                recentSampleSize = 0,
                isNewPersonalBest = current.itemsPerSecond > 0.0
            )
        }

        val previousBest = comparableHistory.maxWith(
            compareBy<SessionRecord> { it.itemsPerSecond }
                .thenByDescending { -it.durationMs }
        )

        val isNewBest = current.itemsPerSecond > previousBest.itemsPerSecond
        val effectiveBest = if (isNewBest) current else previousBest

        val recentSessions = comparableHistory
            .sortedByDescending { it.timestampEpochMs }
            .take(recentWindow.coerceAtLeast(1))

        val recentAvg = recentSessions.map { it.itemsPerSecond }.average()

        return SessionComparison(
            personalBest = effectiveBest,
            deltaFromBestItemsPerSec = current.itemsPerSecond - previousBest.itemsPerSecond,
            deltaFromBestDurationMs = current.durationMs - previousBest.durationMs,
            recentAverageItemsPerSec = recentAvg,
            deltaFromRecentAvgItemsPerSec = current.itemsPerSecond - recentAvg,
            recentSampleSize = recentSessions.size,
            isNewPersonalBest = isNewBest
        )
    }
}
