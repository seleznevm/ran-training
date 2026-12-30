package com.example.ran_training.ui.settings

import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.UserProfile

data class SettingsUiState(
    val profiles: List<UserProfile> = emptyList(),
    val activeProfileId: Long = 1L,
    val language: StimulusLanguage = StimulusLanguage.EN,
    val darkMenus: Boolean = false,
    val keepTestSurfaceLight: Boolean = true,
    val increasedLineSpacing: Boolean = false,
    val okabeItoEnabled: Boolean = false,
    val practiceRowEnabled: Boolean = false,
    val hideTimer: Boolean = false,
    val rowHighlightEnabled: Boolean = false,
    val pacerEnabled: Boolean = false,
    val pacerItemsPerSec: Float = 1.5f,
    val hapticFeedbackEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val audioRecordingEnabled: Boolean = false,
    val gamificationEnabled: Boolean = true,
    val dailyGoalSessions: Int = 3,
    val specialistModeEnabled: Boolean = false,
    val objectIconPack: ObjectIconPack = ObjectIconPack.TWEMOJI,
    val countdownBeforeStartEnabled: Boolean = true,
    val voiceAutoStartStopEnabled: Boolean = false,
    val speechRecognitionEnabled: Boolean = false,
    val adaptivePacerEnabled: Boolean = false
)
