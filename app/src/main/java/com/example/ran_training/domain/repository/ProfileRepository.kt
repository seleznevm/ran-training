package com.example.ran_training.domain.repository

import com.example.ran_training.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * Persistence port for learner profiles.
 */
interface ProfileRepository {
    fun observeProfiles(): Flow<List<UserProfile>>

    fun observeProfile(profileId: Long): Flow<UserProfile?>

    suspend fun getProfileById(profileId: Long): UserProfile?

    /**
     * Guarantees at least one default learner profile exists and returns it.
     */
    suspend fun ensureDefaultProfile(): UserProfile

    suspend fun createProfile(profile: UserProfile): Long

    suspend fun updateProfile(profile: UserProfile)

    suspend fun deleteProfile(profileId: Long)
}
