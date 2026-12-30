package com.example.ran_training.ui.history

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ran_training.R
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.timer.TimeFormatter
import com.example.ran_training.ui.components.SpeedTrendChart
import com.example.ran_training.ui.components.TrendMetric
import com.example.ran_training.ui.theme.CalmAccentBlue
import com.example.ran_training.ui.theme.SemanticError
import com.example.ran_training.ui.theme.SemanticErrorContainer
import com.example.ran_training.ui.theme.SemanticSuccess
import com.example.ran_training.ui.theme.SemanticSuccessContainer
import org.koin.androidx.compose.koinViewModel
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
    onOpenSummary: (Long) -> Unit,
    viewModel: HistoryViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val exportEmptyText = stringResource(R.string.export_empty)
    val shareTitle = stringResource(R.string.export_share_title)
    val todayLabel = stringResource(R.string.date_today)
    val yesterdayLabel = stringResource(R.string.date_yesterday)

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HistoryUiEffect.ExportEmpty -> snackbarHostState.showSnackbar(exportEmptyText)
                is HistoryUiEffect.ShareCsvFile,
                is HistoryUiEffect.SharePdfFile -> {
                    val path = when (effect) {
                        is HistoryUiEffect.ShareCsvFile -> effect.filePath
                        is HistoryUiEffect.SharePdfFile -> effect.filePath
                        else -> ""
                    }
                    val mime = if (effect is HistoryUiEffect.SharePdfFile) "application/pdf" else "text/csv"
                    val file = File(path)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, shareTitle)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    val groupedSessions = remember(state.sessions, todayLabel, yesterdayLabel) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

        state.sessions.groupBy { rec ->
            val date = Instant.ofEpochMilli(rec.timestampEpochMs).atZone(zone).toLocalDate()
            when (date) {
                today -> todayLabel
                yesterday -> yesterdayLabel
                else -> date.format(dayFmt)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Compact PDF Report Button (CSV removed)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    FilledTonalButton(
                        onClick = viewModel::onExportPdf,
                        enabled = !state.isExporting,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_export_pdf),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Compact Horizontal Filter Strip (Period + Category + Profile + Grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedPeriodDays == null,
                            onClick = { viewModel.onSelectPeriodDays(null) },
                            label = { Text(stringResource(R.string.period_all), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = state.selectedPeriodDays == 7,
                            onClick = { viewModel.onSelectPeriodDays(7) },
                            label = { Text(stringResource(R.string.period_7_days), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = state.selectedPeriodDays == 30,
                            onClick = { viewModel.onSelectPeriodDays(30) },
                            label = { Text(stringResource(R.string.period_30_days), maxLines = 1, softWrap = false) }
                        )
                        if (state.profiles.size > 1) {
                            state.profiles.forEach { profile ->
                                FilterChip(
                                    selected = state.selectedProfileId == profile.id,
                                    onClick = {
                                        viewModel.onSelectProfile(
                                            if (state.selectedProfileId == profile.id) null else profile.id
                                        )
                                    },
                                    label = { Text(profile.name, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedCategory == null,
                            onClick = { viewModel.onSelectCategory(null) },
                            label = { Text(stringResource(R.string.all), maxLines = 1, softWrap = false) }
                        )
                        StimulusCategory.entries.forEach { category ->
                            FilterChip(
                                selected = state.selectedCategory == category,
                                onClick = { viewModel.onSelectCategory(category) },
                                label = {
                                    Text(
                                        text = localizedCategoryName(category),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                        state.availableGridLabels.forEach { grid ->
                            FilterChip(
                                selected = state.selectedGridLabel == grid,
                                onClick = {
                                    viewModel.onSelectGrid(if (state.selectedGridLabel == grid) null else grid)
                                },
                                label = { Text(grid.replace("x", "×"), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }

            // Aggregated KPI Strip
            item {
                val stats = state.analytics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactStatCard(
                        label = stringResource(R.string.stat_sessions),
                        value = stats.totalSessions.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    CompactStatCard(
                        label = stringResource(R.string.stat_avg_speed),
                        value = String.format(Locale.US, "%.2f/s", stats.averageItemsPerSecond),
                        modifier = Modifier.weight(1f)
                    )
                    CompactStatCard(
                        label = stringResource(R.string.stat_best_speed),
                        value = String.format(Locale.US, "%.2f/s", stats.bestItemsPerSecond),
                        modifier = Modifier.weight(1f)
                    )
                    CompactStatCard(
                        label = stringResource(R.string.stat_avg_accuracy),
                        value = String.format(Locale.US, "%.0f%%", stats.averageAccuracyPercent),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Speed / Duration Trend Chart Card (clean horizontal toggle row, zero wrapping!)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (state.chartMetric == TrendMetric.ITEMS_PER_SEC) {
                                    R.string.chart_title_speed
                                } else {
                                    R.string.chart_title_duration
                                }
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.chartMetric == TrendMetric.ITEMS_PER_SEC,
                                onClick = { viewModel.onSelectChartMetric(TrendMetric.ITEMS_PER_SEC) },
                                label = {
                                    Text(
                                        text = stringResource(R.string.chart_toggle_speed),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                            FilterChip(
                                selected = state.chartMetric == TrendMetric.DURATION_SEC,
                                onClick = { viewModel.onSelectChartMetric(TrendMetric.DURATION_SEC) },
                                label = {
                                    Text(
                                        text = stringResource(R.string.chart_toggle_duration),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                        SpeedTrendChart(
                            points = state.analytics.trendPoints,
                            metric = state.chartMetric
                        )
                    }
                }
            }

            // Fatigue & Error Heatmap Card (shown when sessions exist)
            if (state.sessions.isNotEmpty() && state.fatigueInsights.totalMarkedErrors > 0) {
                item {
                    val fatigue = state.fatigueInsights
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.heatmap_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val maxRowErr = (fatigue.rowErrorCounts.maxOrNull() ?: 1).coerceAtLeast(1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                fatigue.rowErrorCounts.forEachIndexed { idx, count ->
                                    val intensity = (count.toFloat() / maxRowErr.toFloat()).coerceIn(0.15f, 1f)
                                    val barColor = if (count == 0) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        SemanticError.copy(alpha = 0.25f + intensity * 0.75f)
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (count > 0) SemanticError else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((10 + (intensity * 28)).dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(barColor)
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = stringResource(R.string.heatmap_row_fmt, idx + 1),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (fatigue.hasFatigueSignal) {
                                Text(
                                    text = stringResource(
                                        R.string.heatmap_fatigue_warning_fmt,
                                        fatigue.lateRowErrorSharePercent
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticError
                                )
                            }
                        }
                    }
                }
            }

            // Grouped Session History
            if (state.sessions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                groupedSessions.forEach { (dateHeader, daySessions) ->
                    item(key = "header_$dateHeader") {
                        Text(
                            text = dateHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(daySessions, key = { it.id }) { session ->
                        CompactSessionHistoryRow(
                            session = session,
                            onClick = { onOpenSummary(session.id) },
                            onDelete = { viewModel.onDeleteSession(session.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CompactSessionHistoryRow(
    session: SessionRecord,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val timeText = remember(session.timestampEpochMs) {
        Instant.ofEpochMilli(session.timestampEpochMs)
            .atZone(ZoneId.systemDefault())
            .format(timeFormatter)
    }

    val (badgeGlyph, badgeTint) = when (session.category) {
        StimulusCategory.LETTERS -> "А" to CalmAccentBlue
        StimulusCategory.DIGITS -> "7" to Color(0xFF00796B)
        StimulusCategory.COLORS -> "●" to Color(0xFFE65100)
        StimulusCategory.OBJECTS -> "★" to Color(0xFF6A1B9A)
        StimulusCategory.STROOP -> "S" to Color(0xFFC62828)
        StimulusCategory.MIX -> "M" to Color(0xFF37474F)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact category badge (34dp)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(badgeTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeGlyph,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeTint
                )
            }

            // Title + Grid + Time (+ optional 1-line note)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${localizedCategoryName(session.category)} · ${session.rows}×${session.columns}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$timeText · ${TimeFormatter.formatElapsed(session.durationMs, showHundredths = false)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (session.notes.isNotBlank()) {
                    Text(
                        text = session.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Speed + Error pill
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(Locale.US, "%.2f/s", session.itemsPerSecond),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CalmAccentBlue,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(2.dp))
                val hasErr = session.errorCount > 0
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (hasErr) SemanticErrorContainer else SemanticSuccessContainer
                ) {
                    Text(
                        text = stringResource(R.string.history_err_pill_fmt, session.errorCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasErr) SemanticError else SemanticSuccess,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            // Compact delete button (28dp)
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun localizedCategoryName(category: StimulusCategory): String = when (category) {
    StimulusCategory.LETTERS -> stringResource(R.string.mode_letters)
    StimulusCategory.DIGITS -> stringResource(R.string.mode_digits)
    StimulusCategory.COLORS -> stringResource(R.string.mode_colors)
    StimulusCategory.OBJECTS -> stringResource(R.string.mode_objects)
    StimulusCategory.STROOP -> stringResource(R.string.mode_stroop_words)
    StimulusCategory.MIX -> stringResource(R.string.mode_random_mix)
}
