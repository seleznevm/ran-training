package com.example.ran_training.domain.model

/**
 * Query filter for retrieving and analyzing historical training sessions.
 */
data class SessionFilter(
    val profileId: Long? = null,
    val category: StimulusCategory? = null,
    val trainingMode: TrainingMode? = null,
    val fromEpochMs: Long? = null,
    val toEpochMs: Long? = null,
    val limit: Int? = null
)
