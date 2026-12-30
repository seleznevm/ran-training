package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.analytics.AnalyticsAggregator
import com.example.ran_training.domain.analytics.StreakCalculator
import com.example.ran_training.domain.model.SessionAnalytics
import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StreakInfo
import com.example.ran_training.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Combined dashboard snapshot for the Home screen.
 */
data class DashboardSummary(
    val analytics: SessionAnalytics = SessionAnalytics(),
    val streak: StreakInfo = StreakInfo(),
    val recentSessions: List<SessionRecord> = emptyList()
)

/**
 * Combines session analytics, daily streak info, and recent sessions for a learner profile.
 */
class GetDashboardSummaryUseCase(
    private val sessionRepository: SessionRepository,
    private val analyticsAggregator: AnalyticsAggregator,
    private val streakCalculator: StreakCalculator
) {
    fun observeSummary(profileId: Long, recentLimit: Int = 5): Flow<DashboardSummary> {
        return sessionRepository
            .observeSessions(SessionFilter(profileId = profileId))
            .map { sessions ->
                val analytics = analyticsAggregator.aggregate(sessions)
                val streak = streakCalculator.calculate(sessions)
                val recent = sessions
                    .sortedByDescending { it.timestampEpochMs }
                    .take(recentLimit.coerceAtLeast(0))
                DashboardSummary(
                    analytics = analytics,
                    streak = streak,
                    recentSessions = recent
                )
            }
    }
}
