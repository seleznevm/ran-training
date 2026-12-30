package com.example.ran_training.domain.repository

import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.TrainingMode
import kotlinx.coroutines.flow.Flow

/**
 * Persistence port for RAN/RAS/Stroop training sessions.
 */
interface SessionRepository {
    fun observeSessions(filter: SessionFilter = SessionFilter()): Flow<List<SessionRecord>>

    fun observeRecentSessions(profileId: Long, limit: Int = 10): Flow<List<SessionRecord>>

    suspend fun getSessionById(sessionId: Long): SessionRecord?

    suspend fun saveSession(session: SessionRecord): Long

    suspend fun updateSessionNotes(sessionId: Long, notes: String)

    suspend fun deleteSession(sessionId: Long)

    suspend fun deleteSessionsForProfile(profileId: Long)

    suspend fun getPersonalBest(
        profileId: Long,
        category: StimulusCategory,
        trainingMode: TrainingMode,
        totalItems: Int
    ): SessionRecord?

    suspend fun getSessionsForExport(filter: SessionFilter = SessionFilter()): List<SessionRecord>
}
