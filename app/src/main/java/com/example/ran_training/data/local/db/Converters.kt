package com.example.ran_training.data.local.db

import androidx.room.TypeConverter
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode

/**
 * Room TypeConverters for domain enums stored as TEXT columns.
 */
class Converters {

    @TypeConverter
    fun fromStimulusCategory(value: StimulusCategory): String = value.name

    @TypeConverter
    fun toStimulusCategory(value: String): StimulusCategory =
        runCatching { StimulusCategory.valueOf(value) }.getOrDefault(StimulusCategory.LETTERS)

    @TypeConverter
    fun fromTrainingMode(value: TrainingMode): String = value.name

    @TypeConverter
    fun toTrainingMode(value: String): TrainingMode =
        runCatching { TrainingMode.valueOf(value) }.getOrDefault(TrainingMode.STANDARD_RAN)

    @TypeConverter
    fun fromStimulusLanguage(value: StimulusLanguage): String = value.name

    @TypeConverter
    fun toStimulusLanguage(value: String): StimulusLanguage =
        runCatching { StimulusLanguage.valueOf(value) }.getOrDefault(StimulusLanguage.EN)

    @TypeConverter
    fun fromTimerMode(value: TimerMode): String = value.name

    @TypeConverter
    fun toTimerMode(value: String): TimerMode =
        runCatching { TimerMode.valueOf(value) }.getOrDefault(TimerMode.STOPWATCH)

    @TypeConverter
    fun fromStroopInstruction(value: StroopInstruction?): String? = value?.name

    @TypeConverter
    fun toStroopInstruction(value: String?): StroopInstruction? =
        value?.let { runCatching { StroopInstruction.valueOf(it) }.getOrNull() }
}
