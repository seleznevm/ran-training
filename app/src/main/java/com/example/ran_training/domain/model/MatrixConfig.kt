package com.example.ran_training.domain.model

/**
 * Complete configuration for generating and executing a RAN/RAS/Stroop matrix session.
 */
data class MatrixConfig(
    val category: StimulusCategory = StimulusCategory.LETTERS,
    val trainingMode: TrainingMode = TrainingMode.STANDARD_RAN,
    val rows: Int = 5,
    val columns: Int = 10,
    val stimulusSetSize: Int = 5,
    val language: StimulusLanguage = StimulusLanguage.EN,
    val colorPalette: ColorPaletteType = ColorPaletteType.STANDARD,
    val stroopInstruction: StroopInstruction = StroopInstruction.NAME_INK_COLOR,
    val stroopCongruencyRatio: Float = 0.0f,
    val avoidVerticalAdjacency: Boolean = false,
    val timerMode: TimerMode = TimerMode.STOPWATCH,
    val countdownDurationSec: Int = 60,
    val showTimerDuringSession: Boolean = true,
    val focusHighlightEnabled: Boolean = false,
    val rowByRowEnabled: Boolean = false,
    val audioRecordingEnabled: Boolean = false,
    val customStimulusSetId: Long? = null,
    val rasCategories: List<StimulusCategory> = listOf(
        StimulusCategory.LETTERS,
        StimulusCategory.DIGITS
    ),
    val mixCategories: List<StimulusCategory> = listOf(
        StimulusCategory.LETTERS,
        StimulusCategory.DIGITS,
        StimulusCategory.COLORS
    ),
    val objectCategoryGroup: ObjectCategoryGroup = ObjectCategoryGroup.ALL,
    val seed: Long? = null
) {
    val totalItems: Int
        get() = rows * columns

    init {
        require(rows in 1..20) { "rows must be between 1 and 20, got $rows" }
        require(columns in 1..20) { "columns must be between 1 and 20, got $columns" }
        require(stimulusSetSize in 2..20) { "stimulusSetSize must be between 2 and 20, got $stimulusSetSize" }
        require(stroopCongruencyRatio in 0.0f..1.0f) {
            "stroopCongruencyRatio must be in [0, 1], got $stroopCongruencyRatio"
        }
        require(countdownDurationSec > 0) {
            "countdownDurationSec must be positive, got $countdownDurationSec"
        }
    }
}
