package com.example.ran_training.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ran_training.data.preset.BuiltInStimulusPresets
import com.example.ran_training.domain.analytics.AnalyticsAggregator
import com.example.ran_training.domain.analytics.SessionMetricsCalculator
import com.example.ran_training.domain.generator.DefaultMatrixGenerator
import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.CustomStimulusSet
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusColor
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.model.UserPreferences
import com.example.ran_training.domain.repository.AudioRecorder
import com.example.ran_training.domain.repository.PreferencesRepository
import com.example.ran_training.domain.repository.SessionRepository
import com.example.ran_training.domain.repository.StimulusPresetRepository
import com.example.ran_training.domain.timer.SessionTimer
import com.example.ran_training.domain.timer.TimeProvider
import com.example.ran_training.domain.usecase.CalculateSessionAnalyticsUseCase
import com.example.ran_training.domain.usecase.GenerateMatrixUseCase
import com.example.ran_training.domain.usecase.GetHistoryUseCase
import com.example.ran_training.domain.usecase.SaveSessionUseCase
import com.example.ran_training.ui.navigation.SessionLaunchCoordinator
import com.example.ran_training.ui.navigation.SessionLaunchRequest
import com.example.ran_training.ui.session.SessionPhase
import com.example.ran_training.ui.session.SessionScreen
import com.example.ran_training.ui.session.SessionViewModel
import com.example.ran_training.ui.settings.UiPreferencesStore
import com.example.ran_training.ui.summary.SummaryScreen
import com.example.ran_training.ui.summary.SummaryViewModel
import com.example.ran_training.ui.theme.RANtrainingTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RanTrainerUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun trainingSession_startRefreshCountersAndFinishToSummaryFlow() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fakeSessionRepo = InMemorySessionRepository()
        val fakePrefsRepo = InMemoryPreferencesRepository()
        val fakePresetRepo = FakePresetRepository()
        val fakeTimeProvider = FakeTimeProvider(initialElapsedMs = 1_000L)
        val metricsCalculator = SessionMetricsCalculator()
        val launchCoordinator = SessionLaunchCoordinator().apply {
            setRequest(
                SessionLaunchRequest(
                    config = MatrixConfig(
                        category = StimulusCategory.LETTERS,
                        trainingMode = TrainingMode.STANDARD_RAN,
                        rows = 3,
                        columns = 5,
                        stimulusSetSize = 5,
                        seed = 42L
                    ),
                    practiceRowEnabled = true,
                    audioRecordingEnabled = false
                )
            )
        }

        val uiPreferencesStore = UiPreferencesStore(context).apply {
            update { it.copy(specialistModeEnabled = true, countdownBeforeStartEnabled = false) }
        }
        val sessionViewModel = SessionViewModel(
            generateMatrixUseCase = GenerateMatrixUseCase(DefaultMatrixGenerator(fakePresetRepo), fakePresetRepo),
            saveSessionUseCase = SaveSessionUseCase(fakeSessionRepo, metricsCalculator),
            sessionRepository = fakeSessionRepo,
            preferencesRepository = fakePrefsRepo,
            presetRepository = fakePresetRepo,
            sessionTimer = SessionTimer(fakeTimeProvider),
            audioRecorder = NoOpAudioRecorder(),
            uiPreferencesStore = uiPreferencesStore,
            launchCoordinator = launchCoordinator
        )

        var completedSessionId by mutableStateOf<Long?>(null)

        composeTestRule.setContent {
            RANtrainingTheme {
                val summaryId = completedSessionId
                if (summaryId == null) {
                    SessionScreen(
                        onNavigateBack = {},
                        onNavigateToSummary = { id -> completedSessionId = id },
                        viewModel = sessionViewModel
                    )
                } else {
                    val summaryViewModel = SummaryViewModel(
                        sessionId = summaryId,
                        getHistoryUseCase = GetHistoryUseCase(fakeSessionRepo),
                        analyticsUseCase = CalculateSessionAnalyticsUseCase(
                            sessionRepository = fakeSessionRepo,
                            analyticsAggregator = AnalyticsAggregator(),
                            metricsCalculator = metricsCalculator
                        ),
                        launchCoordinator = launchCoordinator
                    )
                    SummaryScreen(
                        sessionId = summaryId,
                        onRepeatSameMatrix = {},
                        onNewMatrix = {},
                        onGoHome = {},
                        viewModel = summaryViewModel
                    )
                }
            }
        }

        // 1. Pre-start Practice state is visible
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            sessionViewModel.uiState.value.matrix != null
        }
        composeTestRule.onNodeWithTag(UiTestTags.PracticeRowBanner).assertIsDisplayed()
        composeTestRule.onNodeWithTag(UiTestTags.StartTestBtn).assertIsDisplayed()

        // 2. Clicking Refresh BEFORE start refreshes immediately without confirmation dialog
        composeTestRule.onNodeWithTag(UiTestTags.RefreshBtn).performClick()
        composeTestRule.onNodeWithTag(UiTestTags.ConfirmRefreshBtn).assertDoesNotExist()
        composeTestRule.onNodeWithTag(UiTestTags.StartTestBtn).assertIsDisplayed()

        // 3. Start the training session -> transitions to RUNNING
        composeTestRule.onNodeWithTag(UiTestTags.StartTestBtn).performClick()
        composeTestRule.onNodeWithTag(UiTestTags.PracticeRowBanner).assertDoesNotExist()
        composeTestRule.onNodeWithTag(UiTestTags.TimerText).assertIsDisplayed()
        composeTestRule.onNodeWithTag(UiTestTags.FinishBtn).assertIsDisplayed()
        assertEquals(SessionPhase.RUNNING, sessionViewModel.uiState.value.phase)

        // 4. Clicking Refresh WHILE running shows confirmation dialog; confirming resets session
        composeTestRule.onNodeWithTag(UiTestTags.RefreshBtn).performClick()
        composeTestRule.onNodeWithTag(UiTestTags.ConfirmRefreshBtn).assertIsDisplayed()
        composeTestRule.onNodeWithTag(UiTestTags.ConfirmRefreshBtn).performClick()
        composeTestRule.onNodeWithTag(UiTestTags.StartTestBtn).assertIsDisplayed()

        // 5. Start again, advance fake timer, increment Error and Self-Correction counters
        composeTestRule.onNodeWithTag(UiTestTags.StartTestBtn).performClick()
        fakeTimeProvider.advanceBy(10_000L) // 10.0s for 15 items -> 1.50 items/sec

        composeTestRule.onNodeWithTag(UiTestTags.ErrorBtn).performClick()
        composeTestRule.onNodeWithTag(UiTestTags.ErrorBtn).performClick()
        composeTestRule.onNodeWithTag(UiTestTags.SelfCorrectionBtn).performClick()

        composeTestRule.onNodeWithTag(UiTestTags.ErrorCountText, useUnmergedTree = true)
            .assertTextContains("(2)", substring = true)
        composeTestRule.onNodeWithTag(UiTestTags.SelfCorrectionCountText, useUnmergedTree = true)
            .assertTextContains("(1)", substring = true)

        // 6. Finish the session -> navigates to Summary screen showing time, speed, and errors
        composeTestRule.onNodeWithTag(UiTestTags.FinishBtn).performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            completedSessionId != null
        }
        assertNotNull(completedSessionId)

        composeTestRule.onNodeWithTag(UiTestTags.SummaryRoot).assertIsDisplayed()
        composeTestRule.onNodeWithText("00:10.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("1.50", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2").assertIsDisplayed()
        composeTestRule.onNodeWithTag(UiTestTags.RepeatSameMatrixBtn).assertIsDisplayed()

        // Verify persisted metrics shown on Summary screen (10.0s = "00:10.0", 2 errors)
        val saved = fakeSessionRepo.latestSaved()
        assertNotNull(saved)
        assertEquals(2, saved?.errorCount)
        assertEquals(1, saved?.selfCorrectionCount)
        assertEquals(10_000L, saved?.durationMs)
    }

    private class FakeTimeProvider(initialElapsedMs: Long = 0L) : TimeProvider {
        private var elapsedMs: Long = initialElapsedMs
        private var wallMs: Long = 1_700_000_000_000L

        fun advanceBy(deltaMs: Long) {
            elapsedMs += deltaMs
            wallMs += deltaMs
        }

        override fun elapsedRealtimeMs(): Long = elapsedMs
        override fun currentTimeMillis(): Long = wallMs
    }

    private class InMemorySessionRepository : SessionRepository {
        private val sessions = MutableStateFlow<List<SessionRecord>>(emptyList())
        private var nextId = 1L

        fun latestSaved(): SessionRecord? = sessions.value.lastOrNull()

        override fun observeSessions(filter: SessionFilter): Flow<List<SessionRecord>> =
            sessions.map { list ->
                list.filter { s ->
                    (filter.profileId == null || s.profileId == filter.profileId) &&
                        (filter.category == null || s.category == filter.category) &&
                        (filter.trainingMode == null || s.trainingMode == filter.trainingMode)
                }
            }

        override fun observeRecentSessions(profileId: Long, limit: Int): Flow<List<SessionRecord>> =
            sessions.map { it.filter { s -> s.profileId == profileId }.takeLast(limit).reversed() }

        override suspend fun getSessionById(sessionId: Long): SessionRecord? =
            sessions.value.firstOrNull { it.id == sessionId }

        override suspend fun saveSession(session: SessionRecord): Long {
            val id = nextId++
            sessions.value = sessions.value + session.copy(id = id)
            return id
        }

        override suspend fun updateSessionNotes(sessionId: Long, notes: String) {
            sessions.value = sessions.value.map {
                if (it.id == sessionId) it.copy(notes = notes) else it
            }
        }

        override suspend fun deleteSession(sessionId: Long) {
            sessions.value = sessions.value.filterNot { it.id == sessionId }
        }

        override suspend fun deleteSessionsForProfile(profileId: Long) {
            sessions.value = sessions.value.filterNot { it.profileId == profileId }
        }

        override suspend fun getPersonalBest(
            profileId: Long,
            category: StimulusCategory,
            trainingMode: TrainingMode,
            totalItems: Int
        ): SessionRecord? = sessions.value
            .filter {
                it.profileId == profileId &&
                    it.category == category &&
                    it.trainingMode == trainingMode &&
                    it.totalItems == totalItems
            }
            .maxByOrNull { it.itemsPerSecond }

        override suspend fun getSessionsForExport(filter: SessionFilter): List<SessionRecord> =
            sessions.value
    }

    private class InMemoryPreferencesRepository : PreferencesRepository {
        private val prefs = MutableStateFlow(UserPreferences(activeProfileId = 1L))
        override fun observePreferences(): Flow<UserPreferences> = prefs
        override suspend fun getPreferences(): UserPreferences = prefs.value
        override suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
            prefs.value = transform(prefs.value)
        }
        override suspend fun setActiveProfileId(profileId: Long) {
            prefs.value = prefs.value.copy(activeProfileId = profileId)
        }
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            prefs.value = prefs.value.copy(onboardingCompleted = completed)
        }
    }

    private class FakePresetRepository : StimulusPresetRepository {
        override fun getLetters(language: StimulusLanguage, setSize: Int): List<StimulusItem.Letter> =
            BuiltInStimulusPresets.lettersFor(language)
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.Letter("letter_$it", it) }

        override fun getDigits(setSize: Int): List<StimulusItem.Digit> =
            BuiltInStimulusPresets.digits
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.Digit("digit_$it", it) }

        override fun getColors(palette: ColorPaletteType, setSize: Int): List<StimulusItem.ColorPatch> =
            BuiltInStimulusPresets.colorsFor(palette)
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.ColorPatch("color_${it.id}", it) }

        override fun getObjects(language: StimulusLanguage, setSize: Int): List<StimulusItem.ObjectIcon> =
            BuiltInStimulusPresets.objects
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.ObjectIcon("object_${it.id}", it) }

        override fun getStroopColors(palette: ColorPaletteType, setSize: Int): List<StimulusColor> =
            BuiltInStimulusPresets.colorsFor(palette).take(setSize.coerceAtLeast(1))

        override fun observeCustomSets(profileId: Long?): Flow<List<CustomStimulusSet>> = flowOf(emptyList())
        override suspend fun getCustomSetById(id: Long): CustomStimulusSet? = null
        override suspend fun saveCustomSet(customSet: CustomStimulusSet): Long = 1L
        override suspend fun deleteCustomSet(id: Long) = Unit
    }

    private class NoOpAudioRecorder : AudioRecorder {
        override fun isRecording(): Boolean = false
        override fun startRecording(outputFileName: String): Result<String> = Result.success("")
        override fun stopRecording(): Result<String?> = Result.success(null)
        override fun cancelRecording() = Unit
        override fun release() = Unit
    }
}
