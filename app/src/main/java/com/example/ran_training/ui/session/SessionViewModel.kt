package com.example.ran_training.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ran_training.data.audio.SpeechRecognitionHelper
import com.example.ran_training.data.audio.VoiceActivityDetector
import com.example.ran_training.domain.analytics.AdaptivePacerCalculator
import com.example.ran_training.domain.analytics.SpeechErrorEvaluator
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.repository.AudioRecorder
import com.example.ran_training.domain.repository.PreferencesRepository
import com.example.ran_training.domain.repository.SessionRepository
import com.example.ran_training.domain.repository.StimulusPresetRepository
import com.example.ran_training.domain.timer.SessionTimer
import com.example.ran_training.domain.timer.TimerStatus
import com.example.ran_training.domain.usecase.GenerateMatrixUseCase
import com.example.ran_training.domain.usecase.SaveSessionUseCase
import com.example.ran_training.ui.navigation.SessionLaunchCoordinator
import com.example.ran_training.ui.navigation.SessionLaunchRequest
import com.example.ran_training.ui.settings.SessionDetailStore
import com.example.ran_training.ui.settings.UiPreferencesStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class SessionViewModel(
    private val generateMatrixUseCase: GenerateMatrixUseCase,
    private val saveSessionUseCase: SaveSessionUseCase,
    private val sessionRepository: SessionRepository,
    private val preferencesRepository: PreferencesRepository,
    private val presetRepository: StimulusPresetRepository,
    private val sessionTimer: SessionTimer,
    private val audioRecorder: AudioRecorder,
    private val uiPreferencesStore: UiPreferencesStore,
    private val launchCoordinator: SessionLaunchCoordinator,
    private val sessionDetailStore: SessionDetailStore? = null,
    private val adaptivePacerCalculator: AdaptivePacerCalculator? = null,
    private val voiceActivityDetector: VoiceActivityDetector? = null,
    private val speechRecognitionHelper: SpeechRecognitionHelper? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SessionUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var timerLoopJob: Job? = null
    private var pacerJob: Job? = null
    private var countdownJob: Job? = null
    private var launchRequest: SessionLaunchRequest = launchCoordinator.getRequest()
    private var activeProfileId: Long = 1L
    private var audioPermissionGranted: Boolean = false
    private val speechErrorEvaluator = SpeechErrorEvaluator()
    private var manualErrorButtonCount: Int = 0
    private var manualErrorCells: Set<Int> = emptySet()
    private var asrDetectedErrorCells: Set<Int> = emptySet()

    init {
        initializeSession()
    }

    private fun initializeSession() {
        viewModelScope.launch {
            launchRequest = launchCoordinator.getRequest()
            val prefs = preferencesRepository.getPreferences()
            val uiPrefs = uiPreferencesStore.state.value
            activeProfileId = prefs.activeProfileId

            val config = launchRequest.config
            val mainMatrix = generateMatrixUseCase(config, launchRequest.explicitPool)
            val practiceMatrix = if (launchRequest.practiceRowEnabled) {
                val practiceConfig = config.copy(
                    rows = 1,
                    columns = config.columns.coerceAtMost(8),
                    seed = null
                )
                generateMatrixUseCase(practiceConfig, launchRequest.explicitPool)
            } else {
                null
            }

            val mainInkColors = buildColoredOverlayMap(mainMatrix, launchRequest.coloredOverlayEnabled)
            val practiceInkColors = practiceMatrix?.let {
                buildColoredOverlayMap(it, launchRequest.coloredOverlayEnabled)
            }.orEmpty()

            val personalBest = sessionRepository.getPersonalBest(
                profileId = activeProfileId,
                category = config.category,
                trainingMode = config.trainingMode,
                totalItems = config.totalItems
            )

            sessionTimer.configure(
                mode = config.timerMode,
                countdownDurationMs = config.countdownDurationSec * 1000L
            )

            _uiState.value = SessionUiState(
                config = config,
                matrix = mainMatrix,
                practiceMatrix = practiceMatrix,
                cellInkColors = mainInkColors,
                practiceCellInkColors = practiceInkColors,
                phase = if (launchRequest.practiceRowEnabled) SessionPhase.PRACTICE else SessionPhase.READY,
                timerSnapshot = sessionTimer.snapshot(),
                rowHighlightEnabled = launchRequest.rowHighlightEnabled,
                highlightedRow = 0,
                pacerEnabled = launchRequest.pacerEnabled,
                pacerItemsPerSec = launchRequest.pacerItemsPerSec,
                pacerCellIndex = null,
                hideTimer = launchRequest.hideTimer,
                audioRecordingEnabled = launchRequest.audioRecordingEnabled,
                gamificationEnabled = uiPrefs.gamificationEnabled,
                personalBestDurationMs = personalBest?.durationMs,
                keepTestSurfaceLight = uiPrefs.keepTestSurfaceLight,
                keepScreenOn = prefs.keepScreenOn,
                hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
                increasedLineSpacing = uiPrefs.increasedLineSpacing,
                specialistModeEnabled = uiPrefs.specialistModeEnabled,
                objectIconPack = uiPrefs.objectIconPack,
                countdownBeforeStartEnabled = uiPrefs.countdownBeforeStartEnabled,
                countdownRemaining = null,
                voiceAutoStartStopEnabled = uiPrefs.voiceAutoStartStopEnabled,
                speechRecognitionEnabled = uiPrefs.speechRecognitionEnabled,
                adaptivePacerEnabled = uiPrefs.adaptivePacerEnabled,
                language = config.language
            )

            observeAudioHelpers()
        }
    }

    private fun observeAudioHelpers() {
        voiceActivityDetector?.let { vad ->
            viewModelScope.launch {
                vad.rmsLevel.collect { level ->
                    _uiState.update { it.copy(voiceRmsLevel = level) }
                }
            }
        }
        speechRecognitionHelper?.let { asr ->
            viewModelScope.launch {
                asr.lastRecognizedText.collect { text ->
                    if (text.isNotBlank()) {
                        _uiState.update { it.copy(lastRecognizedSpeech = text) }
                    }
                }
            }
            viewModelScope.launch {
                asr.fullTranscriptCandidates.collect { candidates ->
                    if (candidates.isNotEmpty() && _uiState.value.phase == SessionPhase.RUNNING) {
                        applySpeechEvaluation(candidates)
                    }
                }
            }
        }
    }

    private fun applySpeechEvaluation(
        candidates: List<String>,
        allowAutoFinish: Boolean = true
    ) {
        val state = _uiState.value
        val matrix = state.matrix ?: return
        val eval = speechErrorEvaluator.evaluateBestHypothesis(
            matrix = matrix,
            hypotheses = candidates,
            language = state.language,
            cellInkColors = state.cellInkColors
        )
        asrDetectedErrorCells = eval.mismatchedCellIndices
        val combinedCells = manualErrorCells + asrDetectedErrorCells
        val totalErrors = manualErrorButtonCount + combinedCells.size
        _uiState.update {
            it.copy(
                matchedCellIndices = eval.matchedCellIndices - combinedCells,
                errorCellIndices = combinedCells,
                errorCount = totalErrors
            )
        }
        if (allowAutoFinish && eval.reachedEndOfMatrix && _uiState.value.phase == SessionPhase.RUNNING) {
            onFinishSession()
        }
    }

    fun startVoiceAutoMonitoringIfEnabled(hasAudioPermission: Boolean) {
        audioPermissionGranted = hasAudioPermission
        val state = _uiState.value
        if (!state.voiceAutoStartStopEnabled || !hasAudioPermission || state.isVoiceListening) return
        val vad = voiceActivityDetector ?: return
        val started = vad.startMonitoring(
            scope = viewModelScope,
            onSpeechStarted = {
                viewModelScope.launch {
                    val cur = _uiState.value
                    if (cur.phase == SessionPhase.READY || cur.phase == SessionPhase.PRACTICE) {
                        startTimedTest(recordAudio = false)
                    }
                }
            },
            onTrailingSilenceAfterSpeech = {
                viewModelScope.launch {
                    if (_uiState.value.phase == SessionPhase.RUNNING) {
                        onFinishSession()
                    }
                }
            }
        )
        if (started) {
            _uiState.update { it.copy(isVoiceListening = true) }
        }
    }

    fun onStartTestRequested(hasAudioPermission: Boolean) {
        audioPermissionGranted = hasAudioPermission
        val state = _uiState.value
        if (state.countdownRemaining != null) return
        val needsMic = state.audioRecordingEnabled || state.speechRecognitionEnabled || state.voiceAutoStartStopEnabled
        if (needsMic && !hasAudioPermission) {
            viewModelScope.launch {
                _effects.send(SessionUiEffect.RequestAudioPermission)
            }
            return
        }
        beginStartSequence(recordAudio = state.audioRecordingEnabled && hasAudioPermission)
    }

    fun onAudioPermissionResult(granted: Boolean) {
        audioPermissionGranted = granted
        beginStartSequence(recordAudio = _uiState.value.audioRecordingEnabled && granted)
    }

    fun onSkipCountdown() {
        val state = _uiState.value
        if (state.countdownRemaining == null) return
        countdownJob?.cancel()
        _uiState.update { it.copy(countdownRemaining = null) }
        startTimedTest(recordAudio = state.audioRecordingEnabled && audioPermissionGranted)
    }

    private fun beginStartSequence(recordAudio: Boolean) {
        val state = _uiState.value
        if (!state.countdownBeforeStartEnabled) {
            startTimedTest(recordAudio = recordAudio)
            return
        }
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (beat in 3 downTo 1) {
                _uiState.update { it.copy(countdownRemaining = beat) }
                delay(650L)
            }
            _uiState.update { it.copy(countdownRemaining = null) }
            startTimedTest(recordAudio = recordAudio)
        }
    }

    private fun startTimedTest(recordAudio: Boolean) {
        val state = _uiState.value
        val config = state.config

        // When Speech Recognition is enabled, SpeechRecognizer requires exclusive mic access on Android 11
        val shouldUseAsr = state.speechRecognitionEnabled && audioPermissionGranted
        var recordingStarted = false
        if (recordAudio && !shouldUseAsr) {
            val fileName = "ran_${activeProfileId}_${System.currentTimeMillis()}.m4a"
            val result = audioRecorder.startRecording(fileName)
            recordingStarted = result.isSuccess
        }

        sessionTimer.start(
            mode = config.timerMode,
            countdownDurationMs = config.countdownDurationSec * 1000L
        )

        _uiState.update {
            it.copy(
                phase = SessionPhase.RUNNING,
                timerSnapshot = sessionTimer.snapshot(),
                highlightedRow = 0,
                pacerCellIndex = if (it.pacerEnabled) 0 else null,
                isRecordingAudio = recordingStarted
            )
        }

        startTimerTicker()
        if (state.pacerEnabled) {
            startPacerLoop()
        }
        if (state.speechRecognitionEnabled && audioPermissionGranted) {
            // Release VAD mic if active so SpeechRecognizer has exclusive mic access
            voiceActivityDetector?.stop()
            _uiState.update { it.copy(isVoiceListening = false) }
            speechRecognitionHelper?.start(state.language)
        }
    }

    fun onPauseResume() {
        val state = _uiState.value
        when (state.phase) {
            SessionPhase.RUNNING -> pauseSession()
            SessionPhase.PAUSED -> resumeSession()
            else -> Unit
        }
    }

    fun onLifecyclePause() {
        if (_uiState.value.phase == SessionPhase.RUNNING) {
            pauseSession()
        }
    }

    private fun pauseSession() {
        sessionTimer.pause()
        timerLoopJob?.cancel()
        pacerJob?.cancel()
        voiceActivityDetector?.stop()
        speechRecognitionHelper?.stop()
        _uiState.update {
            it.copy(
                phase = SessionPhase.PAUSED,
                timerSnapshot = sessionTimer.snapshot()
            )
        }
    }

    private fun resumeSession() {
        sessionTimer.resume()
        _uiState.update {
            it.copy(
                phase = SessionPhase.RUNNING,
                timerSnapshot = sessionTimer.snapshot()
            )
        }
        startTimerTicker()
        if (_uiState.value.pacerEnabled) {
            startPacerLoop()
        }
    }

    fun onRefreshRequested() {
        val state = _uiState.value
        if (state.phase == SessionPhase.RUNNING || state.phase == SessionPhase.PAUSED) {
            _uiState.update { it.copy(showRefreshConfirmDialog = true) }
        } else {
            regenerateMatrix()
        }
    }

    fun onDismissRefreshDialog() {
        _uiState.update { it.copy(showRefreshConfirmDialog = false) }
    }

    fun onConfirmRefresh() {
        _uiState.update { it.copy(showRefreshConfirmDialog = false) }
        regenerateMatrix()
    }

    private fun regenerateMatrix() {
        countdownJob?.cancel()
        timerLoopJob?.cancel()
        pacerJob?.cancel()
        voiceActivityDetector?.stop()
        speechRecognitionHelper?.stop()
        if (audioRecorder.isRecording()) {
            audioRecorder.cancelRecording()
        }
        sessionTimer.reset()

        manualErrorButtonCount = 0
        manualErrorCells = emptySet()
        asrDetectedErrorCells = emptySet()

        viewModelScope.launch {
            val freshConfig = launchRequest.config.copy(seed = null)
            launchRequest = launchRequest.copy(config = freshConfig)
            launchCoordinator.setRequest(launchRequest)

            val newMatrix = generateMatrixUseCase(freshConfig, launchRequest.explicitPool)
            val newInkColors = buildColoredOverlayMap(newMatrix, launchRequest.coloredOverlayEnabled)

            _uiState.update {
                it.copy(
                    config = freshConfig,
                    matrix = newMatrix,
                    cellInkColors = newInkColors,
                    phase = if (launchRequest.practiceRowEnabled) SessionPhase.PRACTICE else SessionPhase.READY,
                    timerSnapshot = sessionTimer.snapshot(),
                    errorCount = 0,
                    selfCorrectionCount = 0,
                    errorCellIndices = emptySet(),
                    matchedCellIndices = emptySet(),
                    highlightedRow = 0,
                    pacerCellIndex = null,
                    isRecordingAudio = false,
                    countdownRemaining = null
                )
            }
        }
    }

    fun onRecordError() {
        manualErrorButtonCount++
        val combinedCells = manualErrorCells + asrDetectedErrorCells
        _uiState.update { it.copy(errorCount = manualErrorButtonCount + combinedCells.size) }
    }

    fun onRecordSelfCorrection() {
        _uiState.update { it.copy(selfCorrectionCount = it.selfCorrectionCount + 1) }
    }

    fun onToggleCellError(cellIndex: Int) {
        if (cellIndex in manualErrorCells || cellIndex in asrDetectedErrorCells) {
            manualErrorCells = manualErrorCells - cellIndex
            asrDetectedErrorCells = asrDetectedErrorCells - cellIndex
        } else {
            manualErrorCells = manualErrorCells + cellIndex
        }
        val combinedCells = manualErrorCells + asrDetectedErrorCells
        _uiState.update {
            it.copy(
                errorCellIndices = combinedCells,
                errorCount = manualErrorButtonCount + combinedCells.size
            )
        }
    }

    fun onNextRow() {
        _uiState.update { current ->
            val maxRow = (current.matrix?.rows ?: 1) - 1
            current.copy(highlightedRow = (current.highlightedRow + 1).coerceAtMost(maxRow))
        }
    }

    fun onPrevRow() {
        _uiState.update { current ->
            current.copy(highlightedRow = (current.highlightedRow - 1).coerceAtLeast(0))
        }
    }

    fun onFinishSession() {
        val finalCandidates = speechRecognitionHelper?.fullTranscriptCandidates?.value.orEmpty()
        if (_uiState.value.speechRecognitionEnabled && finalCandidates.isNotEmpty()) {
            applySpeechEvaluation(finalCandidates, allowAutoFinish = false)
        }
        val state = _uiState.value
        if (state.isSaving || state.matrix == null) return

        timerLoopJob?.cancel()
        pacerJob?.cancel()
        voiceActivityDetector?.stop()
        speechRecognitionHelper?.stop()

        val elapsedMs = if (sessionTimer.currentStatus == TimerStatus.IDLE) {
            1000L
        } else {
            sessionTimer.finish().coerceAtLeast(100L)
        }

        val audioPath = if (audioRecorder.isRecording()) {
            audioRecorder.stopRecording().getOrNull()
        } else {
            null
        }

        _uiState.update {
            it.copy(
                phase = SessionPhase.FINISHED,
                timerSnapshot = sessionTimer.snapshot(),
                isRecordingAudio = false,
                isSaving = true
            )
        }

        viewModelScope.launch {
            val matrix = state.matrix
            val config = state.config
            val record = SessionRecord(
                profileId = activeProfileId,
                timestampEpochMs = System.currentTimeMillis(),
                category = config.category,
                trainingMode = config.trainingMode,
                language = config.language,
                rows = matrix.rows,
                columns = matrix.columns,
                totalItems = matrix.totalItems,
                completedItems = matrix.totalItems,
                durationMs = elapsedMs,
                errorCount = state.errorCount,
                selfCorrectionCount = state.selfCorrectionCount,
                itemsPerSecond = 0.0,
                avgTimePerItemMs = 0.0,
                accuracyPercent = 0.0,
                matrixSeed = matrix.seed,
                timerMode = config.timerMode,
                stroopInstruction = if (config.trainingMode == com.example.ran_training.domain.model.TrainingMode.STROOP ||
                    launchRequest.coloredOverlayEnabled
                ) {
                    config.stroopInstruction
                } else {
                    null
                },
                notes = "",
                audioFilePath = audioPath
            )

            val saved = saveSessionUseCase(record)
            if (state.errorCellIndices.isNotEmpty()) {
                sessionDetailStore?.saveErrorCellIndices(saved.sessionId, state.errorCellIndices)
            }
            if (state.pacerEnabled && state.adaptivePacerEnabled) {
                adaptivePacerCalculator?.calculateNextPace(
                    currentPace = state.pacerItemsPerSec,
                    errorCount = state.errorCount
                )?.let { adapted ->
                    if (adapted.changed) {
                        uiPreferencesStore.update { it.copy(pacerItemsPerSec = adapted.newPace) }
                    }
                }
            }
            // Keep launchRequest seed in sync so Summary's "Repeat Same Matrix" has full config
            launchCoordinator.setRequest(launchRequest.copy(config = config.copy(seed = matrix.seed)))
            _effects.send(SessionUiEffect.NavigateToSummary(saved.sessionId))
        }
    }

    private fun startTimerTicker() {
        timerLoopJob?.cancel()
        timerLoopJob = viewModelScope.launch {
            while (isActive) {
                val snap = sessionTimer.snapshot()
                _uiState.update { it.copy(timerSnapshot = snap) }
                if (snap.status == TimerStatus.FINISHED && snap.mode == TimerMode.COUNTDOWN) {
                    onFinishSession()
                    break
                }
                delay(50L)
            }
        }
    }

    private fun startPacerLoop() {
        pacerJob?.cancel()
        pacerJob = viewModelScope.launch {
            val total = _uiState.value.matrix?.totalItems ?: return@launch
            val intervalMs = (1000f / _uiState.value.pacerItemsPerSec.coerceIn(0.5f, 4.0f)).toLong()
            while (isActive && _uiState.value.phase == SessionPhase.RUNNING) {
                delay(intervalMs)
                _uiState.update { current ->
                    val nextIdx = ((current.pacerCellIndex ?: -1) + 1)
                    if (nextIdx >= total) {
                        current.copy(pacerCellIndex = total - 1)
                    } else {
                        current.copy(pacerCellIndex = nextIdx)
                    }
                }
            }
        }
    }

    private fun buildColoredOverlayMap(
        matrix: RanMatrix,
        enabled: Boolean
    ): Map<Int, Long> {
        if (!enabled) return emptyMap()
        val palette = presetRepository.getStroopColors(matrix.config.colorPalette, 5)
        if (palette.isEmpty()) return emptyMap()
        val random = Random(matrix.seed xor 0x5A5A5A5AL)
        val result = mutableMapOf<Int, Long>()
        var prevColorHex: Long? = null
        for (cell in matrix.cells) {
            val candidates = palette.filter { it.argbHex != prevColorHex }.ifEmpty { palette }
            val chosen = candidates[random.nextInt(candidates.size)]
            result[cell.index] = chosen.argbHex
            prevColorHex = chosen.argbHex
        }
        return result
    }

    override fun onCleared() {
        countdownJob?.cancel()
        timerLoopJob?.cancel()
        pacerJob?.cancel()
        voiceActivityDetector?.stop()
        speechRecognitionHelper?.stop()
        audioRecorder.release()
        super.onCleared()
    }
}
