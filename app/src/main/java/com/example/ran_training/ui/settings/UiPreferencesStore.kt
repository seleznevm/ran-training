package com.example.ran_training.ui.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ObjectIconPack {
    TWEMOJI,
    OPENMOJI,
    SYSTEM_EMOJI
}

/**
 * Presentation-layer UI preferences complementing domain [com.example.ran_training.domain.model.UserPreferences].
 */
data class UiPreferences(
    val keepTestSurfaceLight: Boolean = true,
    val practiceRowEnabled: Boolean = false,
    val rowHighlightEnabled: Boolean = false,
    val pacerEnabled: Boolean = false,
    val pacerItemsPerSec: Float = 1.5f,
    val audioRecordingEnabled: Boolean = false,
    val gamificationEnabled: Boolean = true,
    val dailyGoalSessions: Int = 3,
    val increasedLineSpacing: Boolean = false,
    val specialistModeEnabled: Boolean = false,
    val objectIconPack: ObjectIconPack = ObjectIconPack.TWEMOJI,
    val countdownBeforeStartEnabled: Boolean = true,
    val voiceAutoStartStopEnabled: Boolean = false,
    val speechRecognitionEnabled: Boolean = false,
    val adaptivePacerEnabled: Boolean = false
) {
    val useOpenMojiIcons: Boolean get() = objectIconPack != ObjectIconPack.SYSTEM_EMOJI
}

class UiPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<UiPreferences> = _state.asStateFlow()

    fun update(transform: (UiPreferences) -> UiPreferences) {
        _state.update { current ->
            val updated = transform(current)
            persist(updated)
            updated
        }
    }

    private fun load(): UiPreferences = UiPreferences(
        keepTestSurfaceLight = prefs.getBoolean(KEY_KEEP_TEST_LIGHT, true),
        practiceRowEnabled = prefs.getBoolean(KEY_PRACTICE_ROW, false),
        rowHighlightEnabled = prefs.getBoolean(KEY_ROW_HIGHLIGHT, false),
        pacerEnabled = prefs.getBoolean(KEY_PACER_ENABLED, false),
        pacerItemsPerSec = prefs.getFloat(KEY_PACER_SPEED, 1.5f).coerceIn(0.5f, 4.0f),
        audioRecordingEnabled = prefs.getBoolean(KEY_AUDIO_RECORDING, false),
        gamificationEnabled = prefs.getBoolean(KEY_GAMIFICATION, true),
        dailyGoalSessions = prefs.getInt(KEY_DAILY_GOAL, 3).coerceIn(1, 10),
        increasedLineSpacing = prefs.getBoolean(KEY_INCREASED_LINE_SPACING, false),
        specialistModeEnabled = prefs.getBoolean(KEY_SPECIALIST_MODE, false),
        objectIconPack = runCatching {
            ObjectIconPack.valueOf(
                prefs.getString(KEY_OBJECT_ICON_PACK, ObjectIconPack.TWEMOJI.name)
                    ?: ObjectIconPack.TWEMOJI.name
            )
        }.getOrDefault(ObjectIconPack.TWEMOJI),
        countdownBeforeStartEnabled = prefs.getBoolean(KEY_COUNTDOWN_BEFORE_START, true),
        voiceAutoStartStopEnabled = prefs.getBoolean(KEY_VOICE_VAD, false),
        speechRecognitionEnabled = prefs.getBoolean(KEY_SPEECH_ASR, false),
        adaptivePacerEnabled = prefs.getBoolean(KEY_ADAPTIVE_PACER, false)
    )

    private fun persist(value: UiPreferences) {
        prefs.edit()
            .putBoolean(KEY_KEEP_TEST_LIGHT, value.keepTestSurfaceLight)
            .putBoolean(KEY_PRACTICE_ROW, value.practiceRowEnabled)
            .putBoolean(KEY_ROW_HIGHLIGHT, value.rowHighlightEnabled)
            .putBoolean(KEY_PACER_ENABLED, value.pacerEnabled)
            .putFloat(KEY_PACER_SPEED, value.pacerItemsPerSec)
            .putBoolean(KEY_AUDIO_RECORDING, value.audioRecordingEnabled)
            .putBoolean(KEY_GAMIFICATION, value.gamificationEnabled)
            .putInt(KEY_DAILY_GOAL, value.dailyGoalSessions)
            .putBoolean(KEY_INCREASED_LINE_SPACING, value.increasedLineSpacing)
            .putBoolean(KEY_SPECIALIST_MODE, value.specialistModeEnabled)
            .putString(KEY_OBJECT_ICON_PACK, value.objectIconPack.name)
            .putBoolean(KEY_COUNTDOWN_BEFORE_START, value.countdownBeforeStartEnabled)
            .putBoolean(KEY_VOICE_VAD, value.voiceAutoStartStopEnabled)
            .putBoolean(KEY_SPEECH_ASR, value.speechRecognitionEnabled)
            .putBoolean(KEY_ADAPTIVE_PACER, value.adaptivePacerEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "ran_trainer_ui_prefs"
        private const val KEY_KEEP_TEST_LIGHT = "keep_test_light"
        private const val KEY_PRACTICE_ROW = "practice_row"
        private const val KEY_ROW_HIGHLIGHT = "row_highlight"
        private const val KEY_PACER_ENABLED = "pacer_enabled"
        private const val KEY_PACER_SPEED = "pacer_speed"
        private const val KEY_AUDIO_RECORDING = "audio_recording"
        private const val KEY_GAMIFICATION = "gamification"
        private const val KEY_DAILY_GOAL = "daily_goal"
        private const val KEY_INCREASED_LINE_SPACING = "increased_line_spacing"
        private const val KEY_SPECIALIST_MODE = "specialist_mode"
        private const val KEY_OBJECT_ICON_PACK = "object_icon_pack"
        private const val KEY_COUNTDOWN_BEFORE_START = "countdown_before_start"
        private const val KEY_VOICE_VAD = "voice_vad"
        private const val KEY_SPEECH_ASR = "speech_asr"
        private const val KEY_ADAPTIVE_PACER = "adaptive_pacer"
    }
}
