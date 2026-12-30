package com.example.ran_training.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.ran_training.data.local.db.entity.SessionEntity
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.TrainingMode
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Query(
        """
        SELECT * FROM sessions
        WHERE (:profileId IS NULL OR profile_id = :profileId)
          AND (:category IS NULL OR category = :category)
          AND (:trainingMode IS NULL OR training_mode = :trainingMode)
          AND (:rows IS NULL OR rows = :rows)
          AND (:columns IS NULL OR columns = :columns)
          AND (:fromEpochMs IS NULL OR timestamp_epoch_ms >= :fromEpochMs)
          AND (:toEpochMs IS NULL OR timestamp_epoch_ms <= :toEpochMs)
        ORDER BY timestamp_epoch_ms DESC
        """
    )
    fun observeFiltered(
        profileId: Long? = null,
        category: StimulusCategory? = null,
        trainingMode: TrainingMode? = null,
        rows: Int? = null,
        columns: Int? = null,
        fromEpochMs: Long? = null,
        toEpochMs: Long? = null
    ): Flow<List<SessionEntity>>

    @Query(
        """
        SELECT * FROM sessions
        WHERE (:profileId IS NULL OR profile_id = :profileId)
          AND (:category IS NULL OR category = :category)
          AND (:trainingMode IS NULL OR training_mode = :trainingMode)
          AND (:rows IS NULL OR rows = :rows)
          AND (:columns IS NULL OR columns = :columns)
          AND (:fromEpochMs IS NULL OR timestamp_epoch_ms >= :fromEpochMs)
          AND (:toEpochMs IS NULL OR timestamp_epoch_ms <= :toEpochMs)
        ORDER BY timestamp_epoch_ms DESC
        LIMIT :limit
        """
    )
    fun observeFilteredWithLimit(
        profileId: Long? = null,
        category: StimulusCategory? = null,
        trainingMode: TrainingMode? = null,
        rows: Int? = null,
        columns: Int? = null,
        fromEpochMs: Long? = null,
        toEpochMs: Long? = null,
        limit: Int
    ): Flow<List<SessionEntity>>

    @Query(
        """
        SELECT * FROM sessions
        WHERE (:profileId IS NULL OR profile_id = :profileId)
          AND (:category IS NULL OR category = :category)
          AND (:trainingMode IS NULL OR training_mode = :trainingMode)
          AND (:rows IS NULL OR rows = :rows)
          AND (:columns IS NULL OR columns = :columns)
          AND (:fromEpochMs IS NULL OR timestamp_epoch_ms >= :fromEpochMs)
          AND (:toEpochMs IS NULL OR timestamp_epoch_ms <= :toEpochMs)
        ORDER BY timestamp_epoch_ms DESC
        """
    )
    suspend fun getFiltered(
        profileId: Long? = null,
        category: StimulusCategory? = null,
        trainingMode: TrainingMode? = null,
        rows: Int? = null,
        columns: Int? = null,
        fromEpochMs: Long? = null,
        toEpochMs: Long? = null
    ): List<SessionEntity>

    @Query(
        """
        SELECT * FROM sessions
        WHERE (:profileId IS NULL OR profile_id = :profileId)
          AND (:category IS NULL OR category = :category)
          AND (:trainingMode IS NULL OR training_mode = :trainingMode)
          AND (:rows IS NULL OR rows = :rows)
          AND (:columns IS NULL OR columns = :columns)
          AND (:fromEpochMs IS NULL OR timestamp_epoch_ms >= :fromEpochMs)
          AND (:toEpochMs IS NULL OR timestamp_epoch_ms <= :toEpochMs)
        ORDER BY timestamp_epoch_ms DESC
        LIMIT :limit
        """
    )
    suspend fun getFilteredWithLimit(
        profileId: Long? = null,
        category: StimulusCategory? = null,
        trainingMode: TrainingMode? = null,
        rows: Int? = null,
        columns: Int? = null,
        fromEpochMs: Long? = null,
        toEpochMs: Long? = null,
        limit: Int
    ): List<SessionEntity>

    @Query(
        """
        SELECT * FROM sessions
        WHERE profile_id = :profileId
        ORDER BY timestamp_epoch_ms DESC
        LIMIT :limit
        """
    )
    fun observeRecent(profileId: Long, limit: Int): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getById(sessionId: Long): SessionEntity?

    @Query(
        """
        SELECT * FROM sessions
        WHERE profile_id = :profileId
          AND category = :category
          AND training_mode = :trainingMode
          AND total_items = :totalItems
          AND completed_items = total_items
        ORDER BY items_per_second DESC, duration_ms ASC
        LIMIT 1
        """
    )
    suspend fun getPersonalBest(
        profileId: Long,
        category: StimulusCategory,
        trainingMode: TrainingMode,
        totalItems: Int
    ): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SessionEntity): Long

    @Update
    suspend fun update(session: SessionEntity)

    @Query("UPDATE sessions SET notes = :notes WHERE id = :sessionId")
    suspend fun updateNotes(sessionId: Long, notes: String)

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteById(sessionId: Long)

    @Query("DELETE FROM sessions WHERE profile_id = :profileId")
    suspend fun deleteByProfileId(profileId: Long)
}
