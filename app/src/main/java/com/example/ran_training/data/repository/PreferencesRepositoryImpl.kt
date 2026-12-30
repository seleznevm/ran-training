package com.example.ran_training.data.repository

import com.example.ran_training.data.local.datastore.PreferencesDataStore
import com.example.ran_training.domain.model.UserPreferences
import com.example.ran_training.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow

class PreferencesRepositoryImpl(
    private val preferencesDataStore: PreferencesDataStore
) : PreferencesRepository {

    override fun observePreferences(): Flow<UserPreferences> =
        preferencesDataStore.preferencesFlow

    override suspend fun getPreferences(): UserPreferences =
        preferencesDataStore.getPreferences()

    override suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        preferencesDataStore.updatePreferences(transform)
    }

    override suspend fun setActiveProfileId(profileId: Long) {
        preferencesDataStore.setActiveProfileId(profileId)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        preferencesDataStore.setOnboardingCompleted(completed)
    }
}
