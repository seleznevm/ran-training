package com.example.ran_training.domain.model

/**
 * Represents a named stimulus color with localized labels and ARGB hex values.
 */
data class StimulusColor(
    val id: String,
    val nameEn: String,
    val nameRu: String,
    val argbHex: Long,
    val textOnColorArgbHex: Long = 0xFFFFFFFF
) {
    fun localizedName(language: StimulusLanguage): String = when (language) {
        StimulusLanguage.EN -> nameEn
        StimulusLanguage.RU -> nameRu
    }
}
