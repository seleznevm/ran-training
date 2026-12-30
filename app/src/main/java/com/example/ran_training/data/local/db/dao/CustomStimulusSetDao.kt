package com.example.ran_training.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.ran_training.data.local.db.entity.CustomStimulusSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomStimulusSetDao {

    @Query(
        """
        SELECT * FROM custom_stimulus_sets
        WHERE (:profileId IS NULL OR profile_id IS NULL OR profile_id = :profileId)
        ORDER BY created_at_epoch_ms DESC
        """
    )
    fun observeForProfile(profileId: Long?): Flow<List<CustomStimulusSetEntity>>

    @Query("SELECT * FROM custom_stimulus_sets WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomStimulusSetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomStimulusSetEntity): Long

    @Update
    suspend fun update(entity: CustomStimulusSetEntity)

    @Query("DELETE FROM custom_stimulus_sets WHERE id = :id")
    suspend fun deleteById(id: Long)
}
