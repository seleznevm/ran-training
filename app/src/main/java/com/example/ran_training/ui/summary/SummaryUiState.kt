package com.example.ran_training.ui.summary

import com.example.ran_training.domain.analytics.SessionComparison
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.ui.settings.ObjectIconPack

data class SummaryUiState(
    val isLoading: Boolean = true,
    val session: SessionRecord? = null,
    val comparison: SessionComparison? = null,
    val noteText: String = "",
    val noteSaved: Boolean = false,
    val hasAudioFile: Boolean = false,
    val isPlayingAudio: Boolean = false,
    val reviewMatrix: RanMatrix? = null,
    val reviewErrorIndices: Set<Int> = emptySet(),
    val showMatrixReview: Boolean = false,
    val reviewChangesPending: Boolean = false,
    val reviewSaved: Boolean = false,
    val objectIconPack: ObjectIconPack = ObjectIconPack.TWEMOJI
)
