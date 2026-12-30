package com.example.ran_training.domain.model

/**
 * Sealed hierarchy representing any single item displayed inside a RAN/RAS/Stroop cell.
 */
sealed interface StimulusItem {
    val id: String

    /**
     * Unique token used by the matrix generator to enforce no-adjacent-repeat constraints.
     */
    val equalityKey: String
        get() = id

    fun accessibilityLabel(language: StimulusLanguage): String

    data class Letter(
        override val id: String,
        val symbol: String
    ) : StimulusItem {
        override fun accessibilityLabel(language: StimulusLanguage): String = symbol
    }

    data class Digit(
        override val id: String,
        val symbol: String
    ) : StimulusItem {
        override fun accessibilityLabel(language: StimulusLanguage): String = symbol
    }

    data class ColorPatch(
        override val id: String,
        val color: StimulusColor
    ) : StimulusItem {
        override fun accessibilityLabel(language: StimulusLanguage): String =
            color.localizedName(language)
    }

    data class ObjectIcon(
        override val id: String,
        val stimulusObject: StimulusObject
    ) : StimulusItem {
        override fun accessibilityLabel(language: StimulusLanguage): String =
            stimulusObject.localizedLabel(language)
    }

    data class StroopWord(
        override val id: String,
        val wordText: String,
        val inkColor: StimulusColor,
        val wordColorId: String
    ) : StimulusItem {
        val isCongruent: Boolean
            get() = wordColorId == inkColor.id

        override fun accessibilityLabel(language: StimulusLanguage): String =
            "$wordText (${inkColor.localizedName(language)})"
    }
}
