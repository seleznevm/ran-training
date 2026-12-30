package com.example.ran_training.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ran_training.data.export.PdfReportExporter
import com.example.ran_training.domain.analytics.FatigueAnalyzer
import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.usecase.CalculateSessionAnalyticsUseCase
import com.example.ran_training.domain.usecase.ExportSessionsCsvUseCase
import com.example.ran_training.domain.usecase.GetHistoryUseCase
import com.example.ran_training.domain.usecase.ManageProfilesUseCase
import com.example.ran_training.ui.components.TrendMetric
import com.example.ran_training.ui.settings.SessionDetailStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val manageProfilesUseCase: ManageProfilesUseCase,
    private val getHistoryUseCase: GetHistoryUseCase,
    private val analyticsUseCase: CalculateSessionAnalyticsUseCase,
    private val exportCsvUseCase: ExportSessionsCsvUseCase,
    private val fatigueAnalyzer: FatigueAnalyzer = FatigueAnalyzer(),
    private val sessionDetailStore: SessionDetailStore? = null,
    private val pdfReportExporter: PdfReportExporter? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private val _effects = Channel<HistoryUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val filterFlow = MutableStateFlow(FilterParams())

    init {
        viewModelScope.launch {
            manageProfilesUseCase.observeProfiles().collect { profiles ->
                _uiState.update { it.copy(profiles = profiles) }
            }
        }

        viewModelScope.launch {
            filterFlow.flatMapLatest { params ->
                val domainFilter = SessionFilter(
                    profileId = params.profileId,
                    category = params.category
                )
                getHistoryUseCase.observeSessions(domainFilter).combine(filterFlow) { list, currentParams ->
                    val cutoffMs = currentParams.periodDays?.let { days ->
                        System.currentTimeMillis() - days * 86_400_000L
                    }
                    val periodFiltered = if (cutoffMs == null) list else list.filter { it.timestampEpochMs >= cutoffMs }
                    val gridFiltered = if (currentParams.gridLabel == null) {
                        periodFiltered
                    } else {
                        periodFiltered.filter { "${it.rows}x${it.columns}" == currentParams.gridLabel }
                    }
                    gridFiltered to currentParams
                }
            }.collect { (filteredSessions, params) ->
                val sorted = filteredSessions.sortedByDescending { it.timestampEpochMs }
                val analytics = analyticsUseCase.aggregate(sorted)
                val errorMap = sessionDetailStore?.getAllErrorCellIndices().orEmpty()
                val fatigue = fatigueAnalyzer.analyze(sorted, errorMap)
                val dynamicGrids = (listOf("3x5", "4x6", "5x8", "5x10") +
                    sorted.map { "${it.rows}x${it.columns}" }).distinct()

                _uiState.update {
                    it.copy(
                        selectedProfileId = params.profileId,
                        selectedCategory = params.category,
                        selectedGridLabel = params.gridLabel,
                        selectedPeriodDays = params.periodDays,
                        availableGridLabels = dynamicGrids,
                        sessions = sorted,
                        analytics = analytics,
                        fatigueInsights = fatigue
                    )
                }
            }
        }
    }

    fun onSelectProfile(profileId: Long?) {
        filterFlow.update { it.copy(profileId = profileId) }
    }

    fun onSelectCategory(category: StimulusCategory?) {
        filterFlow.update { it.copy(category = category) }
    }

    fun onSelectGrid(gridLabel: String?) {
        filterFlow.update { it.copy(gridLabel = gridLabel) }
    }

    fun onSelectPeriodDays(days: Int?) {
        filterFlow.update { it.copy(periodDays = days) }
    }

    fun onExportPdf() {
        val state = _uiState.value
        val exporter = pdfReportExporter ?: return
        if (state.isExporting) return
        if (state.sessions.isEmpty()) {
            viewModelScope.launch { _effects.send(HistoryUiEffect.ExportEmpty) }
            return
        }
        _uiState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            try {
                val profileName = state.profiles
                    .firstOrNull { it.id == state.selectedProfileId }
                    ?.name ?: "All Profiles"
                val periodLabel = when (state.selectedPeriodDays) {
                    7 -> "Last 7 Days"
                    30 -> "Last 30 Days"
                    else -> "All Time"
                }
                val file = exporter.exportReport(
                    profileName = profileName,
                    periodLabel = periodLabel,
                    sessions = state.sessions,
                    analytics = state.analytics,
                    fatigue = state.fatigueInsights
                )
                _effects.send(HistoryUiEffect.SharePdfFile(file.absolutePath))
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun onSelectChartMetric(metric: TrendMetric) {
        _uiState.update { it.copy(chartMetric = metric) }
    }

    fun onDeleteSession(sessionId: Long) {
        viewModelScope.launch {
            getHistoryUseCase.deleteSession(sessionId)
        }
    }

    fun onExportCsv() {
        val state = _uiState.value
        if (state.isExporting) return
        if (state.sessions.isEmpty()) {
            viewModelScope.launch { _effects.send(HistoryUiEffect.ExportEmpty) }
            return
        }

        _uiState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            try {
                val filter = SessionFilter(
                    profileId = state.selectedProfileId,
                    category = state.selectedCategory
                )
                val fileName = "ran_sessions_${System.currentTimeMillis()}.csv"
                val result = exportCsvUseCase(filter = filter, fileName = fileName)
                if (result.sessionCount == 0) {
                    _effects.send(HistoryUiEffect.ExportEmpty)
                } else {
                    _effects.send(HistoryUiEffect.ShareCsvFile(result.filePath))
                }
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    private data class FilterParams(
        val profileId: Long? = null,
        val category: StimulusCategory? = null,
        val gridLabel: String? = null,
        val periodDays: Int? = null
    )
}
