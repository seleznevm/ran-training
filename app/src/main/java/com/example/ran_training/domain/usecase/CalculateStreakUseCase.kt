package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.analytics.StreakCalculator
import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StreakInfo
import com.example.ran_training.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Observes and computes daily practice streaks for a learner profile.
 */
class CalculateStreakUseCase(
    private val sessionRepository: SessionRepository,
    private val streakCalculator: StreakCalculator
) {
    fun observeStreak(profileId: Long, dailyGoalMinutes: Int = 0): Flow<StreakInfo> {
        return sessionRepository
            .observeSessions(SessionFilter(profileId = profileId))
            .map { sessions -> streakCalculator.calculate(sessions, dailyGoalMinutes) }
    }

    fun calculate(
        sessions: List<SessionRecord>,
        dailyGoalMinutes: Int = 0,
        nowEpochMs: Long? = null
    ): StreakInfo {
        return if (nowEpochMs != null) {
            streakCalculator.calculate(sessions, dailyGoalMinutes, nowEpochMs)
        } else {
            streakCalculator.calculate(sessions, dailyGoalMinutes)
        }
    }
}
