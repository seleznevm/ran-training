package com.example.ran_training.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.ranTrainerPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ran_trainer_prefs"
)

object PreferencesKeys {
    val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
    val LANGUAGE = stringPreferencesKey("language")
    val COLOR_PALETTE = stringPreferencesKey("color_palette")
    val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
    val DEFAULT_TRAINING_MODE = stringPreferencesKey("default_training_mode")
    val DEFAULT_ROWS = intPreferencesKey("default_rows")
    val DEFAULT_COLUMNS = intPreferencesKey("default_columns")
    val DEFAULT_STIMULUS_SET_SIZE = intPreferencesKey("default_stimulus_set_size")
    val DEFAULT_TIMER_MODE = stringPreferencesKey("default_timer_mode")
    val DEFAULT_COUNTDOWN_SEC = intPreferencesKey("default_countdown_sec")
    val DEFAULT_STROOP_INSTRUCTION = stringPreferencesKey("default_stroop_instruction")
    val AVOID_VERTICAL_ADJACENCY = booleanPreferencesKey("avoid_vertical_adjacency")
    val SHOW_TIMER_DURING_SESSION = booleanPreferencesKey("show_timer_during_session")
    val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
    val SOUND_CUES_ENABLED = booleanPreferencesKey("sound_cues_enabled")
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val FONT_SCALE_FACTOR = floatPreferencesKey("font_scale_factor")
    val DARK_THEME_OVERRIDE = stringPreferencesKey("dark_theme_override")
    val HIGH_CONTRAST_UI = booleanPreferencesKey("high_contrast_ui")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
}

