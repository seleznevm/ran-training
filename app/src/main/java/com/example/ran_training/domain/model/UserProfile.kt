package com.example.ran_training.domain.model

/**
 * Learner profile allowing parents, therapists, or clinicians to track multiple learners.
 */
data class UserProfile(
    val id: Long = 0L,
    val name: String,
    val avatarColorHex: Long = 0xFF2563EB,
    val ageGroup: String? = null,
    val notes: String = "",
    val createdAtEpochMs: Long,
    val isDefault: Boolean = false
)
