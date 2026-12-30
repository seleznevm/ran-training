package com.example.ran_training.domain.model

/**
 * Daily practice streak metrics for a learner profile.
 */
data class StreakInfo(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val practicedToday: Boolean = false,
    val sessionsToday: Int = 0,
    val lastSessionEpochMs: Long? = null
)
