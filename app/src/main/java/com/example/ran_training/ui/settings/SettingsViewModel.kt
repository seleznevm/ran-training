package com.example.ran_training.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ran_training.data.export.JsonBackupManager
import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.UserProfile
import com.example.ran_training.domain.repository.PreferencesRepository
import com.example.ran_training.domain.usecase.ManageProfilesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

class SettingsViewModel(
    private val manageProfilesUseCase: ManageProfilesUseCase,
    private val preferencesRepository: PreferencesRepository,
    private val uiPreferencesStore: UiPreferencesStore,
    private val jsonBackupManager: JsonBackupManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                manageProfilesUseCase.observeProfiles(),
                preferencesRepository.observePreferences(),
                uiPreferencesStore.state
            ) { profiles, prefs, uiPrefs ->
                SettingsUiState(
                    profiles = profiles,
                    activeProfileId = prefs.activeProfileId,
                    language = prefs.language,
                    darkMenus = prefs.darkThemeOverride == true,
                    keepTestSurfaceLight = uiPrefs.keepTestSurfaceLight,
                    increasedLineSpacing = uiPrefs.increasedLineSpacing,
                    okabeItoEnabled = prefs.colorPalette == ColorPaletteType.COLORBLIND_SAFE,
                    practiceRowEnabled = uiPrefs.practiceRowEnabled,
                    hideTimer = !prefs.showTimerDuringSession,
                    rowHighlightEnabled = uiPrefs.rowHighlightEnabled,
                    pacerEnabled = uiPrefs.pacerEnabled,
                    pacerItemsPerSec = uiPrefs.pacerItemsPerSec,
                    hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
                    keepScreenOn = prefs.keepScreenOn,
                    audioRecordingEnabled = uiPrefs.audioRecordingEnabled,
                    gamificationEnabled = uiPrefs.gamificationEnabled,
                    dailyGoalSessions = uiPrefs.dailyGoalSessions,
                    specialistModeEnabled = uiPrefs.specialistModeEnabled,
                    objectIconPack = uiPrefs.objectIconPack,
                    countdownBeforeStartEnabled = uiPrefs.countdownBeforeStartEnabled,
                    voiceAutoStartStopEnabled = uiPrefs.voiceAutoStartStopEnabled,
                    speechRecognitionEnabled = uiPrefs.speechRecognitionEnabled,
                    adaptivePacerEnabled = uiPrefs.adaptivePacerEnabled
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun onSelectProfile(profileId: Long) {
        viewModelScope.launch {
            manageProfilesUseCase.selectActiveProfile(profileId)
        }
    }

    fun onCreateProfile(name: String, ageGroup: String?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val palette = listOf(0xFF1673B8L, 0xFF1B7A43L, 0xFF7B1FA2L, 0xFFD55E00L, 0xFF0072B2L)
        val colorHex = palette[_uiState.value.profiles.size % palette.size]
        viewModelScope.launch {
            manageProfilesUseCase.createProfile(
                name = trimmed,
                avatarColorHex = colorHex,
                ageGroup = ageGroup,
                setAsActive = true
            )
        }
    }

    fun onRenameProfile(profile: UserProfile, newName: String, newAgeGroup: String?) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            manageProfilesUseCase.updateProfile(
                profile.copy(
                    name = trimmed,
                    ageGroup = newAgeGroup?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun onDeleteProfile(profileId: Long) {
        viewModelScope.launch {
            manageProfilesUseCase.deleteProfile(profileId)
        }
    }

    fun onSelectLanguage(language: StimulusLanguage) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(language = language) }
        }
    }

    fun onToggleDarkMenus(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(darkThemeOverride = enabled) }
        }
    }

    fun onToggleKeepTestSurfaceLight(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(keepTestSurfaceLight = enabled) }
    }

    fun onToggleIncreasedLineSpacing(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(increasedLineSpacing = enabled) }
    }

    fun onToggleOkabeIto(enabled: Boolean) {
        val palette = if (enabled) ColorPaletteType.COLORBLIND_SAFE else ColorPaletteType.STANDARD
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(colorPalette = palette) }
        }
    }

    fun onTogglePracticeRow(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(practiceRowEnabled = enabled) }
    }

    fun onToggleHideTimer(hidden: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(showTimerDuringSession = !hidden) }
        }
    }

    fun onToggleRowHighlight(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(rowHighlightEnabled = enabled) }
    }

    fun onTogglePacer(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(pacerEnabled = enabled) }
    }

    fun onUpdatePacerSpeed(itemsPerSec: Float) {
        uiPreferencesStore.update { it.copy(pacerItemsPerSec = itemsPerSec.coerceIn(0.5f, 4.0f)) }
    }

    fun onToggleHaptic(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(hapticFeedbackEnabled = enabled) }
        }
    }

    fun onToggleKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(keepScreenOn = enabled) }
        }
    }

    fun onToggleAudioRecording(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(audioRecordingEnabled = enabled) }
    }

    fun onToggleGamification(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(gamificationEnabled = enabled) }
    }

    fun onUpdateDailyGoal(goal: Int) {
        uiPreferencesStore.update { it.copy(dailyGoalSessions = goal.coerceIn(1, 10)) }
    }

    fun onToggleSpecialistMode(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(specialistModeEnabled = enabled) }
    }

    fun onSelectObjectIconPack(pack: ObjectIconPack) {
        uiPreferencesStore.update { it.copy(objectIconPack = pack) }
    }

    fun onToggleCountdownBeforeStart(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(countdownBeforeStartEnabled = enabled) }
    }

    fun onToggleVoiceAutoStartStop(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(voiceAutoStartStopEnabled = enabled) }
    }

    fun onToggleSpeechRecognition(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(speechRecognitionEnabled = enabled) }
    }

    fun onToggleAdaptivePacer(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(adaptivePacerEnabled = enabled) }
    }

    fun exportBackupJson(onReady: (File) -> Unit) {
        val manager = jsonBackupManager ?: return
        viewModelScope.launch {
            runCatching { manager.exportToCacheFile() }
                .onSuccess { onReady(it) }
        }
    }

    fun importBackupJson(rawJson: String, onComplete: (Int, Int) -> Unit) {
        val manager = jsonBackupManager ?: return
        viewModelScope.launch {
            runCatching { manager.importFromJson(rawJson) }
                .onSuccess { summary ->
                    onComplete(summary.importedProfiles, summary.importedSessions)
                }
                .onFailure {
                    onComplete(-1, -1)
                }
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(false)
        }
    }

    fun cleanupOldRecordings(context: Context, maxAgeDays: Int = 30): Int {
        val dir = File(context.filesDir, "recordings")
        if (!dir.exists()) return 0
        val cutoffMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(maxAgeDays.toLong())
        var count = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoffMs) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    count++
                }
            }
        }
        return count
    }
}
