package com.example.ran_training.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.ran_training.data.local.db.dao.CustomStimulusSetDao
import com.example.ran_training.data.local.db.dao.ProfileDao
import com.example.ran_training.data.local.db.dao.SessionDao
import com.example.ran_training.data.local.db.entity.CustomStimulusSetEntity
import com.example.ran_training.data.local.db.entity.ProfileEntity
import com.example.ran_training.data.local.db.entity.SessionEntity

@Database(
    entities = [
        ProfileEntity::class,
        SessionEntity::class,
        CustomStimulusSetEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class RanDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun sessionDao(): SessionDao
    abstract fun customStimulusSetDao(): CustomStimulusSetDao

    companion object {
        const val DATABASE_NAME = "ran_trainer.db"
    }
}
