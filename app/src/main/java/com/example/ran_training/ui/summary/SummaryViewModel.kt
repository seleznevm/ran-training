package com.example.ran_training.ui.summary

import android.media.MediaPlayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ran_training.domain.analytics.AdaptivePacerCalculator
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.usecase.CalculateSessionAnalyticsUseCase
import com.example.ran_training.domain.usecase.GenerateMatrixUseCase
import com.example.ran_training.domain.usecase.GetHistoryUseCase
import com.example.ran_training.domain.usecase.SaveSessionUseCase
import com.example.ran_training.ui.navigation.SessionLaunchCoordinator
import com.example.ran_training.ui.settings.SessionDetailStore
import com.example.ran_training.ui.settings.UiPreferencesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class SummaryViewModel(
    private val sessionId: Long,
    private val getHistoryUseCase: GetHistoryUseCase,
    private val analyticsUseCase: CalculateSessionAnalyticsUseCase,
    private val launchCoordinator: SessionLaunchCoordinator,
    private val generateMatrixUseCase: GenerateMatrixUseCase? = null,
    private val saveSessionUseCase: SaveSessionUseCase? = null,
    private val sessionDetailStore: SessionDetailStore? = null,
    private val uiPreferencesStore: UiPreferencesStore? = null,
    private val adaptivePacerCalculator: AdaptivePacerCalculator? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null

    init {
        loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            val session = getHistoryUseCase.getById(sessionId)
            if (session == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val comparison = analyticsUseCase.compareWithHistory(session, recentWindow = 5)
            val audioExists = session.audioFilePath?.let { File(it).exists() } == true
            val savedErrorCells = sessionDetailStore?.getErrorCellIndices(session.id).orEmpty()
            val reviewMatrix = generateMatrixUseCase?.let { gen ->
                runCatching {
                    gen(
                        MatrixConfig(
                            category = session.category,
                            trainingMode = session.trainingMode,
                            rows = session.rows,
                            columns = session.columns,
                            language = session.language,
                            seed = session.matrixSeed
                        )
                    )
                }.getOrNull()
            }

            _uiState.value = SummaryUiState(
                isLoading = false,
                session = session,
                comparison = comparison,
                noteText = session.notes,
                hasAudioFile = audioExists,
                reviewMatrix = reviewMatrix,
                reviewErrorIndices = savedErrorCells,
                showMatrixReview = audioExists || savedErrorCells.isNotEmpty(),
                objectIconPack = uiPreferencesStore?.state?.value?.objectIconPack
                    ?: com.example.ran_training.ui.settings.ObjectIconPack.TWEMOJI
            )
        }
    }

    fun onNoteChanged(text: String) {
        _uiState.update { it.copy(noteText = text, noteSaved = false) }
    }

    fun onSaveNote() {
        val session = _uiState.value.session ?: return
        val note = _uiState.value.noteText.trim()
        viewModelScope.launch {
            getHistoryUseCase.updateNotes(session.id, note)
            _uiState.update {
                it.copy(
                    session = session.copy(notes = note),
                    noteSaved = true
                )
            }
        }
    }

    fun onToggleAudioPlayback() {
        val path = _uiState.value.session?.audioFilePath ?: return
        if (_uiState.value.isPlayingAudio) {
            stopAudioPlayback()
            return
        }
        val file = File(path)
        if (!file.exists()) {
            _uiState.update { it.copy(hasAudioFile = false) }
            return
        }
        runCatching {
            stopAudioPlayback()
            val player = MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener {
                    _uiState.update { s -> s.copy(isPlayingAudio = false) }
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _uiState.update { it.copy(isPlayingAudio = true) }
        }
    }

    fun onToggleMatrixReview() {
        _uiState.update { it.copy(showMatrixReview = !it.showMatrixReview) }
    }

    fun onToggleReviewCellError(cellIndex: Int) {
        _uiState.update { current ->
            val updated = if (cellIndex in current.reviewErrorIndices) {
                current.reviewErrorIndices - cellIndex
            } else {
                current.reviewErrorIndices + cellIndex
            }
            current.copy(
                reviewErrorIndices = updated,
                reviewChangesPending = true,
                reviewSaved = false
            )
        }
    }

    fun onAdjustErrorCount(delta: Int) {
        val session = _uiState.value.session ?: return
        val newErrorCount = (session.errorCount + delta).coerceIn(0, session.totalItems)
        if (newErrorCount == session.errorCount) return

        viewModelScope.launch {
            val updatedRecord = session.copy(errorCount = newErrorCount)
            val persisted = saveSessionUseCase?.invoke(updatedRecord)?.savedRecord ?: updatedRecord
            val refreshedComparison = analyticsUseCase.compareWithHistory(persisted, recentWindow = 5)
            _uiState.update {
                it.copy(
                    session = persisted,
                    comparison = refreshedComparison
                )
            }
        }
    }

    fun onSaveReviewErrors() {
        val state = _uiState.value
        val session = state.session ?: return
        val newErrorCount = state.reviewErrorIndices.size
        viewModelScope.launch {
            sessionDetailStore?.saveErrorCellIndices(session.id, state.reviewErrorIndices)
            val updatedRecord = session.copy(errorCount = newErrorCount)
            val persisted = saveSessionUseCase?.invoke(updatedRecord)?.savedRecord ?: updatedRecord
            val refreshedComparison = analyticsUseCase.compareWithHistory(persisted, recentWindow = 5)
            _uiState.update {
                it.copy(
                    session = persisted,
                    comparison = refreshedComparison,
                    reviewChangesPending = false,
                    reviewSaved = true
                )
            }
        }
    }

    fun onDeleteAudio() {
        stopAudioPlayback()
        val path = _uiState.value.session?.audioFilePath ?: return
        runCatching { File(path).delete() }
        _uiState.update { it.copy(hasAudioFile = false, isPlayingAudio = false) }
    }

    fun prepareRepeatSameMatrix() {
        val seed = _uiState.value.session?.matrixSeed ?: return
        launchCoordinator.repeatWithSeed(seed)
    }

    fun prepareNewMatrix() {
        launchCoordinator.newMatrixSameConfig()
    }

    private fun stopAudioPlayback() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _uiState.update { it.copy(isPlayingAudio = false) }
    }

    override fun onCleared() {
        stopAudioPlayback()
        super.onCleared()
    }
}
