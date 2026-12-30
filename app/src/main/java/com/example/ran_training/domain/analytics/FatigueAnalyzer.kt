package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory

/**
 * Row-level error heatmap and attention fatigue insights computed from session history
 * and cell-level error indices.
 */
data class FatigueInsights(
    val rowErrorCounts: List<Int> = List(5) { 0 },
    val totalMarkedErrors: Int = 0,
    val lateRowErrorSharePercent: Int = 0,
    val hasFatigueSignal: Boolean = false,
    val categoryErrorRates: List<CategoryErrorStat> = emptyList()
)

data class CategoryErrorStat(
    val category: StimulusCategory,
    val sessionCount: Int,
    val avgErrorsPerSession: Double,
    val avgAccuracyPercent: Double
)

class FatigueAnalyzer {

    fun analyze(
        sessions: List<SessionRecord>,
        errorIndicesBySession: Map<Long, Set<Int>>
    ): FatigueInsights {
        if (sessions.isEmpty()) return FatigueInsights()

        val rowBuckets = IntArray(5)
        var totalMarked = 0

        for (session in sessions) {
            val indices = errorIndicesBySession[session.id].orEmpty()
            if (indices.isEmpty() || session.rows <= 0 || session.columns <= 0) continue
            for (cellIdx in indices) {
                val rawRow = cellIdx / session.columns
                // Normalize row into 5 quintile buckets (0..4) across any grid height
                val bucket = ((rawRow.toFloat() / session.rows.toFloat()) * 5f)
                    .toInt()
                    .coerceIn(0, 4)
                rowBuckets[bucket]++
                totalMarked++
            }
        }

        val lateErrors = rowBuckets[3] + rowBuckets[4]
        val lateSharePct = if (totalMarked > 0) {
            ((lateErrors.toFloat() / totalMarked.toFloat()) * 100f).toInt()
        } else {
            0
        }
        // Expected uniform share for rows 4-5 is 40%; >= 52% with >= 4 errors indicates fatigue
        val hasFatigue = totalMarked >= 4 && lateSharePct >= 52

        val categoryStats = sessions
            .groupBy { it.category }
            .map { (cat, list) ->
                CategoryErrorStat(
                    category = cat,
                    sessionCount = list.size,
                    avgErrorsPerSession = list.map { it.errorCount }.average(),
                    avgAccuracyPercent = list.map { it.accuracyPercent }.average()
                )
            }
            .sortedByDescending { it.avgErrorsPerSession }

        return FatigueInsights(
            rowErrorCounts = rowBuckets.toList(),
            totalMarkedErrors = totalMarked,
            lateRowErrorSharePercent = lateSharePct,
            hasFatigueSignal = hasFatigue,
            categoryErrorRates = categoryStats
        )
    }
}
