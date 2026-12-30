package com.example.ran_training.domain.model

/**
 * Completed or stopped RAN/RAS/Stroop training session record persisted for analytics and export.
 */
data class SessionRecord(
    val id: Long = 0L,
    val profileId: Long,
    val timestampEpochMs: Long,
    val category: StimulusCategory,
    val trainingMode: TrainingMode,
    val language: StimulusLanguage,
    val rows: Int,
    val columns: Int,
    val totalItems: Int,
    val completedItems: Int,
    val durationMs: Long,
    val errorCount: Int,
    val selfCorrectionCount: Int = 0,
    val itemsPerSecond: Double,
    val avgTimePerItemMs: Double,
    val accuracyPercent: Double,
    val matrixSeed: Long,
    val timerMode: TimerMode = TimerMode.STOPWATCH,
    val stroopInstruction: StroopInstruction? = null,
    val notes: String = "",
    val audioFilePath: String? = null
)
