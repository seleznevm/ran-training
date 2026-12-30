package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.analytics.SessionMetricsCalculator
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.repository.SessionRepository

/**
 * Outcome of persisting a completed training session.
 */
data class SaveSessionResult(
    val sessionId: Long,
    val savedRecord: SessionRecord,
    val isNewPersonalBest: Boolean,
    val previousBest: SessionRecord?
)

/**
 * Computes authoritative speed/accuracy metrics, checks personal-best status, and persists
 * a completed [SessionRecord].
 */
class SaveSessionUseCase(
    private val sessionRepository: SessionRepository,
    private val metricsCalculator: SessionMetricsCalculator
) {
    suspend operator fun invoke(record: SessionRecord): SaveSessionResult {
        val computed = metricsCalculator.calculateMetrics(
            completedItems = record.completedItems,
            durationMs = record.durationMs,
            errorCount = record.errorCount
        )

        val previousBest = sessionRepository.getPersonalBest(
            profileId = record.profileId,
            category = record.category,
            trainingMode = record.trainingMode,
            totalItems = record.totalItems
        )

        val normalized = record.copy(
            itemsPerSecond = computed.itemsPerSecond,
            avgTimePerItemMs = computed.avgTimePerItemMs,
            accuracyPercent = computed.accuracyPercent
        )

        val newId = sessionRepository.saveSession(normalized)
        val saved = normalized.copy(id = newId)

        val isNewPersonalBest = computed.itemsPerSecond > 0.0 &&
            (previousBest == null || computed.itemsPerSecond > previousBest.itemsPerSecond)

        return SaveSessionResult(
            sessionId = newId,
            savedRecord = saved,
            isNewPersonalBest = isNewPersonalBest,
            previousBest = previousBest
        )
    }
}
