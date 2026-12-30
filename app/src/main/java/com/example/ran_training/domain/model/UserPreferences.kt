package com.example.ran_training.domain.model

/**
 * Application-wide user preferences persisted via Jetpack DataStore Preferences.
 */
data class UserPreferences(
    val activeProfileId: Long = 1L,
    val language: StimulusLanguage = StimulusLanguage.EN,
    val colorPalette: ColorPaletteType = ColorPaletteType.STANDARD,
    val defaultCategory: StimulusCategory = StimulusCategory.LETTERS,
    val defaultTrainingMode: TrainingMode = TrainingMode.STANDARD_RAN,
    val defaultRows: Int = 5,
    val defaultColumns: Int = 10,
    val defaultStimulusSetSize: Int = 5,
    val defaultTimerMode: TimerMode = TimerMode.STOPWATCH,
    val defaultCountdownSec: Int = 60,
    val defaultStroopInstruction: StroopInstruction = StroopInstruction.NAME_INK_COLOR,
    val avoidVerticalAdjacency: Boolean = false,
    val showTimerDuringSession: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val soundCuesEnabled: Boolean = false,
    val keepScreenOn: Boolean = true,
    val fontScaleFactor: Float = 1.0f,
    val darkThemeOverride: Boolean? = null,
    val highContrastUi: Boolean = false,
    val onboardingCompleted: Boolean = false
)
