package com.example.ran_training.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profile_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["profile_id", "timestamp_epoch_ms"],
            orders = [Index.Order.ASC, Index.Order.DESC],
            name = "idx_sessions_profile_timestamp"
        ),
        Index(
            value = ["profile_id", "category", "training_mode", "total_items"],
            name = "idx_sessions_profile_category_mode"
        )
    ]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "profile_id")
    val profileId: Long,

    @ColumnInfo(name = "timestamp_epoch_ms")
    val timestampEpochMs: Long,

    @ColumnInfo(name = "category")
    val category: StimulusCategory,

    @ColumnInfo(name = "training_mode")
    val trainingMode: TrainingMode,

    @ColumnInfo(name = "language")
    val language: StimulusLanguage,

    @ColumnInfo(name = "rows")
    val rows: Int,

    @ColumnInfo(name = "columns")
    val columns: Int,

    @ColumnInfo(name = "total_items")
    val totalItems: Int,

    @ColumnInfo(name = "completed_items")
    val completedItems: Int,

    @ColumnInfo(name = "duration_ms")
    val durationMs: Long,

    @ColumnInfo(name = "error_count")
    val errorCount: Int,

    @ColumnInfo(name = "self_correction_count", defaultValue = "0")
    val selfCorrectionCount: Int = 0,

    @ColumnInfo(name = "items_per_second")
    val itemsPerSecond: Double,

    @ColumnInfo(name = "avg_time_per_item_ms")
    val avgTimePerItemMs: Double,

    @ColumnInfo(name = "accuracy_percent")
    val accuracyPercent: Double,

    @ColumnInfo(name = "matrix_seed")
    val matrixSeed: Long,

    @ColumnInfo(name = "timer_mode")
    val timerMode: TimerMode,

    @ColumnInfo(name = "stroop_instruction")
    val stroopInstruction: StroopInstruction? = null,

    @ColumnInfo(name = "notes", defaultValue = "")
    val notes: String = "",

    @ColumnInfo(name = "audio_file_path")
    val audioFilePath: String? = null
)
