package com.example.ran_training.domain.model

/**
 * Aggregated performance analytics computed over a filtered set of [SessionRecord]s.
 */
data class SessionAnalytics(
    val totalSessions: Int = 0,
    val totalItemsNamed: Int = 0,
    val totalPracticeDurationMs: Long = 0L,
    val averageItemsPerSecond: Double = 0.0,
    val bestItemsPerSecond: Double = 0.0,
    val bestDurationMs: Long? = null,
    val averageAccuracyPercent: Double = 0.0,
    val totalErrors: Int = 0,
    val speedDeltaPercent: Double? = null,
    val categoryBreakdown: Map<StimulusCategory, CategoryStats> = emptyMap(),
    val trendPoints: List<TrendPoint> = emptyList()
)

data class CategoryStats(
    val category: StimulusCategory,
    val sessionCount: Int,
    val avgItemsPerSecond: Double,
    val bestItemsPerSecond: Double,
    val avgAccuracyPercent: Double
)

data class TrendPoint(
    val sessionId: Long,
    val timestampEpochMs: Long,
    val itemsPerSecond: Double,
    val durationMs: Long,
    val errorCount: Int,
    val accuracyPercent: Double
)
