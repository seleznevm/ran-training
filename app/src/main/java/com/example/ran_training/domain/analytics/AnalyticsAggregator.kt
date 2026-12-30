package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.CategoryStats
import com.example.ran_training.domain.model.SessionAnalytics
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.TrendPoint

/**
 * Aggregates longitudinal [SessionRecord] history into [SessionAnalytics] for dashboards and charts.
 */
class AnalyticsAggregator {

    fun aggregate(sessions: List<SessionRecord>): SessionAnalytics {
        if (sessions.isEmpty()) return SessionAnalytics()

        val chronological = sessions.sortedBy { it.timestampEpochMs }
        val totalSessions = chronological.size
        val totalItemsNamed = chronological.sumOf { it.completedItems }
        val totalPracticeDurationMs = chronological.sumOf { it.durationMs.coerceAtLeast(0L) }
        val averageItemsPerSecond = chronological.map { it.itemsPerSecond }.average()
        val bestItemsPerSecond = chronological.maxOf { it.itemsPerSecond }
        val bestDurationMs = chronological
            .map { it.durationMs }
            .filter { it > 0L }
            .minOrNull()
        val averageAccuracyPercent = chronological.map { it.accuracyPercent }.average()
        val totalErrors = chronological.sumOf { it.errorCount.coerceAtLeast(0) }

        val speedDeltaPercent = computeSpeedDeltaPercent(chronological)

        val categoryBreakdown = chronological
            .groupBy { it.category }
            .mapValues { (category, records) ->
                CategoryStats(
                    category = category,
                    sessionCount = records.size,
                    avgItemsPerSecond = records.map { it.itemsPerSecond }.average(),
                    bestItemsPerSecond = records.maxOf { it.itemsPerSecond },
                    avgAccuracyPercent = records.map { it.accuracyPercent }.average()
                )
            }

        val trendPoints = chronological.map { record ->
            TrendPoint(
                sessionId = record.id,
                timestampEpochMs = record.timestampEpochMs,
                itemsPerSecond = record.itemsPerSecond,
                durationMs = record.durationMs,
                errorCount = record.errorCount,
                accuracyPercent = record.accuracyPercent
            )
        }

        return SessionAnalytics(
            totalSessions = totalSessions,
            totalItemsNamed = totalItemsNamed,
            totalPracticeDurationMs = totalPracticeDurationMs,
            averageItemsPerSecond = averageItemsPerSecond,
            bestItemsPerSecond = bestItemsPerSecond,
            bestDurationMs = bestDurationMs,
            averageAccuracyPercent = averageAccuracyPercent,
            totalErrors = totalErrors,
            speedDeltaPercent = speedDeltaPercent,
            categoryBreakdown = categoryBreakdown,
            trendPoints = trendPoints
        )
    }

    private fun computeSpeedDeltaPercent(chronological: List<SessionRecord>): Double? {
        if (chronological.size < 2) return null
        val windowSize = (chronological.size / 2).coerceIn(1, 5)
        val recentAvg = chronological.takeLast(windowSize).map { it.itemsPerSecond }.average()
        val previousSlice = chronological
            .dropLast(windowSize)
            .takeLast(windowSize)
        if (previousSlice.isEmpty()) return null
        val previousAvg = previousSlice.map { it.itemsPerSecond }.average()
        if (previousAvg <= 0.0) return null
        return ((recentAvg - previousAvg) / previousAvg) * 100.0
    }
}
