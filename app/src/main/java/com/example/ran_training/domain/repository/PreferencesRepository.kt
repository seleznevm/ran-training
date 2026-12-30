package com.example.ran_training.domain.repository

import com.example.ran_training.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Persistence port for application-wide preferences backed by Jetpack DataStore.
 */
interface PreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>

    suspend fun getPreferences(): UserPreferences

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences)

    suspend fun setActiveProfileId(profileId: Long)

    suspend fun setOnboardingCompleted(completed: Boolean)
}
