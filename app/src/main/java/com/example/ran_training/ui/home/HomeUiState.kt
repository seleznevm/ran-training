package com.example.ran_training.ui.home

import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.ObjectCategoryGroup
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StreakInfo
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.model.UserProfile

enum class SetupModeOption(
    val category: StimulusCategory,
    val trainingMode: TrainingMode,
    val coloredOverlay: Boolean = false,
    val isRas3: Boolean = false
) {
    CLASSIC_LETTERS(StimulusCategory.LETTERS, TrainingMode.STANDARD_RAN),
    CLASSIC_DIGITS(StimulusCategory.DIGITS, TrainingMode.STANDARD_RAN),
    CLASSIC_COLORS(StimulusCategory.COLORS, TrainingMode.STANDARD_RAN),
    CLASSIC_OBJECTS(StimulusCategory.OBJECTS, TrainingMode.STANDARD_RAN),
    RAS_2(StimulusCategory.LETTERS, TrainingMode.RAS_ALTERNATING, isRas3 = false),
    RAS_3(StimulusCategory.LETTERS, TrainingMode.RAS_ALTERNATING, isRas3 = true),
    STROOP_WORDS(StimulusCategory.STROOP, TrainingMode.STROOP),
    COLORED_DIGITS(StimulusCategory.DIGITS, TrainingMode.STANDARD_RAN, coloredOverlay = true),
    COLORED_LETTERS(StimulusCategory.LETTERS, TrainingMode.STANDARD_RAN, coloredOverlay = true),
    COLORED_OBJECTS(StimulusCategory.OBJECTS, TrainingMode.STANDARD_RAN, coloredOverlay = true),
    RANDOM_MIX(StimulusCategory.MIX, TrainingMode.STANDARD_RAN);

    val supportsStroopInstruction: Boolean
        get() = this == STROOP_WORDS || coloredOverlay

    val supportsCustomSymbols: Boolean
        get() = this == CLASSIC_LETTERS || this == CLASSIC_DIGITS ||
            this == COLORED_LETTERS || this == COLORED_DIGITS

    val usesColors: Boolean
        get() = this == CLASSIC_COLORS || this == RAS_3 || this == STROOP_WORDS ||
            coloredOverlay || this == RANDOM_MIX

    val isObjectMode: Boolean
        get() = this == CLASSIC_OBJECTS || this == COLORED_OBJECTS
}

enum class QuickStartPreset(
    val mode: SetupModeOption,
    val rows: Int,
    val cols: Int,
    val uniqueCount: Int
) {
    CLASSIC_RAN(SetupModeOption.CLASSIC_LETTERS, rows = 5, cols = 10, uniqueCount = 5),
    OBJECTS_1000(SetupModeOption.CLASSIC_OBJECTS, rows = 5, cols = 10, uniqueCount = 5),
    STROOP(SetupModeOption.STROOP_WORDS, rows = 5, cols = 8, uniqueCount = 5),
    RAS_3(SetupModeOption.RAS_3, rows = 5, cols = 10, uniqueCount = 5)
}

data class GridPreset(val rows: Int, val cols: Int) {
    val label: String get() = "${rows}×${cols}"
}

val DefaultGridPresets = listOf(
    GridPreset(3, 5),
    GridPreset(4, 6),
    GridPreset(5, 8),
    GridPreset(5, 10)
)

data class HomeUiState(
    val profiles: List<UserProfile> = emptyList(),
    val activeProfile: UserProfile? = null,
    val streak: StreakInfo = StreakInfo(),
    val gamificationEnabled: Boolean = true,
    val dailyGoalSessions: Int = 3,
    val showDisclaimerDialog: Boolean = false,
    val language: StimulusLanguage = StimulusLanguage.EN,
    val selectedMode: SetupModeOption = SetupModeOption.CLASSIC_LETTERS,
    val objectCategoryGroup: ObjectCategoryGroup = ObjectCategoryGroup.ALL,
    val isCustomizeExpanded: Boolean = false,
    val stroopInstruction: StroopInstruction = StroopInstruction.NAME_INK_COLOR,
    val colorPalette: ColorPaletteType = ColorPaletteType.STANDARD,
    val rows: Int = 5,
    val columns: Int = 10,
    val uniqueCount: Int = 5,
    val timerMode: TimerMode = TimerMode.STOPWATCH,
    val countdownSec: Int = 60,
    val availableSymbols: List<String> = emptyList(),
    val customSelectedSymbols: Set<String> = emptySet(),
    val practiceRowEnabled: Boolean = false,
    val rowHighlightEnabled: Boolean = false,
    val pacerEnabled: Boolean = false,
    val pacerItemsPerSec: Float = 1.5f,
    val hideTimer: Boolean = false,
    val audioRecordingEnabled: Boolean = false,
    val programProgress: ProgramProgressState = ProgramProgressState()
) {
    val totalItems: Int get() = rows * columns
    val isOkabeItoEnabled: Boolean get() = colorPalette == ColorPaletteType.COLORBLIND_SAFE
}
