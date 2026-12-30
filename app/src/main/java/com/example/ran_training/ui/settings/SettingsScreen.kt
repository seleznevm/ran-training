package com.example.ran_training.ui.settings

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ran_training.R
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.UserProfile
import com.example.ran_training.ui.UiTestTags
import com.example.ran_training.ui.theme.SemanticError
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<UserProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<UserProfile?>(null) }

    if (showCreateDialog) {
        ProfileEditorDialog(
            title = stringResource(R.string.dialog_create_profile),
            initialName = "",
            initialAge = "",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, age ->
                viewModel.onCreateProfile(name, age)
                showCreateDialog = false
            }
        )
    }

    editingProfile?.let { profile ->
        ProfileEditorDialog(
            title = stringResource(R.string.dialog_edit_profile),
            initialName = profile.name,
            initialAge = profile.ageGroup.orEmpty(),
            onDismiss = { editingProfile = null },
            onConfirm = { name, age ->
                viewModel.onRenameProfile(profile, name, age)
                editingProfile = null
            }
        )
    }

    deletingProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            title = { Text(stringResource(R.string.dialog_delete_profile)) },
            text = { Text(stringResource(R.string.dialog_delete_profile_body, profile.name)) },
            confirmButton = {
                Button(onClick = {
                    viewModel.onDeleteProfile(profile.id)
                    deletingProfile = null
                }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // Profiles CRUD Section
            item {
                SettingsCard(title = stringResource(R.string.section_profiles)) {
                    state.profiles.forEachIndexed { idx, profile ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        val isActive = profile.id == state.activeProfileId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.onSelectProfile(profile.id) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(profile.avatarColorHex))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (!profile.ageGroup.isNullOrBlank()) {
                                        Text(
                                            text = profile.ageGroup,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { editingProfile = profile }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.dialog_edit_profile),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (state.profiles.size > 1) {
                                    IconButton(onClick = { deletingProfile = profile }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                            tint = SemanticError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(UiTestTags.AddProfileBtn)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_add_profile))
                    }
                }
            }

            // Appearance & Accessibility
            item {
                SettingsCard(title = stringResource(R.string.section_appearance)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.pref_language), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.language == StimulusLanguage.EN,
                                onClick = { viewModel.onSelectLanguage(StimulusLanguage.EN) },
                                label = { Text("English") }
                            )
                            FilterChip(
                                selected = state.language == StimulusLanguage.RU,
                                onClick = { viewModel.onSelectLanguage(StimulusLanguage.RU) },
                                label = { Text("Русский") }
                            )
                        }
                    }

                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_dark_menus),
                        checked = state.darkMenus,
                        onCheckedChange = viewModel::onToggleDarkMenus
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_keep_test_light),
                        checked = state.keepTestSurfaceLight,
                        onCheckedChange = viewModel::onToggleKeepTestSurfaceLight
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_increased_line_spacing),
                        checked = state.increasedLineSpacing,
                        onCheckedChange = viewModel::onToggleIncreasedLineSpacing
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_okabe_ito),
                        checked = state.okabeItoEnabled,
                        onCheckedChange = viewModel::onToggleOkabeIto
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pref_object_icon_style),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.objectIconPack == ObjectIconPack.TWEMOJI,
                                onClick = { viewModel.onSelectObjectIconPack(ObjectIconPack.TWEMOJI) },
                                label = { Text(stringResource(R.string.pref_icon_style_twemoji)) }
                            )
                            FilterChip(
                                selected = state.objectIconPack == ObjectIconPack.OPENMOJI,
                                onClick = { viewModel.onSelectObjectIconPack(ObjectIconPack.OPENMOJI) },
                                label = { Text(stringResource(R.string.pref_icon_style_openmoji)) }
                            )
                            FilterChip(
                                selected = state.objectIconPack == ObjectIconPack.SYSTEM_EMOJI,
                                onClick = { viewModel.onSelectObjectIconPack(ObjectIconPack.SYSTEM_EMOJI) },
                                label = { Text(stringResource(R.string.pref_icon_style_emoji)) }
                            )
                        }
                    }
                }
            }

            // Training Controls
            item {
                SettingsCard(title = stringResource(R.string.section_training_defaults)) {
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_specialist_mode),
                        checked = state.specialistModeEnabled,
                        onCheckedChange = viewModel::onToggleSpecialistMode
                    )
                    Text(
                        text = stringResource(R.string.pref_specialist_mode_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_countdown_before_start),
                        checked = state.countdownBeforeStartEnabled,
                        onCheckedChange = viewModel::onToggleCountdownBeforeStart
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_practice_row),
                        checked = state.practiceRowEnabled,
                        onCheckedChange = viewModel::onTogglePracticeRow
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_hide_timer),
                        checked = state.hideTimer,
                        onCheckedChange = viewModel::onToggleHideTimer
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_row_highlight),
                        checked = state.rowHighlightEnabled,
                        onCheckedChange = viewModel::onToggleRowHighlight
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_pacer),
                        checked = state.pacerEnabled,
                        onCheckedChange = viewModel::onTogglePacer
                    )
                    if (state.pacerEnabled) {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                text = stringResource(R.string.pref_pacer_speed_fmt, state.pacerItemsPerSec),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = state.pacerItemsPerSec,
                                onValueChange = viewModel::onUpdatePacerSpeed,
                                valueRange = 0.5f..4.0f,
                                steps = 6
                            )
                            SettingsSwitchRow(
                                label = stringResource(R.string.pref_adaptive_pacer),
                                checked = state.adaptivePacerEnabled,
                                onCheckedChange = viewModel::onToggleAdaptivePacer
                            )
                        }
                    }
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_voice_vad),
                        checked = state.voiceAutoStartStopEnabled,
                        onCheckedChange = viewModel::onToggleVoiceAutoStartStop
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_speech_asr),
                        checked = state.speechRecognitionEnabled,
                        onCheckedChange = viewModel::onToggleSpeechRecognition
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_haptic),
                        checked = state.hapticFeedbackEnabled,
                        onCheckedChange = viewModel::onToggleHaptic
                    )
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_keep_screen_on),
                        checked = state.keepScreenOn,
                        onCheckedChange = viewModel::onToggleKeepScreenOn
                    )
                }
            }

            // Audio Recording
            item {
                SettingsCard(title = stringResource(R.string.section_audio)) {
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_audio_enabled),
                        checked = state.audioRecordingEnabled,
                        onCheckedChange = viewModel::onToggleAudioRecording
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val removed = viewModel.cleanupOldRecordings(context, maxAgeDays = 30)
                            val msg = context.getString(R.string.cleanup_audio_result_fmt, removed)
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_cleanup_audio))
                    }
                }
            }

            // Gamification & Goals
            item {
                SettingsCard(title = stringResource(R.string.section_gamification)) {
                    SettingsSwitchRow(
                        label = stringResource(R.string.pref_gamification),
                        checked = state.gamificationEnabled,
                        onCheckedChange = viewModel::onToggleGamification
                    )
                    if (state.gamificationEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.pref_daily_goal_fmt, state.dailyGoalSessions),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.onUpdateDailyGoal(state.dailyGoalSessions - 1) },
                                    enabled = state.dailyGoalSessions > 1
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = null)
                                }
                                Text(
                                    text = state.dailyGoalSessions.toString(),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                IconButton(
                                    onClick = { viewModel.onUpdateDailyGoal(state.dailyGoalSessions + 1) },
                                    enabled = state.dailyGoalSessions < 10
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }

            // Local JSON Backup & Restore
            item {
                val importLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        val raw = runCatching {
                            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        }.getOrNull()
                        if (!raw.isNullOrBlank()) {
                            viewModel.importBackupJson(raw) { profilesAdded, sessionsAdded ->
                                val msg = if (profilesAdded < 0) {
                                    context.getString(R.string.backup_import_error)
                                } else {
                                    context.getString(R.string.backup_import_success_fmt, profilesAdded, sessionsAdded)
                                }
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        }
                    }
                }

                SettingsCard(title = stringResource(R.string.section_backup)) {
                    Text(
                        text = stringResource(R.string.backup_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                viewModel.exportBackupJson { file ->
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(intent, context.getString(R.string.btn_backup_export))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.btn_backup_export))
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.btn_backup_import))
                        }
                    }
                }
            }

            // About & Disclaimer
            item {
                SettingsCard(title = stringResource(R.string.section_about)) {
                    OutlinedButton(
                        onClick = { viewModel.replayOnboarding() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.btn_replay_onboarding))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_version_fmt, "1.0"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.disclaimer_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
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
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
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

@Composable
private fun ProfileEditorDialog(
    title: String,
    initialName: String,
    initialAge: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, age: String?) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var age by remember { mutableStateOf(initialAge) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it },
                    label = { Text(stringResource(R.string.profile_age_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, age.ifBlank { null }) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
