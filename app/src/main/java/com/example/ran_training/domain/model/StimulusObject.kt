package com.example.ran_training.domain.model

/**
 * Represents a visual object stimulus rendered via a vector icon key.
 */
data class StimulusObject(
    val id: String,
    val labelEn: String,
    val labelRu: String,
    val iconKey: String,
    val tintArgbHex: Long? = null,
    val emoji: String? = null,
    val assetFileName: String? = null,
    val group: String = "objects"
) {
    fun localizedLabel(language: StimulusLanguage): String = when (language) {
        StimulusLanguage.EN -> labelEn
        StimulusLanguage.RU -> labelRu
    }
}
