package com.example.ran_training.data.repository

import com.example.ran_training.data.local.db.dao.ProfileDao
import com.example.ran_training.data.local.db.entity.ProfileEntity
import com.example.ran_training.data.local.db.mapper.toDomain
import com.example.ran_training.data.local.db.mapper.toEntity
import com.example.ran_training.domain.model.UserProfile
import com.example.ran_training.domain.repository.ProfileRepository
import com.example.ran_training.domain.timer.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ProfileRepositoryImpl(
    private val profileDao: ProfileDao,
    private val timeProvider: TimeProvider
) : ProfileRepository {

    private val defaultProfileMutex = Mutex()

    override fun observeProfiles(): Flow<List<UserProfile>> =
        profileDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeProfile(profileId: Long): Flow<UserProfile?> =
        profileDao.observeById(profileId).map { it?.toDomain() }

    override suspend fun getProfileById(profileId: Long): UserProfile? =
        profileDao.getById(profileId)?.toDomain()

    override suspend fun ensureDefaultProfile(): UserProfile = defaultProfileMutex.withLock {
        profileDao.getDefaultProfile()?.let { return it.toDomain() }

        profileDao.getFirstProfile()?.let { existing ->
            profileDao.markAsDefault(existing.id)
            return existing.copy(isDefault = true).toDomain()
        }

        val defaultEntity = ProfileEntity(
            name = DEFAULT_PROFILE_NAME,
            avatarColorHex = DEFAULT_AVATAR_COLOR,
            ageGroup = null,
            notes = "",
            createdAtEpochMs = timeProvider.currentTimeMillis(),
            isDefault = true
        )
        val insertedId = profileDao.insert(defaultEntity)
        defaultEntity.copy(id = insertedId).toDomain()
    }

    override suspend fun createProfile(profile: UserProfile): Long {
        if (profile.isDefault) {
            profileDao.clearDefaultFlags()
        }
        return profileDao.insert(profile.toEntity())
    }

    override suspend fun updateProfile(profile: UserProfile) {
        if (profile.isDefault) {
            profileDao.clearDefaultFlags()
        }
        profileDao.update(profile.toEntity())
    }

    override suspend fun deleteProfile(profileId: Long) {
        val target = profileDao.getById(profileId) ?: return
        profileDao.deleteById(profileId)
        if (target.isDefault || profileDao.count() == 0) {
            ensureDefaultProfile()
        }
    }

    companion object {
        const val DEFAULT_PROFILE_NAME = "Learner"
        const val DEFAULT_AVATAR_COLOR = 0xFF2563EB
    }
}
