package com.example.ran_training.ui.session

import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.timer.TimerSnapshot
import com.example.ran_training.domain.timer.TimerStatus
import com.example.ran_training.ui.settings.ObjectIconPack

enum class SessionPhase {
    PRACTICE,
    READY,
    RUNNING,
    PAUSED,
    FINISHED
}

data class SessionUiState(
    val config: MatrixConfig = MatrixConfig(),
    val matrix: RanMatrix? = null,
    val practiceMatrix: RanMatrix? = null,
    val cellInkColors: Map<Int, Long> = emptyMap(),
    val practiceCellInkColors: Map<Int, Long> = emptyMap(),
    val phase: SessionPhase = SessionPhase.READY,
    val timerSnapshot: TimerSnapshot = TimerSnapshot(),
    val errorCount: Int = 0,
    val selfCorrectionCount: Int = 0,
    val errorCellIndices: Set<Int> = emptySet(),
    val matchedCellIndices: Set<Int> = emptySet(),
    val rowHighlightEnabled: Boolean = false,
    val highlightedRow: Int = 0,
    val pacerEnabled: Boolean = false,
    val pacerItemsPerSec: Float = 1.5f,
    val pacerCellIndex: Int? = null,
    val hideTimer: Boolean = false,
    val audioRecordingEnabled: Boolean = false,
    val isRecordingAudio: Boolean = false,
    val gamificationEnabled: Boolean = true,
    val personalBestDurationMs: Long? = null,
    val keepTestSurfaceLight: Boolean = true,
    val keepScreenOn: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val increasedLineSpacing: Boolean = false,
    val showRefreshConfirmDialog: Boolean = false,
    val isSaving: Boolean = false,
    val specialistModeEnabled: Boolean = false,
    val objectIconPack: ObjectIconPack = ObjectIconPack.TWEMOJI,
    val countdownBeforeStartEnabled: Boolean = true,
    val countdownRemaining: Int? = null,
    val voiceAutoStartStopEnabled: Boolean = false,
    val isVoiceListening: Boolean = false,
    val voiceRmsLevel: Float = 0f,
    val speechRecognitionEnabled: Boolean = false,
    val lastRecognizedSpeech: String = "",
    val adaptivePacerEnabled: Boolean = false,
    val language: StimulusLanguage = StimulusLanguage.EN
) {
    val isTimerActive: Boolean
        get() = timerSnapshot.status == TimerStatus.RUNNING || timerSnapshot.status == TimerStatus.PAUSED

    val ghostPaceProgress: Float?
        get() {
            val pbMs = personalBestDurationMs ?: return null
            if (!gamificationEnabled || pbMs <= 0L || phase == SessionPhase.PRACTICE || phase == SessionPhase.READY) {
                return null
            }
            return (timerSnapshot.elapsedMs.toFloat() / pbMs.toFloat()).coerceIn(0f, 1f)
        }
}

sealed interface SessionUiEffect {
    data class NavigateToSummary(val sessionId: Long) : SessionUiEffect
    data object RequestAudioPermission : SessionUiEffect
    data class ShowMessage(val message: String) : SessionUiEffect
}
