package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.analytics.AnalyticsAggregator
import com.example.ran_training.domain.analytics.SessionComparison
import com.example.ran_training.domain.analytics.SessionMetricsCalculator
import com.example.ran_training.domain.model.SessionAnalytics
import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Computes longitudinal analytics over filtered sessions and per-session personal-best comparisons.
 */
class CalculateSessionAnalyticsUseCase(
    private val sessionRepository: SessionRepository,
    private val analyticsAggregator: AnalyticsAggregator,
    private val metricsCalculator: SessionMetricsCalculator
) {
    fun observeAnalytics(filter: SessionFilter = SessionFilter()): Flow<SessionAnalytics> {
        return sessionRepository.observeSessions(filter).map { sessions ->
            analyticsAggregator.aggregate(sessions)
        }
    }

    fun aggregate(sessions: List<SessionRecord>): SessionAnalytics {
        return analyticsAggregator.aggregate(sessions)
    }

    suspend fun compareWithHistory(
        session: SessionRecord,
        recentWindow: Int = 5
    ): SessionComparison {
        val history = sessionRepository.observeSessions(
            SessionFilter(
                profileId = session.profileId,
                category = session.category,
                trainingMode = session.trainingMode
            )
        ).first()
        return metricsCalculator.compareWithHistory(session, history, recentWindow)
    }
}
