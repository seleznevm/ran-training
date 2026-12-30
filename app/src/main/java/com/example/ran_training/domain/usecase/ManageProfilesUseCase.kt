package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.model.UserProfile
import com.example.ran_training.domain.repository.PreferencesRepository
import com.example.ran_training.domain.repository.ProfileRepository
import com.example.ran_training.domain.timer.TimeProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Coordinates learner profile CRUD operations and active profile selection.
 */
class ManageProfilesUseCase(
    private val profileRepository: ProfileRepository,
    private val preferencesRepository: PreferencesRepository,
    private val timeProvider: TimeProvider
) {
    fun observeProfiles(): Flow<List<UserProfile>> = profileRepository.observeProfiles()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeActiveProfile(): Flow<UserProfile?> {
        return preferencesRepository
            .observePreferences()
            .map { it.activeProfileId }
            .distinctUntilChanged()
            .flatMapLatest { activeId -> profileRepository.observeProfile(activeId) }
    }

    suspend fun ensureDefaultProfile(): UserProfile {
        val defaultProfile = profileRepository.ensureDefaultProfile()
        val prefs = preferencesRepository.getPreferences()
        val active = profileRepository.getProfileById(prefs.activeProfileId)
        if (active == null) {
            preferencesRepository.setActiveProfileId(defaultProfile.id)
        }
        return defaultProfile
    }

    suspend fun createProfile(
        name: String,
        avatarColorHex: Long = DEFAULT_AVATAR_COLOR,
        ageGroup: String? = null,
        notes: String = "",
        setAsActive: Boolean = true
    ): Long {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Profile name must not be blank" }

        val newId = profileRepository.createProfile(
            UserProfile(
                name = trimmedName,
                avatarColorHex = avatarColorHex,
                ageGroup = ageGroup?.trim()?.takeIf { it.isNotEmpty() },
                notes = notes.trim(),
                createdAtEpochMs = timeProvider.currentTimeMillis(),
                isDefault = false
            )
        )
        if (setAsActive) {
            preferencesRepository.setActiveProfileId(newId)
        }
        return newId
    }

    suspend fun updateProfile(profile: UserProfile) {
        val trimmedName = profile.name.trim()
        require(trimmedName.isNotEmpty()) { "Profile name must not be blank" }
        profileRepository.updateProfile(
            profile.copy(
                name = trimmedName,
                ageGroup = profile.ageGroup?.trim()?.takeIf { it.isNotEmpty() },
                notes = profile.notes.trim()
            )
        )
    }

    suspend fun selectActiveProfile(profileId: Long) {
        val target = profileRepository.getProfileById(profileId) ?: return
        preferencesRepository.setActiveProfileId(target.id)
    }

    suspend fun deleteProfile(profileId: Long) {
        val prefs = preferencesRepository.getPreferences()
        profileRepository.deleteProfile(profileId)
        val fallback = profileRepository.ensureDefaultProfile()
        if (prefs.activeProfileId == profileId) {
            preferencesRepository.setActiveProfileId(fallback.id)
        }
    }

    companion object {
        const val DEFAULT_AVATAR_COLOR: Long = 0xFF2563EB
    }
}