class PreferencesDataStore(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.ranTrainerPreferencesDataStore)

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map(::mapPreferences)

    suspend fun getPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        dataStore.edit { prefs ->
            val current = mapPreferences(prefs)
            val updated = transform(current)
            writePreferences(prefs, updated)
        }
    }

    suspend fun setActiveProfileId(profileId: Long) {
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.ACTIVE_PROFILE_ID] = profileId
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.ONBOARDING_COMPLETED] = completed
        }
    }

    private fun mapPreferences(prefs: Preferences): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            activeProfileId = prefs[PreferencesKeys.ACTIVE_PROFILE_ID] ?: defaults.activeProfileId,
            language = prefs[PreferencesKeys.LANGUAGE]
                ?.let { runCatching { StimulusLanguage.valueOf(it) }.getOrNull() }
                ?: defaults.language,
            colorPalette = prefs[PreferencesKeys.COLOR_PALETTE]
                ?.let { runCatching { ColorPaletteType.valueOf(it) }.getOrNull() }
                ?: defaults.colorPalette,
            defaultCategory = prefs[PreferencesKeys.DEFAULT_CATEGORY]
                ?.let { runCatching { StimulusCategory.valueOf(it) }.getOrNull() }
                ?: defaults.defaultCategory,
            defaultTrainingMode = prefs[PreferencesKeys.DEFAULT_TRAINING_MODE]
                ?.let { runCatching { TrainingMode.valueOf(it) }.getOrNull() }
                ?: defaults.defaultTrainingMode,
            defaultRows = prefs[PreferencesKeys.DEFAULT_ROWS] ?: defaults.defaultRows,
            defaultColumns = prefs[PreferencesKeys.DEFAULT_COLUMNS] ?: defaults.defaultColumns,
            defaultStimulusSetSize = prefs[PreferencesKeys.DEFAULT_STIMULUS_SET_SIZE]
                ?: defaults.defaultStimulusSetSize,
            defaultTimerMode = prefs[PreferencesKeys.DEFAULT_TIMER_MODE]
                ?.let { runCatching { TimerMode.valueOf(it) }.getOrNull() }
                ?: defaults.defaultTimerMode,
            defaultCountdownSec = prefs[PreferencesKeys.DEFAULT_COUNTDOWN_SEC]
                ?: defaults.defaultCountdownSec,
            defaultStroopInstruction = prefs[PreferencesKeys.DEFAULT_STROOP_INSTRUCTION]
                ?.let { runCatching { StroopInstruction.valueOf(it) }.getOrNull() }
                ?: defaults.defaultStroopInstruction,
            avoidVerticalAdjacency = prefs[PreferencesKeys.AVOID_VERTICAL_ADJACENCY]
                ?: defaults.avoidVerticalAdjacency,
            showTimerDuringSession = prefs[PreferencesKeys.SHOW_TIMER_DURING_SESSION]
                ?: defaults.showTimerDuringSession,
            hapticFeedbackEnabled = prefs[PreferencesKeys.HAPTIC_FEEDBACK_ENABLED]
                ?: defaults.hapticFeedbackEnabled,
            soundCuesEnabled = prefs[PreferencesKeys.SOUND_CUES_ENABLED]
                ?: defaults.soundCuesEnabled,
            keepScreenOn = prefs[PreferencesKeys.KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            fontScaleFactor = prefs[PreferencesKeys.FONT_SCALE_FACTOR] ?: defaults.fontScaleFactor,
            darkThemeOverride = when (prefs[PreferencesKeys.DARK_THEME_OVERRIDE]) {
                DARK_THEME_DARK -> true
                DARK_THEME_LIGHT -> false
                else -> null
            },
            highContrastUi = prefs[PreferencesKeys.HIGH_CONTRAST_UI] ?: defaults.highContrastUi,
            onboardingCompleted = prefs[PreferencesKeys.ONBOARDING_COMPLETED]
                ?: defaults.onboardingCompleted
        )
    }

    private fun writePreferences(prefs: MutablePreferences, value: UserPreferences) {
        prefs[PreferencesKeys.ACTIVE_PROFILE_ID] = value.activeProfileId
        prefs[PreferencesKeys.LANGUAGE] = value.language.name
        prefs[PreferencesKeys.COLOR_PALETTE] = value.colorPalette.name
        prefs[PreferencesKeys.DEFAULT_CATEGORY] = value.defaultCategory.name
        prefs[PreferencesKeys.DEFAULT_TRAINING_MODE] = value.defaultTrainingMode.name
        prefs[PreferencesKeys.DEFAULT_ROWS] = value.defaultRows
        prefs[PreferencesKeys.DEFAULT_COLUMNS] = value.defaultColumns
        prefs[PreferencesKeys.DEFAULT_STIMULUS_SET_SIZE] = value.defaultStimulusSetSize
        prefs[PreferencesKeys.DEFAULT_TIMER_MODE] = value.defaultTimerMode.name
        prefs[PreferencesKeys.DEFAULT_COUNTDOWN_SEC] = value.defaultCountdownSec
        prefs[PreferencesKeys.DEFAULT_STROOP_INSTRUCTION] = value.defaultStroopInstruction.name
        prefs[PreferencesKeys.AVOID_VERTICAL_ADJACENCY] = value.avoidVerticalAdjacency
        prefs[PreferencesKeys.SHOW_TIMER_DURING_SESSION] = value.showTimerDuringSession
        prefs[PreferencesKeys.HAPTIC_FEEDBACK_ENABLED] = value.hapticFeedbackEnabled
        prefs[PreferencesKeys.SOUND_CUES_ENABLED] = value.soundCuesEnabled
        prefs[PreferencesKeys.KEEP_SCREEN_ON] = value.keepScreenOn
        prefs[PreferencesKeys.FONT_SCALE_FACTOR] = value.fontScaleFactor
        prefs[PreferencesKeys.DARK_THEME_OVERRIDE] = when (value.darkThemeOverride) {
            true -> DARK_THEME_DARK
            false -> DARK_THEME_LIGHT
            null -> DARK_THEME_SYSTEM
        }
        prefs[PreferencesKeys.HIGH_CONTRAST_UI] = value.highContrastUi
        prefs[PreferencesKeys.ONBOARDING_COMPLETED] = value.onboardingCompleted
    }

    private companion object {
        const val DARK_THEME_SYSTEM = "SYSTEM"
        const val DARK_THEME_DARK = "DARK"
        const val DARK_THEME_LIGHT = "LIGHT"
    }
}
