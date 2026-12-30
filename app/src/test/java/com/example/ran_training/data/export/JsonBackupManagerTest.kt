package com.example.ran_training.data.export

import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class JsonBackupManagerTest {

    @Test
    fun serializeAndDeserialize_roundTripsProfilesAndSessions() {
        val profiles = listOf(
            UserProfile(id = 1L, name = "Анна", avatarColorHex = 0xFF1673B8L, ageGroup = "7–9", isDefault = true, createdAtEpochMs = 1000L)
        )
        val sessions = listOf(
            SessionRecord(
                id = 10L,
                profileId = 1L,
                timestampEpochMs = 2000L,
                category = StimulusCategory.OBJECTS,
                trainingMode = TrainingMode.STANDARD_RAN,
                language = StimulusLanguage.RU,
                rows = 5,
                columns = 10,
                totalItems = 50,
                completedItems = 50,
                durationMs = 24_500L,
                errorCount = 1,
                selfCorrectionCount = 0,
                itemsPerSecond = 2.04,
                avgTimePerItemMs = 490.0,
                accuracyPercent = 98.0,
                matrixSeed = 999L,
                timerMode = TimerMode.STOPWATCH,
                notes = "Отличный темп"
            )
        )

        val json = JsonBackupManager.serializeToJson(profiles, sessions)
        val (restoredProfiles, restoredSessions) = JsonBackupManager.deserializeFromJson(json)

        assertEquals(1, restoredProfiles.size)
        assertEquals("Анна", restoredProfiles[0].name)
        assertEquals(1, restoredSessions.size)
        assertEquals(StimulusCategory.OBJECTS, restoredSessions[0].category)
        assertEquals("Отличный темп", restoredSessions[0].notes)
        assertEquals(999L, restoredSessions[0].matrixSeed)
    }
}
