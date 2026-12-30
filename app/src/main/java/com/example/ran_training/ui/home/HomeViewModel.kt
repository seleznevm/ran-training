package com.example.ran_training.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.ObjectCategoryGroup
import com.example.ran_training.domain.model.ProgramExercise
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.repository.PreferencesRepository
import com.example.ran_training.domain.repository.StimulusPresetRepository
import com.example.ran_training.domain.usecase.GetDashboardSummaryUseCase
import com.example.ran_training.domain.usecase.ManageProfilesUseCase
import com.example.ran_training.ui.navigation.SessionLaunchCoordinator
import com.example.ran_training.ui.navigation.SessionLaunchRequest
import com.example.ran_training.ui.settings.UiPreferencesStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val manageProfilesUseCase: ManageProfilesUseCase,
    private val getDashboardSummaryUseCase: GetDashboardSummaryUseCase,
    private val preferencesRepository: PreferencesRepository,
    private val presetRepository: StimulusPresetRepository,
    private val uiPreferencesStore: UiPreferencesStore,
    private val launchCoordinator: SessionLaunchCoordinator,
    private val trainingProgramStore: TrainingProgramStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var initializedFromPrefs = false

    init {
        viewModelScope.launch {
            manageProfilesUseCase.ensureDefaultProfile()
        }

        viewModelScope.launch {
            combine(
                manageProfilesUseCase.observeProfiles(),
                manageProfilesUseCase.observeActiveProfile(),
                preferencesRepository.observePreferences(),
                uiPreferencesStore.state
            ) { profiles, activeProfile, prefs, uiPrefs ->
                Quad(profiles, activeProfile, prefs, uiPrefs)
            }.collect { (profiles, activeProfile, prefs, uiPrefs) ->
                _uiState.update { current ->
                    val mode = if (!initializedFromPrefs) {
                        initializedFromPrefs = true
                        resolveInitialMode(prefs.defaultCategory, prefs.defaultTrainingMode)
                    } else {
                        current.selectedMode
                    }

                    val symbols = loadAvailableSymbols(mode, prefs.language)
                    val filteredCustom = current.customSelectedSymbols.filter { it in symbols }.toSet()

                    current.copy(
                        profiles = profiles,
                        activeProfile = activeProfile ?: profiles.firstOrNull(),
                        showDisclaimerDialog = !prefs.onboardingCompleted,
                        language = prefs.language,
                        colorPalette = prefs.colorPalette,
                        selectedMode = mode,
                        rows = if (current.rows == 5 && current.columns == 10 && !initializedFromPrefs) prefs.defaultRows else current.rows,
                        columns = if (current.rows == 5 && current.columns == 10 && !initializedFromPrefs) prefs.defaultColumns else current.columns,
                        availableSymbols = symbols,
                        customSelectedSymbols = filteredCustom,
                        gamificationEnabled = uiPrefs.gamificationEnabled,
                        dailyGoalSessions = uiPrefs.dailyGoalSessions,
                        practiceRowEnabled = uiPrefs.practiceRowEnabled,
                        rowHighlightEnabled = uiPrefs.rowHighlightEnabled,
                        pacerEnabled = uiPrefs.pacerEnabled,
                        pacerItemsPerSec = uiPrefs.pacerItemsPerSec,
                        hideTimer = !prefs.showTimerDuringSession,
                        audioRecordingEnabled = uiPrefs.audioRecordingEnabled
                    )
                }
            }
        }

        viewModelScope.launch {
            manageProfilesUseCase.observeActiveProfile()
                .map { it?.id }
                .distinctUntilChanged()
                .flatMapLatest { profileId ->
                    if (profileId == null) flowOf(null)
                    else getDashboardSummaryUseCase.observeSummary(profileId)
                }
                .collect { summary ->
                    if (summary != null) {
                        _uiState.update { it.copy(streak = summary.streak) }
                    }
                }
        }

        trainingProgramStore?.let { store ->
            viewModelScope.launch {
                store.state.collect { progress ->
                    _uiState.update { it.copy(programProgress = progress) }
                }
            }
        }
    }

    fun onSelectTrainingProgram(programId: String) {
        trainingProgramStore?.selectProgram(programId)
    }

    fun launchProgramExercise(stepIndex: Int, exercise: ProgramExercise): SessionLaunchRequest {
        trainingProgramStore?.markStepCompleted(stepIndex)
        _uiState.update { current ->
            val symbols = loadAvailableSymbols(exercise.mode, current.language)
            current.copy(
                selectedMode = exercise.mode,
                rows = exercise.rows,
                columns = exercise.cols,
                uniqueCount = 5,
                availableSymbols = symbols,
                customSelectedSymbols = emptySet()
            )
        }
        return prepareAndLaunchSession()
    }

    fun onAcceptDisclaimer() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun onSelectProfile(profileId: Long) {
        viewModelScope.launch {
            manageProfilesUseCase.selectActiveProfile(profileId)
        }
    }

    fun onSelectMode(mode: SetupModeOption) {
        _uiState.update { current ->
            val symbols = loadAvailableSymbols(mode, current.language)
            current.copy(
                selectedMode = mode,
                availableSymbols = symbols,
                customSelectedSymbols = emptySet()
            )
        }
    }

    fun onSelectObjectCategoryGroup(group: ObjectCategoryGroup) {
        _uiState.update { it.copy(objectCategoryGroup = group) }
    }

    fun onToggleCustomizeExpanded() {
        _uiState.update { it.copy(isCustomizeExpanded = !it.isCustomizeExpanded) }
    }

    fun launchQuickPreset(preset: QuickStartPreset): SessionLaunchRequest {
        _uiState.update { current ->
            val symbols = loadAvailableSymbols(preset.mode, current.language)
            current.copy(
                selectedMode = preset.mode,
                rows = preset.rows,
                columns = preset.cols,
                uniqueCount = preset.uniqueCount,
                availableSymbols = symbols,
                customSelectedSymbols = emptySet()
            )
        }
        return prepareAndLaunchSession()
    }

    fun onSelectStroopInstruction(instruction: StroopInstruction) {
        _uiState.update { it.copy(stroopInstruction = instruction) }
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(defaultStroopInstruction = instruction) }
        }
    }

    fun onToggleOkabeIto(enabled: Boolean) {
        val targetPalette = if (enabled) ColorPaletteType.COLORBLIND_SAFE else ColorPaletteType.STANDARD
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(colorPalette = targetPalette) }
        }
    }

    fun onToggleCustomSymbol(symbol: String) {
        _uiState.update { current ->
            val next = if (symbol in current.customSelectedSymbols) {
                current.customSelectedSymbols - symbol
            } else {
                current.customSelectedSymbols + symbol
            }
            current.copy(customSelectedSymbols = next)
        }
    }

    fun onResetCustomSymbols() {
        _uiState.update { it.copy(customSelectedSymbols = emptySet()) }
    }

    fun onSelectGridPreset(preset: GridPreset) {
        _uiState.update { it.copy(rows = preset.rows, columns = preset.cols) }
    }

    fun onUpdateRows(rows: Int) {
        _uiState.update { it.copy(rows = rows.coerceIn(2, 10)) }
    }

    fun onUpdateColumns(cols: Int) {
        _uiState.update { it.copy(columns = cols.coerceIn(3, 12)) }
    }

    fun onUpdateUniqueCount(count: Int) {
        _uiState.update { it.copy(uniqueCount = count.coerceIn(3, 10)) }
    }

    fun onSelectTimerMode(timerMode: TimerMode) {
        _uiState.update { it.copy(timerMode = timerMode) }
    }

    fun onSelectCountdownSec(seconds: Int) {
        _uiState.update { it.copy(countdownSec = seconds.coerceIn(15, 300)) }
    }

    fun onTogglePracticeRow(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(practiceRowEnabled = enabled) }
    }

    fun onToggleRowHighlight(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(rowHighlightEnabled = enabled) }
    }

    fun onTogglePacer(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(pacerEnabled = enabled) }
    }

    fun onToggleHideTimer(hidden: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { it.copy(showTimerDuringSession = !hidden) }
        }
    }

    fun onToggleAudioRecording(enabled: Boolean) {
        uiPreferencesStore.update { it.copy(audioRecordingEnabled = enabled) }
    }

    fun prepareAndLaunchSession(): SessionLaunchRequest {
        val state = _uiState.value
        val mode = state.selectedMode
        val rasCategories = if (mode.isRas3) {
            listOf(StimulusCategory.LETTERS, StimulusCategory.DIGITS, StimulusCategory.COLORS)
        } else {
            listOf(StimulusCategory.LETTERS, StimulusCategory.DIGITS)
        }

        val explicitPool: List<StimulusItem>? =
            if (mode.supportsCustomSymbols && state.customSelectedSymbols.size >= 3) {
                state.customSelectedSymbols.mapIndexed { idx, sym ->
                    if (mode.category == StimulusCategory.DIGITS) {
                        StimulusItem.Digit(id = "custom_d_$idx", symbol = sym)
                    } else {
                        StimulusItem.Letter(id = "custom_l_$idx", symbol = sym)
                    }
                }
            } else {
                null
            }

        val maxUniqueForCategory = when (mode.category) {
            StimulusCategory.COLORS -> if (state.colorPalette == ColorPaletteType.STANDARD) 8 else 7
            StimulusCategory.DIGITS -> 9
            StimulusCategory.OBJECTS -> 10
            StimulusCategory.STROOP -> if (state.colorPalette == ColorPaletteType.STANDARD) 8 else 7
            else -> 10
        }

        val effectiveSetSize = (explicitPool?.size ?: state.uniqueCount).coerceIn(2, maxUniqueForCategory)

        val config = MatrixConfig(
            category = mode.category,
            trainingMode = mode.trainingMode,
            rows = state.rows,
            columns = state.columns,
            stimulusSetSize = effectiveSetSize,
            language = state.language,
            colorPalette = state.colorPalette,
            stroopInstruction = state.stroopInstruction,
            timerMode = state.timerMode,
            countdownDurationSec = state.countdownSec,
            showTimerDuringSession = !state.hideTimer,
            focusHighlightEnabled = state.pacerEnabled,
            rowByRowEnabled = state.rowHighlightEnabled,
            audioRecordingEnabled = state.audioRecordingEnabled,
            rasCategories = rasCategories,
            objectCategoryGroup = state.objectCategoryGroup,
            seed = null
        )

        val request = SessionLaunchRequest(
            config = config,
            explicitPool = explicitPool,
            coloredOverlayEnabled = mode.coloredOverlay,
            practiceRowEnabled = state.practiceRowEnabled,
            rowHighlightEnabled = state.rowHighlightEnabled,
            pacerEnabled = state.pacerEnabled,
            pacerItemsPerSec = state.pacerItemsPerSec,
            hideTimer = state.hideTimer,
            audioRecordingEnabled = state.audioRecordingEnabled
        )

        launchCoordinator.setRequest(request)

        viewModelScope.launch {
            preferencesRepository.updatePreferences {
                it.copy(
                    defaultCategory = mode.category,
                    defaultTrainingMode = mode.trainingMode,
                    defaultRows = state.rows,
                    defaultColumns = state.columns,
                    defaultStimulusSetSize = state.uniqueCount,
                    defaultTimerMode = state.timerMode,
                    defaultCountdownSec = state.countdownSec
                )
            }
        }
        return request
    }

    private fun loadAvailableSymbols(
        mode: SetupModeOption,
        language: StimulusLanguage
    ): List<String> = when (mode) {
        SetupModeOption.CLASSIC_LETTERS, SetupModeOption.COLORED_LETTERS ->
            presetRepository.getLetters(language, 20).map { it.symbol }
        SetupModeOption.CLASSIC_DIGITS, SetupModeOption.COLORED_DIGITS ->
            presetRepository.getDigits(9).map { it.symbol }
        else -> emptyList()
    }

    private fun resolveInitialMode(
        category: StimulusCategory,
        trainingMode: com.example.ran_training.domain.model.TrainingMode
    ): SetupModeOption = when {
        trainingMode == com.example.ran_training.domain.model.TrainingMode.RAS_ALTERNATING -> SetupModeOption.RAS_2
        trainingMode == com.example.ran_training.domain.model.TrainingMode.STROOP ||
            category == StimulusCategory.STROOP -> SetupModeOption.STROOP_WORDS
        category == StimulusCategory.DIGITS -> SetupModeOption.CLASSIC_DIGITS
        category == StimulusCategory.COLORS -> SetupModeOption.CLASSIC_COLORS
        category == StimulusCategory.OBJECTS -> SetupModeOption.CLASSIC_OBJECTS
        category == StimulusCategory.MIX -> SetupModeOption.RANDOM_MIX
        else -> SetupModeOption.CLASSIC_LETTERS
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
