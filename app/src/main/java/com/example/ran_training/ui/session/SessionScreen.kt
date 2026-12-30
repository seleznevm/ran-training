package com.example.ran_training.ui.session

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ran_training.R
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.timer.TimeFormatter
import com.example.ran_training.ui.UiTestTags
import com.example.ran_training.ui.components.RanMatrixGrid
import com.example.ran_training.ui.theme.CalmAccentBlue
import com.example.ran_training.ui.theme.SemanticError
import com.example.ran_training.ui.theme.SemanticErrorContainer
import com.example.ran_training.ui.theme.SemanticSuccess
import com.example.ran_training.ui.theme.SemanticWarning
import com.example.ran_training.ui.theme.SemanticWarningContainer
import com.example.ran_training.ui.theme.TestDividerLight
import com.example.ran_training.ui.theme.TestInkHighContrast
import com.example.ran_training.ui.theme.TestSurfacePureWhite
import com.example.ran_training.ui.theme.TestSurfaceWarm
import org.koin.androidx.compose.koinViewModel

@Composable
fun SessionScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSummary: (Long) -> Unit,
    viewModel: SessionViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val deniedMsg = stringResource(R.string.audio_permission_denied)

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            // Inform user gracefully and proceed without audio
            viewModel.onAudioPermissionResult(false)
        } else {
            viewModel.onAudioPermissionResult(true)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SessionUiEffect.NavigateToSummary -> onNavigateToSummary(effect.sessionId)
                is SessionUiEffect.RequestAudioPermission -> {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                is SessionUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    // Start Voice Activity Detection automatically when enabled and permission is granted
    LaunchedEffect(state.voiceAutoStartStopEnabled, state.phase) {
        if (state.voiceAutoStartStopEnabled && (state.phase == SessionPhase.READY || state.phase == SessionPhase.PRACTICE)) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.startVoiceAutoMonitoringIfEnabled(true)
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Show graceful snackbar if permission was denied while recording was toggled on
    LaunchedEffect(state.phase, state.audioRecordingEnabled, state.isRecordingAudio) {
        if (state.phase == SessionPhase.RUNNING && state.audioRecordingEnabled && !state.isRecordingAudio) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                snackbarHostState.showSnackbar(deniedMsg)
            }
        }
    }

    // Auto-pause on lifecycle ON_PAUSE so background time never corrupts clinical metrics
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.onLifecyclePause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep screen awake during active training if enabled
    DisposableEffect(state.keepScreenOn) {
        val window = context.findActivity()?.window
        if (state.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    if (state.showRefreshConfirmDialog) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissRefreshDialog,
            title = { Text(stringResource(R.string.confirm_refresh_title)) },
            text = { Text(stringResource(R.string.confirm_refresh_body)) },
            confirmButton = {
                Button(
                    onClick = viewModel::onConfirmRefresh,
                    modifier = Modifier.testTag(UiTestTags.ConfirmRefreshBtn)
                ) {
                    Text(stringResource(R.string.confirm_refresh_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissRefreshDialog) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val forceLight = state.keepTestSurfaceLight
    val bgColor = if (forceLight) TestSurfacePureWhite else MaterialTheme.colorScheme.background
    val barBgColor = if (forceLight) TestSurfaceWarm else MaterialTheme.colorScheme.surface
    val inkColor = if (forceLight) TestInkHighContrast else MaterialTheme.colorScheme.onSurface
    val dividerColor = if (forceLight) TestDividerLight else MaterialTheme.colorScheme.outlineVariant

    Scaffold(
        containerColor = bgColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SessionTopBar(
                state = state,
                barBgColor = barBgColor,
                inkColor = inkColor,
                dividerColor = dividerColor,
                onBack = onNavigateBack,
                onPauseResume = viewModel::onPauseResume,
                onRefresh = viewModel::onRefreshRequested
            )
        },
        bottomBar = {
            SessionBottomBar(
                state = state,
                barBgColor = barBgColor,
                inkColor = inkColor,
                dividerColor = dividerColor,
                onStartTest = {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    viewModel.onStartTestRequested(hasPerm)
                },
                onError = {
                    if (state.hapticFeedbackEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    viewModel.onRecordError()
                },
                onSelfCorrection = {
                    if (state.hapticFeedbackEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    viewModel.onRecordSelfCorrection()
                },
                onFinish = viewModel::onFinishSession
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(bgColor)
        ) {
            // Voice VAD live indicator or Speech ASR chip
            if (state.isVoiceListening) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.vad_listening_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = CalmAccentBlue
                    )
                    LinearProgressIndicator(
                        progress = { state.voiceRmsLevel },
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = CalmAccentBlue
                    )
                }
            }
            if (state.speechRecognitionEnabled && state.phase == SessionPhase.RUNNING) {
                val asrText = if (state.lastRecognizedSpeech.isNotBlank()) {
                    stringResource(R.string.asr_heard_fmt, state.lastRecognizedSpeech)
                } else {
                    stringResource(R.string.vad_listening_label)
                }
                Text(
                    text = "🎙 $asrText",
                    style = MaterialTheme.typography.labelSmall,
                    color = CalmAccentBlue,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                )
            }

            // Optional personal-best ghost pace bar
            val ghostProgress = state.ghostPaceProgress
            if (ghostProgress != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.ghost_pace_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = CalmAccentBlue
                    )
                    LinearProgressIndicator(
                        progress = { ghostProgress },
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = CalmAccentBlue
                    )
                }
            }

            // Pre-start instruction banner or Practice Row banner
            if (state.phase == SessionPhase.PRACTICE) {
                Surface(
                    color = CalmAccentBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, CalmAccentBlue.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag(UiTestTags.PracticeRowBanner)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.practice_banner_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = CalmAccentBlue
                        )
                        Text(
                            text = stringResource(R.string.practice_banner_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = inkColor
                        )
                    }
                }
            } else if (state.phase == SessionPhase.READY) {
                Surface(
                    color = barBgColor,
                    border = BorderStroke(1.dp, dividerColor),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = resolveInstructionText(state),
                        style = MaterialTheme.typography.bodySmall,
                        color = inkColor,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (state.phase == SessionPhase.PAUSED) {
                Surface(
                    color = SemanticWarningContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.paused_banner),
                        style = MaterialTheme.typography.labelLarge,
                        color = SemanticWarning,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Row Highlight navigation strip when active
            if (state.rowHighlightEnabled && state.phase != SessionPhase.PRACTICE && state.matrix != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = viewModel::onPrevRow,
                        enabled = state.highlightedRow > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(stringResource(R.string.btn_prev_row))
                    }
                    Text(
                        text = stringResource(
                            R.string.row_indicator_fmt,
                            state.highlightedRow + 1,
                            state.matrix!!.rows
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = inkColor
                    )
                    FilledTonalButton(
                        onClick = viewModel::onNextRow,
                        enabled = state.highlightedRow < state.matrix!!.rows - 1,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(stringResource(R.string.btn_next_row))
                    }
                }
            }

            // Main Matrix or Practice Row Matrix
            val displayedMatrix = if (state.phase == SessionPhase.PRACTICE) {
                state.practiceMatrix
            } else {
                state.matrix
            }
            val displayedInk = if (state.phase == SessionPhase.PRACTICE) {
                state.practiceCellInkColors
            } else {
                state.cellInkColors
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val requestStartFromTap = {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    viewModel.onStartTestRequested(hasPerm)
                }

                if (displayedMatrix != null) {
                    RanMatrixGrid(
                        matrix = displayedMatrix,
                        language = state.language,
                        highlightedRow = if (state.rowHighlightEnabled && state.phase != SessionPhase.PRACTICE) {
                            state.highlightedRow
                        } else {
                            null
                        },
                        pacerCellIndex = if (state.phase == SessionPhase.RUNNING) state.pacerCellIndex else null,
                        errorCellIndices = if (state.phase == SessionPhase.PRACTICE) emptySet() else state.errorCellIndices,
                        matchedCellIndices = if (state.phase == SessionPhase.PRACTICE) emptySet() else state.matchedCellIndices,
                        cellInkColors = displayedInk,
                        increasedLineSpacing = state.increasedLineSpacing,
                        forceLightSurface = forceLight,
                        objectIconPack = state.objectIconPack,
                        onCellClick = when (state.phase) {
                            SessionPhase.READY -> { _ ->
                                if (state.countdownRemaining == null) {
                                    requestStartFromTap()
                                }
                            }
                            SessionPhase.RUNNING, SessionPhase.PAUSED -> { idx ->
                                if (state.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                viewModel.onToggleCellError(idx)
                            }
                            else -> null
                        }
                    )
                }

                // 3-2-1 Countdown overlay before timed start
                val countdown = state.countdownRemaining
                if (countdown != null) {
                    LaunchedEffect(countdown) {
                        if (state.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgColor.copy(alpha = 0.88f))
                            .clickable { viewModel.onSkipCountdown() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = CalmAccentBlue.copy(alpha = 0.14f),
                                border = BorderStroke(2.dp, CalmAccentBlue),
                                modifier = Modifier.size(120.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = countdown.toString(),
                                        style = MaterialTheme.typography.displayLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = CalmAccentBlue
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.countdown_tap_to_skip),
                                style = MaterialTheme.typography.labelMedium,
                                color = inkColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionTopBar(
    state: SessionUiState,
    barBgColor: Color,
    inkColor: Color,
    dividerColor: Color,
    onBack: () -> Unit,
    onPauseResume: () -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        color = barBgColor,
        border = BorderStroke(0.5.dp, dividerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.close),
                    tint = inkColor
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isRecordingAudio) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(SemanticErrorContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = SemanticError,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.recording_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticError,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }

                val timerText = if (state.hideTimer && state.phase == SessionPhase.RUNNING) {
                    stringResource(R.string.timer_hidden_label)
                } else if (state.config.timerMode == TimerMode.COUNTDOWN) {
                    TimeFormatter.formatCountdown(state.timerSnapshot.remainingMs)
                } else {
                    TimeFormatter.formatElapsed(state.timerSnapshot.elapsedMs)
                }

                Text(
                    text = timerText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = inkColor,
                    modifier = Modifier.testTag(UiTestTags.TimerText)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.phase == SessionPhase.RUNNING || state.phase == SessionPhase.PAUSED) {
                    IconButton(
                        onClick = onPauseResume,
                        modifier = Modifier.testTag(UiTestTags.PauseResumeBtn)
                    ) {
                        Icon(
                            imageVector = if (state.phase == SessionPhase.RUNNING) {
                                Icons.Default.Pause
                            } else {
                                Icons.Default.PlayArrow
                            },
                            contentDescription = stringResource(
                                if (state.phase == SessionPhase.RUNNING) R.string.btn_pause else R.string.btn_resume
                            ),
                            tint = CalmAccentBlue
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag(UiTestTags.RefreshBtn)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.btn_refresh),
                        tint = inkColor
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionBottomBar(
    state: SessionUiState,
    barBgColor: Color,
    inkColor: Color,
    dividerColor: Color,
    onStartTest: () -> Unit,
    onError: () -> Unit,
    onSelfCorrection: () -> Unit,
    onFinish: () -> Unit
) {
    Surface(
        color = barBgColor,
        border = BorderStroke(0.5.dp, dividerColor)
    ) {
        if (state.phase == SessionPhase.PRACTICE || state.phase == SessionPhase.READY) {
            Button(
                onClick = onStartTest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(50.dp)
                    .testTag(UiTestTags.StartTestBtn),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_start_test),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Error button (never stops timer)
                FilledTonalButton(
                    onClick = onError,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SemanticErrorContainer,
                        contentColor = SemanticError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(UiTestTags.ErrorBtn)
                ) {
                    Text(
                        text = "${stringResource(R.string.btn_error)} (${state.errorCount})",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.testTag(UiTestTags.ErrorCountText)
                    )
                }

                // Self-Correction button — shown only in Specialist Mode (Settings)
                if (state.specialistModeEnabled) {
                    FilledTonalButton(
                        onClick = onSelfCorrection,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = SemanticWarningContainer,
                            contentColor = SemanticWarning
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(UiTestTags.SelfCorrectionBtn)
                    ) {
                        Text(
                            text = "${stringResource(R.string.btn_self_correction)} (${state.selfCorrectionCount})",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.testTag(UiTestTags.SelfCorrectionCountText)
                        )
                    }
                }

                // Finish button
                Button(
                    onClick = onFinish,
                    enabled = !state.isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SemanticSuccess,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(UiTestTags.FinishBtn)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_finish),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveInstructionText(state: SessionUiState): String {
    val config = state.config
    return when {
        config.trainingMode == TrainingMode.STROOP ||
            config.category == StimulusCategory.STROOP ||
            state.cellInkColors.isNotEmpty() -> {
            if (config.stroopInstruction == StroopInstruction.NAME_INK_COLOR) {
                stringResource(R.string.instruction_stroop_color)
            } else {
                stringResource(R.string.instruction_stroop_symbol)
            }
        }
        config.trainingMode == TrainingMode.RAS_ALTERNATING -> stringResource(R.string.instruction_ras)
        config.category == StimulusCategory.LETTERS -> stringResource(R.string.instruction_letters)
        config.category == StimulusCategory.DIGITS -> stringResource(R.string.instruction_digits)
        config.category == StimulusCategory.COLORS -> stringResource(R.string.instruction_colors)
        config.category == StimulusCategory.OBJECTS -> stringResource(R.string.instruction_objects)
        else -> stringResource(R.string.instruction_mix)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
