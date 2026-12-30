package com.example.ran_training.data.repository

import com.example.ran_training.data.local.db.dao.SessionDao
import com.example.ran_training.data.local.db.mapper.toDomain
import com.example.ran_training.data.local.db.mapper.toEntity
import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SessionRepositoryImpl(
    private val sessionDao: SessionDao
) : SessionRepository {

    override fun observeSessions(filter: SessionFilter): Flow<List<SessionRecord>> {
        val flow = if (filter.limit != null && filter.limit > 0) {
            sessionDao.observeFilteredWithLimit(
                profileId = filter.profileId,
                category = filter.category,
                trainingMode = filter.trainingMode,
                fromEpochMs = filter.fromEpochMs,
                toEpochMs = filter.toEpochMs,
                limit = filter.limit
            )
        } else {
            sessionDao.observeFiltered(
                profileId = filter.profileId,
                category = filter.category,
                trainingMode = filter.trainingMode,
                fromEpochMs = filter.fromEpochMs,
                toEpochMs = filter.toEpochMs
            )
        }
        return flow.map { list -> list.map { it.toDomain() } }
    }

    override fun observeRecentSessions(profileId: Long, limit: Int): Flow<List<SessionRecord>> =
        sessionDao.observeRecent(profileId = profileId, limit = limit.coerceAtLeast(1))
            .map { list -> list.map { it.toDomain() } }

    override suspend fun getSessionById(sessionId: Long): SessionRecord? =
        sessionDao.getById(sessionId)?.toDomain()

    override suspend fun saveSession(session: SessionRecord): Long =
        sessionDao.insert(session.toEntity())

    override suspend fun updateSessionNotes(sessionId: Long, notes: String) {
        sessionDao.updateNotes(sessionId = sessionId, notes = notes)
    }

    override suspend fun deleteSession(sessionId: Long) {
        sessionDao.deleteById(sessionId)
    }

    override suspend fun deleteSessionsForProfile(profileId: Long) {
        sessionDao.deleteByProfileId(profileId)
    }

    override suspend fun getPersonalBest(
        profileId: Long,
        category: StimulusCategory,
        trainingMode: TrainingMode,
        totalItems: Int
    ): SessionRecord? = sessionDao.getPersonalBest(
        profileId = profileId,
        category = category,
        trainingMode = trainingMode,
        totalItems = totalItems
    )?.toDomain()

    override suspend fun getSessionsForExport(filter: SessionFilter): List<SessionRecord> {
        val entities = if (filter.limit != null && filter.limit > 0) {
            sessionDao.getFilteredWithLimit(
                profileId = filter.profileId,
                category = filter.category,
                trainingMode = filter.trainingMode,
                fromEpochMs = filter.fromEpochMs,
                toEpochMs = filter.toEpochMs,
                limit = filter.limit
            )
        } else {
            sessionDao.getFiltered(
                profileId = filter.profileId,
                category = filter.category,
                trainingMode = filter.trainingMode,
                fromEpochMs = filter.fromEpochMs,
                toEpochMs = filter.toEpochMs
            )
        }
        return entities.map { it.toDomain() }
    }
}
