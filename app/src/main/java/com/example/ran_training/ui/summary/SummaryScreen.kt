package com.example.ran_training.ui.summary

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ran_training.R
import com.example.ran_training.domain.timer.TimeFormatter
import com.example.ran_training.ui.UiTestTags
import com.example.ran_training.ui.components.RanMatrixGrid
import com.example.ran_training.ui.theme.SemanticError
import com.example.ran_training.ui.theme.SemanticSuccess
import com.example.ran_training.ui.theme.SemanticSuccessContainer
import com.example.ran_training.ui.theme.SemanticWarning
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.util.Locale

@Composable
fun SummaryScreen(
    sessionId: Long,
    onRepeatSameMatrix: () -> Unit,
    onNewMatrix: () -> Unit,
    onGoHome: () -> Unit,
    viewModel: SummaryViewModel = koinViewModel(parameters = { parametersOf(sessionId) })
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(UiTestTags.SummaryRoot),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val session = state.session
    if (session == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(UiTestTags.SummaryRoot),
            contentAlignment = Alignment.Center
        ) {
            Button(onClick = onGoHome) {
                Text(stringResource(R.string.btn_home))
            }
        }
        return
    }

    val comparison = state.comparison

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(UiTestTags.SummaryRoot),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.summary_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${session.category.name} • ${session.rows}×${session.columns}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (comparison?.isNewPersonalBest == true) {
                    Surface(
                        color = SemanticSuccessContainer,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = SemanticSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.badge_personal_best),
                                style = MaterialTheme.typography.labelMedium,
                                color = SemanticSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Primary Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = stringResource(R.string.metric_total_time),
                    value = TimeFormatter.formatElapsed(session.durationMs, showHundredths = false),
                    subtext = stringResource(R.string.metric_avg_item_ms_fmt, session.avgTimePerItemMs),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = stringResource(R.string.metric_speed),
                    value = stringResource(R.string.metric_items_per_sec_fmt, session.itemsPerSecond),
                    subtext = "${String.format(Locale.US, "%.1f", session.accuracyPercent)}% ${stringResource(R.string.metric_accuracy)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditableErrorMetricTile(
                    label = stringResource(R.string.metric_errors),
                    errorCount = session.errorCount,
                    onDecrement = { viewModel.onAdjustErrorCount(-1) },
                    onIncrement = { viewModel.onAdjustErrorCount(+1) },
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = stringResource(R.string.metric_self_corrections),
                    value = session.selfCorrectionCount.toString(),
                    valueColor = if (session.selfCorrectionCount > 0) SemanticWarning else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Comparison Card (vs PB and vs Last 5 Avg)
        if (comparison != null) {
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
                        val deltaPb = comparison.deltaFromBestItemsPerSec
                        val deltaRecent = comparison.deltaFromRecentAvgItemsPerSec

                        if (deltaPb == null && deltaRecent == null) {
                            Text(
                                text = stringResource(R.string.compare_first_session),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            if (deltaPb != null) {
                                DeltaRow(
                                    label = stringResource(R.string.compare_vs_pb),
                                    deltaItemsPerSec = deltaPb
                                )
                            }
                            if (deltaRecent != null) {
                                DeltaRow(
                                    label = stringResource(R.string.compare_vs_last5, comparison.recentSampleSize),
                                    deltaItemsPerSec = deltaRecent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Optional Audio Recording Playback / Delete
        if (state.hasAudioFile) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.audio_recording_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(onClick = viewModel::onToggleAudioPlayback) {
                                Icon(
                                    imageVector = if (state.isPlayingAudio) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (state.isPlayingAudio) R.string.audio_stop else R.string.audio_play
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(onClick = viewModel::onDeleteAudio) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.audio_delete),
                                    tint = SemanticError
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Matrix & Audio Error Review Card
        val reviewMatrix = state.reviewMatrix
        if (reviewMatrix != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.review_matrix_title),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.review_matrix_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = viewModel::onToggleMatrixReview) {
                                Text(
                                    stringResource(
                                        if (state.showMatrixReview) R.string.btn_hide else R.string.btn_show
                                    )
                                )
                            }
                        }

                        if (state.showMatrixReview) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                            ) {
                                RanMatrixGrid(
                                    matrix = reviewMatrix,
                                    language = session.language,
                                    errorCellIndices = state.reviewErrorIndices,
                                    forceLightSurface = true,
                                    objectIconPack = state.objectIconPack,
                                    onCellClick = viewModel::onToggleReviewCellError
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.review_marked_errors_fmt,
                                        state.reviewErrorIndices.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.reviewErrorIndices.isNotEmpty()) SemanticError else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = viewModel::onSaveReviewErrors,
                                    enabled = state.reviewChangesPending
                                ) {
                                    Text(
                                        if (state.reviewSaved) "✓ ${stringResource(R.string.save)}" else stringResource(R.string.btn_save_errors)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Session Note Input
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = state.noteText,
                        onValueChange = viewModel::onNoteChanged,
                        label = { Text(stringResource(R.string.session_note_label)) },
                        placeholder = { Text(stringResource(R.string.session_note_placeholder)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(UiTestTags.SessionNoteInput)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        FilledTonalButton(onClick = viewModel::onSaveNote) {
                            Text(
                                text = if (state.noteSaved) "✓ ${stringResource(R.string.save)}" else stringResource(R.string.save)
                            )
                        }
                    }
                }
            }
        }

        // Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        viewModel.prepareRepeatSameMatrix()
                        onRepeatSameMatrix()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(UiTestTags.RepeatSameMatrixBtn),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_repeat_same_matrix))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            viewModel.prepareNewMatrix()
                            onNewMatrix()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag(UiTestTags.NewMatrixBtn),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_new_matrix))
                    }

                    OutlinedButton(
                        onClick = onGoHome,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag(UiTestTags.SummaryHomeBtn),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_home))
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtext: String? = null,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            if (subtext != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EditableErrorMetricTile(
    label: String,
    errorCount: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = errorCount > 0,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = errorCount.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (errorCount > 0) SemanticError else MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DeltaRow(
    label: String,
    deltaItemsPerSec: Double
) {
    val sign = if (deltaItemsPerSec >= 0) "+" else ""
    val color = if (deltaItemsPerSec >= 0) SemanticSuccess else SemanticError
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = String.format(Locale.US, "%s%.2f items/s", sign, deltaItemsPerSec),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
