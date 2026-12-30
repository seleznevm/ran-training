package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow

/**
 * Retrieves, observes, updates notes on, and deletes historical training sessions.
 */
class GetHistoryUseCase(
    private val sessionRepository: SessionRepository
) {
    fun observeSessions(filter: SessionFilter = SessionFilter()): Flow<List<SessionRecord>> {
        return sessionRepository.observeSessions(filter)
    }

    fun observeRecent(profileId: Long, limit: Int = 10): Flow<List<SessionRecord>> {
        return sessionRepository.observeRecentSessions(profileId, limit)
    }

    suspend fun getById(sessionId: Long): SessionRecord? {
        return sessionRepository.getSessionById(sessionId)
    }

    suspend fun updateNotes(sessionId: Long, notes: String) {
        sessionRepository.updateSessionNotes(sessionId, notes)
    }

    suspend fun deleteSession(sessionId: Long) {
        sessionRepository.deleteSession(sessionId)
    }
}
