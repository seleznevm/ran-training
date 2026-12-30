package com.example.ran_training.ui.history

import com.example.ran_training.domain.analytics.FatigueInsights
import com.example.ran_training.domain.model.SessionAnalytics
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.UserProfile
import com.example.ran_training.ui.components.TrendMetric

data class HistoryUiState(
    val profiles: List<UserProfile> = emptyList(),
    val selectedProfileId: Long? = null,
    val selectedCategory: StimulusCategory? = null,
    val selectedGridLabel: String? = null, // e.g. "5x10" or null for All
    val selectedPeriodDays: Int? = null, // 7, 30, or null for All
    val availableGridLabels: List<String> = listOf("3x5", "4x6", "5x8", "5x10"),
    val chartMetric: TrendMetric = TrendMetric.ITEMS_PER_SEC,
    val sessions: List<SessionRecord> = emptyList(),
    val analytics: SessionAnalytics = SessionAnalytics(),
    val fatigueInsights: FatigueInsights = FatigueInsights(),
    val isExporting: Boolean = false
)

sealed interface HistoryUiEffect {
    data class ShareCsvFile(val filePath: String) : HistoryUiEffect
    data class SharePdfFile(val filePath: String) : HistoryUiEffect
    data object ExportEmpty : HistoryUiEffect
}
