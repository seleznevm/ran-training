package com.example.ran_training.domain.model

/**
 * User-defined custom stimulus set persisted in Room (e.g., custom letters, syllables, or words).
 */
data class CustomStimulusSet(
    val id: Long = 0L,
    val profileId: Long? = null,
    val name: String,
    val category: StimulusCategory,
    val language: StimulusLanguage,
    val items: List<String>,
    val createdAtEpochMs: Long
)
