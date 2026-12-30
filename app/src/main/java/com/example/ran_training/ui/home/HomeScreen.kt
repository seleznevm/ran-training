package com.example.ran_training.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ran_training.R
import com.example.ran_training.domain.model.ObjectCategoryGroup
import com.example.ran_training.domain.model.ProgramExercise
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingProgram
import com.example.ran_training.domain.model.UserProfile
import com.example.ran_training.ui.UiTestTags
import com.example.ran_training.ui.onboarding.OnboardingDialog
import com.example.ran_training.ui.theme.SemanticWarning
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onStartTraining: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAboutMethod by remember { mutableStateOf(false) }

    if (state.showDisclaimerDialog) {
        OnboardingDialog(onComplete = viewModel::onAcceptDisclaimer)
    }

    if (showAboutMethod) {
        AboutMethodDialog(onDismiss = { showAboutMethod = false })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Profile Switcher
            item {
                HomeHeader(
                    profiles = state.profiles,
                    activeProfile = state.activeProfile,
                    onSelectProfile = viewModel::onSelectProfile,
                    onOpenAboutMethod = { showAboutMethod = true }
                )
            }

            // Gamification Streak + Daily Goal Card (only when enabled)
            if (state.gamificationEnabled) {
                item {
                    StreakGoalCard(
                        currentStreakDays = state.streak.currentStreakDays,
                        sessionsToday = state.streak.sessionsToday,
                        dailyGoal = state.dailyGoalSessions
                    )
                }
            }

            // Quick 1-Tap Presets
            item {
                QuickStartPresetsSection(
                    onLaunchPreset = { preset ->
                        viewModel.launchQuickPreset(preset)
                        onStartTraining()
                    }
                )
            }

            // 14 / 30-Day Training Program Card
            item {
                TrainingProgramCard(
                    progress = state.programProgress,
                    language = state.language,
                    onSelectProgram = viewModel::onSelectTrainingProgram,
                    onLaunchExercise = { stepIdx, exercise ->
                        viewModel.launchProgramExercise(stepIdx, exercise)
                        onStartTraining()
                    }
                )
            }

            // Expandable Customize Header (Progressive Disclosure)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onToggleCustomizeExpanded() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.section_customize_training),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${state.rows}×${state.columns} · ${modeShortLabel(state.selectedMode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (state.isCustomizeExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (state.isCustomizeExpanded) {
            // Mode Picker Card
            item {
                SetupSectionCard(title = stringResource(R.string.section_mode)) {
                    Text(
                        text = stringResource(R.string.group_classic_ran),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            SetupModeOption.CLASSIC_LETTERS to R.string.mode_letters,
                            SetupModeOption.CLASSIC_DIGITS to R.string.mode_digits,
                            SetupModeOption.CLASSIC_COLORS to R.string.mode_colors,
                            SetupModeOption.CLASSIC_OBJECTS to R.string.mode_objects
                        ).forEach { (option, labelRes) ->
                            FilterChip(
                                selected = state.selectedMode == option,
                                onClick = { viewModel.onSelectMode(option) },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.group_ras),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedMode == SetupModeOption.RAS_2,
                            onClick = { viewModel.onSelectMode(SetupModeOption.RAS_2) },
                            label = { Text(stringResource(R.string.mode_ras2)) }
                        )
                        FilterChip(
                            selected = state.selectedMode == SetupModeOption.RAS_3,
                            onClick = { viewModel.onSelectMode(SetupModeOption.RAS_3) },
                            label = { Text(stringResource(R.string.mode_ras3)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.group_extended),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            SetupModeOption.STROOP_WORDS to R.string.mode_stroop_words,
                            SetupModeOption.COLORED_DIGITS to R.string.mode_colored_digits,
                            SetupModeOption.COLORED_LETTERS to R.string.mode_colored_letters,
                            SetupModeOption.COLORED_OBJECTS to R.string.mode_colored_objects,
                            SetupModeOption.RANDOM_MIX to R.string.mode_random_mix
                        ).forEach { (option, labelRes) ->
                            FilterChip(
                                selected = state.selectedMode == option,
                                onClick = { viewModel.onSelectMode(option) },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }

                    if (state.selectedMode.supportsStroopInstruction) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.stroop_instruction_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.stroopInstruction == StroopInstruction.NAME_INK_COLOR,
                                onClick = { viewModel.onSelectStroopInstruction(StroopInstruction.NAME_INK_COLOR) },
                                label = { Text(stringResource(R.string.stroop_name_color)) }
                            )
                            FilterChip(
                                selected = state.stroopInstruction == StroopInstruction.READ_WORD,
                                onClick = { viewModel.onSelectStroopInstruction(StroopInstruction.READ_WORD) },
                                label = { Text(stringResource(R.string.stroop_name_symbol)) }
                            )
                        }
                    }

                    if (state.selectedMode.isObjectMode) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.object_category_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                ObjectCategoryGroup.ALL to R.string.obj_cat_all,
                                ObjectCategoryGroup.ANIMALS_NATURE to R.string.obj_cat_animals_nature,
                                ObjectCategoryGroup.FOOD_DRINK to R.string.obj_cat_food_drink,
                                ObjectCategoryGroup.TRAVEL_PLACES to R.string.obj_cat_travel_places,
                                ObjectCategoryGroup.OBJECTS to R.string.obj_cat_objects,
                                ObjectCategoryGroup.ACTIVITIES to R.string.obj_cat_activities,
                                ObjectCategoryGroup.PEOPLE_SMILEYS to R.string.obj_cat_people_smileys,
                                ObjectCategoryGroup.SYMBOLS to R.string.obj_cat_symbols
                            ).forEach { (group, labelRes) ->
                                FilterChip(
                                    selected = state.objectCategoryGroup == group,
                                    onClick = { viewModel.onSelectObjectCategoryGroup(group) },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
                    }

                    if (state.selectedMode.usesColors) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OptionSwitchRow(
                            label = stringResource(R.string.okabe_ito_toggle),
                            checked = state.isOkabeItoEnabled,
                            onCheckedChange = viewModel::onToggleOkabeIto
                        )
                    }
                }
            }

            // Custom Symbol Selector for Letters / Digits
            if (state.selectedMode.supportsCustomSymbols && state.availableSymbols.isNotEmpty()) {
                item {
                    SetupSectionCard(title = stringResource(R.string.section_custom_symbols)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.custom_symbols_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.customSelectedSymbols.isNotEmpty()) {
                                TextButton(onClick = viewModel::onResetCustomSymbols) {
                                    Text(stringResource(R.string.use_default))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.availableSymbols.forEach { sym ->
                                FilterChip(
                                    selected = sym in state.customSelectedSymbols,
                                    onClick = { viewModel.onToggleCustomSymbol(sym) },
                                    label = { Text(sym, fontWeight = FontWeight.SemiBold) }
                                )
                            }
                        }
                    }
                }
            }

            // Grid & Unique Count
            item {
                SetupSectionCard(title = stringResource(R.string.section_grid)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultGridPresets.forEach { preset ->
                            FilterChip(
                                selected = state.rows == preset.rows && state.columns == preset.cols,
                                onClick = { viewModel.onSelectGridPreset(preset) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StepperRow(
                        label = stringResource(R.string.grid_rows),
                        value = state.rows,
                        onDecrement = { viewModel.onUpdateRows(state.rows - 1) },
                        onIncrement = { viewModel.onUpdateRows(state.rows + 1) },
                        canDecrement = state.rows > 2,
                        canIncrement = state.rows < 10
                    )
                    StepperRow(
                        label = stringResource(R.string.grid_cols),
                        value = state.columns,
                        onDecrement = { viewModel.onUpdateColumns(state.columns - 1) },
                        onIncrement = { viewModel.onUpdateColumns(state.columns + 1) },
                        canDecrement = state.columns > 3,
                        canIncrement = state.columns < 12
                    )
                    StepperRow(
                        label = stringResource(R.string.unique_count),
                        value = state.uniqueCount,
                        onDecrement = { viewModel.onUpdateUniqueCount(state.uniqueCount - 1) },
                        onIncrement = { viewModel.onUpdateUniqueCount(state.uniqueCount + 1) },
                        canDecrement = state.uniqueCount > 3,
                        canIncrement = state.uniqueCount < 10
                    )
                    Text(
                        text = stringResource(R.string.total_items_fmt, state.totalItems),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Timer Mode
            item {
                SetupSectionCard(title = stringResource(R.string.section_timer)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.timerMode == TimerMode.STOPWATCH,
                            onClick = { viewModel.onSelectTimerMode(TimerMode.STOPWATCH) },
                            label = { Text(stringResource(R.string.timer_stopwatch)) }
                        )
                        FilterChip(
                            selected = state.timerMode == TimerMode.COUNTDOWN,
                            onClick = { viewModel.onSelectTimerMode(TimerMode.COUNTDOWN) },
                            label = { Text(stringResource(R.string.timer_countdown)) }
                        )
                    }
                    if (state.timerMode == TimerMode.COUNTDOWN) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 45, 60, 90).forEach { sec ->
                                FilterChip(
                                    selected = state.countdownSec == sec,
                                    onClick = { viewModel.onSelectCountdownSec(sec) },
                                    label = { Text(stringResource(R.string.countdown_seconds_fmt, sec)) }
                                )
                            }
                        }
                    }
                }
            }

            // Quick Training Toggles
            item {
                SetupSectionCard(title = stringResource(R.string.section_quick_options)) {
                    OptionSwitchRow(
                        label = stringResource(R.string.opt_practice_row),
                        checked = state.practiceRowEnabled,
                        onCheckedChange = viewModel::onTogglePracticeRow
                    )
                    OptionSwitchRow(
                        label = stringResource(R.string.opt_row_highlight),
                        checked = state.rowHighlightEnabled,
                        onCheckedChange = viewModel::onToggleRowHighlight
                    )
                    OptionSwitchRow(
                        label = stringResource(R.string.opt_pacer),
                        checked = state.pacerEnabled,
                        onCheckedChange = viewModel::onTogglePacer
                    )
                    OptionSwitchRow(
                        label = stringResource(R.string.opt_hide_timer),
                        checked = state.hideTimer,
                        onCheckedChange = viewModel::onToggleHideTimer
                    )
                    OptionSwitchRow(
                        label = stringResource(R.string.opt_audio_recording),
                        checked = state.audioRecordingEnabled,
                        onCheckedChange = viewModel::onToggleAudioRecording
                    )
                }
            }
            }
        }

        // Sticky Start Training CTA
        Surface(
            tonalElevation = 2.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    viewModel.prepareAndLaunchSession()
                    onStartTraining()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp)
                    .testTag(UiTestTags.StartTrainingBtn),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cta_start_training),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainingProgramCard(
    progress: ProgramProgressState,
    language: StimulusLanguage,
    onSelectProgram: (String) -> Unit,
    onLaunchExercise: (Int, ProgramExercise) -> Unit
) {
    val program = progress.activeProgram
    val day = progress.currentDayOneBased
    val exercises = remember(program.id, day) { program.exercisesForDay(day) }
    val dayFraction = (progress.completedDays.toFloat() / program.totalDays.toFloat()).coerceIn(0f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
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
                        text = stringResource(R.string.section_training_plan),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.plan_day_progress_fmt, day, program.totalDays),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = program.id == TrainingProgram.PLAN_14_DAYS.id,
                        onClick = { onSelectProgram(TrainingProgram.PLAN_14_DAYS.id) },
                        label = { Text(stringResource(R.string.plan_14d_short)) }
                    )
                    FilterChip(
                        selected = program.id == TrainingProgram.PLAN_30_DAYS.id,
                        onClick = { onSelectProgram(TrainingProgram.PLAN_30_DAYS.id) },
                        label = { Text(stringResource(R.string.plan_30d_short)) }
                    )
                }
            }

            LinearProgressIndicator(
                progress = { dayFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                exercises.forEachIndexed { idx, ex ->
                    val done = idx in progress.completedStepsToday
                    val label = if (language == StimulusLanguage.RU) ex.titleRu else ex.titleEn
                    FilterChip(
                        selected = done,
                        onClick = { onLaunchExercise(idx, ex) },
                        label = { Text(if (done) "✓ $label" else "${idx + 1}. $label") }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStartPresetsSection(
    onLaunchPreset: (QuickStartPreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.section_quick_start),
            style = MaterialTheme.typography.titleMedium
        )
        val presets = listOf(
            Triple(QuickStartPreset.CLASSIC_RAN, R.string.preset_classic_ran_title, R.string.preset_classic_ran_sub),
            Triple(QuickStartPreset.OBJECTS_1000, R.string.preset_objects_title, R.string.preset_objects_sub),
            Triple(QuickStartPreset.STROOP, R.string.preset_stroop_title, R.string.preset_stroop_sub),
            Triple(QuickStartPreset.RAS_3, R.string.preset_ras3_title, R.string.preset_ras3_sub)
        )
        presets.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (preset, titleRes, subRes) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onLaunchPreset(preset) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(titleRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = stringResource(subRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun modeShortLabel(mode: SetupModeOption): String = when (mode) {
    SetupModeOption.CLASSIC_LETTERS -> stringResource(R.string.mode_letters)
    SetupModeOption.CLASSIC_DIGITS -> stringResource(R.string.mode_digits)
    SetupModeOption.CLASSIC_COLORS -> stringResource(R.string.mode_colors)
    SetupModeOption.CLASSIC_OBJECTS -> stringResource(R.string.mode_objects)
    SetupModeOption.RAS_2 -> stringResource(R.string.mode_ras2)
    SetupModeOption.RAS_3 -> stringResource(R.string.mode_ras3)
    SetupModeOption.STROOP_WORDS -> stringResource(R.string.mode_stroop_words)
    SetupModeOption.COLORED_DIGITS -> stringResource(R.string.mode_colored_digits)
    SetupModeOption.COLORED_LETTERS -> stringResource(R.string.mode_colored_letters)
    SetupModeOption.COLORED_OBJECTS -> stringResource(R.string.mode_colored_objects)
    SetupModeOption.RANDOM_MIX -> stringResource(R.string.mode_random_mix)
}

@Composable
private fun HomeHeader(
    profiles: List<UserProfile>,
    activeProfile: UserProfile?,
    onSelectProfile: (Long) -> Unit,
    onOpenAboutMethod: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenAboutMethod)
                    .padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.link_about_method),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.testTag(UiTestTags.ProfileSwitcher),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(activeProfile?.avatarColorHex ?: 0xFF1673B8))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = activeProfile?.name ?: stringResource(R.string.profile_active),
                    style = MaterialTheme.typography.labelLarge
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                profiles.forEach { profile ->
                    DropdownMenuItem(
                        text = { Text(profile.name) },
                        onClick = {
                            expanded = false
                            onSelectProfile(profile.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakGoalCard(
    currentStreakDays: Int,
    sessionsToday: Int,
    dailyGoal: Int
) {
    val progress = (sessionsToday.toFloat() / dailyGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTestTags.StreakCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = SemanticWarning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.streak_days_fmt, currentStreakDays),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = stringResource(R.string.daily_goal_fmt, sessionsToday, dailyGoal),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun SetupSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement, enabled = canDecrement, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Remove, contentDescription = null)
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.width(32.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = onIncrement, enabled = canIncrement, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    }
}

@Composable
private fun OptionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
