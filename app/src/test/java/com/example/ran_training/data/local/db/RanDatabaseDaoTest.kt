package com.example.ran_training.data.local.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ran_training.data.local.db.dao.CustomStimulusSetDao
import com.example.ran_training.data.local.db.dao.ProfileDao
import com.example.ran_training.data.local.db.dao.SessionDao
import com.example.ran_training.data.local.db.entity.CustomStimulusSetEntity
import com.example.ran_training.data.local.db.entity.ProfileEntity
import com.example.ran_training.data.local.db.entity.SessionEntity
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RanDatabaseDaoTest {

    private lateinit var database: RanDatabase
    private lateinit var profileDao: ProfileDao
    private lateinit var sessionDao: SessionDao
    private lateinit var customSetDao: CustomStimulusSetDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RanDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        profileDao = database.profileDao()
        sessionDao = database.sessionDao()
        customSetDao = database.customStimulusSetDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun profileCrud_andCascadeDeleteOfSessions() = runTest {
        val profileId = profileDao.insert(
            ProfileEntity(
                name = "Alex",
                avatarColorHex = 0xFF336699,
                ageGroup = "7-9",
                notes = "Initial note",
                createdAtEpochMs = 1_000L,
                isDefault = true
            )
        )

        val loaded = profileDao.getById(profileId)
        assertNotNull(loaded)
        assertEquals("Alex", loaded?.name)
        assertTrue(loaded?.isDefault == true)

        // Update profile
        profileDao.update(loaded!!.copy(name = "Alex Updated", notes = "Updated note"))
        val updated = profileDao.getById(profileId)
        assertEquals("Alex Updated", updated?.name)
        assertEquals("Updated note", updated?.notes)

        // Attach sessions to this profile
        val sessionId1 = sessionDao.insert(makeSessionEntity(profileId = profileId, timestamp = 2_000L))
        val sessionId2 = sessionDao.insert(makeSessionEntity(profileId = profileId, timestamp = 3_000L))
        assertEquals(2, sessionDao.getFiltered(profileId = profileId).size)
        assertNotNull(sessionDao.getById(sessionId1))
        assertNotNull(sessionDao.getById(sessionId2))

        // Delete profile -> associated sessions must cascade delete
        profileDao.deleteById(profileId)
        assertNull(profileDao.getById(profileId))
        assertTrue(sessionDao.getFiltered(profileId = profileId).isEmpty())
        assertNull(sessionDao.getById(sessionId1))
        assertNull(sessionDao.getById(sessionId2))
    }

    @Test
    fun sessionDao_filterPersonalBestAndNoteUpdate() = runTest {
        val profile1 = profileDao.insert(
            ProfileEntity(name = "P1", avatarColorHex = 0xFF112233, createdAtEpochMs = 100L)
        )
        val profile2 = profileDao.insert(
            ProfileEntity(name = "P2", avatarColorHex = 0xFF445566, createdAtEpochMs = 200L)
        )

        val s1 = sessionDao.insert(
            makeSessionEntity(
                profileId = profile1,
                timestamp = 1_000L,
                category = StimulusCategory.LETTERS,
                mode = TrainingMode.STANDARD_RAN,
                rows = 5,
                columns = 10,
                durationMs = 25_000L,
                itemsPerSec = 2.0
            )
        )
        val s2 = sessionDao.insert(
            makeSessionEntity(
                profileId = profile1,
                timestamp = 2_000L,
                category = StimulusCategory.LETTERS,
                mode = TrainingMode.STANDARD_RAN,
                rows = 5,
                columns = 10,
                durationMs = 20_000L,
                itemsPerSec = 2.5
            )
        )
        sessionDao.insert(
            makeSessionEntity(
                profileId = profile1,
                timestamp = 3_000L,
                category = StimulusCategory.DIGITS,
                mode = TrainingMode.RAS_ALTERNATING,
                rows = 4,
                columns = 6,
                durationMs = 12_000L,
                itemsPerSec = 2.0
            )
        )
        sessionDao.insert(
            makeSessionEntity(
                profileId = profile2,
                timestamp = 4_000L,
                category = StimulusCategory.LETTERS,
                mode = TrainingMode.STANDARD_RAN,
                rows = 5,
                columns = 10,
                durationMs = 15_000L,
                itemsPerSec = 3.33
            )
        )

        // Filter by profile
        assertEquals(3, sessionDao.getFiltered(profileId = profile1).size)
        assertEquals(1, sessionDao.getFiltered(profileId = profile2).size)

        // Filter by category, mode, rows/cols
        val filteredLetters = sessionDao.getFiltered(
            profileId = profile1,
            category = StimulusCategory.LETTERS,
            trainingMode = TrainingMode.STANDARD_RAN,
            rows = 5,
            columns = 10
        )
        assertEquals(2, filteredLetters.size)
        // Ordered newest first
        assertEquals(s2, filteredLetters[0].id)
        assertEquals(s1, filteredLetters[1].id)

        val filteredDigits = sessionDao.getFiltered(
            profileId = profile1,
            category = StimulusCategory.DIGITS,
            trainingMode = TrainingMode.RAS_ALTERNATING,
            rows = 4,
            columns = 6
        )
        assertEquals(1, filteredDigits.size)

        // Personal best for profile1 in LETTERS / STANDARD_RAN / 50 items is s2 (2.5 items/sec)
        val pb = sessionDao.getPersonalBest(
            profileId = profile1,
            category = StimulusCategory.LETTERS,
            trainingMode = TrainingMode.STANDARD_RAN,
            totalItems = 50
        )
        assertNotNull(pb)
        assertEquals(s2, pb?.id)
        assertEquals(2.5, pb!!.itemsPerSecond, 0.001)

        // Update note
        sessionDao.updateNotes(s1, "Good pacing on rows 1-4")
        assertEquals("Good pacing on rows 1-4", sessionDao.getById(s1)?.notes)
    }

    @Test
    fun customStimulusSetDao_crudOperations() = runTest {
        val profileId = profileDao.insert(
            ProfileEntity(name = "Learner", avatarColorHex = 0xFF778899, createdAtEpochMs = 100L)
        )

        val setId = customSetDao.insert(
            CustomStimulusSetEntity(
                profileId = profileId,
                name = "Hard Letters",
                category = StimulusCategory.LETTERS,
                language = StimulusLanguage.RU,
                itemsSerialized = "Б|П|Д|Т|Г",
                createdAtEpochMs = 5_000L
            )
        )

        val loaded = customSetDao.getById(setId)
        assertNotNull(loaded)
        assertEquals("Hard Letters", loaded?.name)
        assertEquals("Б|П|Д|Т|Г", loaded?.itemsSerialized)

        val observed = customSetDao.observeForProfile(profileId).first()
        assertEquals(1, observed.size)
        assertEquals(setId, observed.first().id)

        // Update
        customSetDao.update(loaded!!.copy(name = "Updated Letters", itemsSerialized = "А|О|У|И|Е"))
        assertEquals("Updated Letters", customSetDao.getById(setId)?.name)
        assertEquals("А|О|У|И|Е", customSetDao.getById(setId)?.itemsSerialized)

        // Delete
        customSetDao.deleteById(setId)
        assertNull(customSetDao.getById(setId))
        assertTrue(customSetDao.observeForProfile(profileId).first().isEmpty())
    }

    private fun makeSessionEntity(
        profileId: Long,
        timestamp: Long,
        category: StimulusCategory = StimulusCategory.LETTERS,
        mode: TrainingMode = TrainingMode.STANDARD_RAN,
        rows: Int = 5,
        columns: Int = 10,
        durationMs: Long = 25_000L,
        itemsPerSec: Double = 2.0
    ): SessionEntity {
        val total = rows * columns
        return SessionEntity(
            profileId = profileId,
            timestampEpochMs = timestamp,
            category = category,
            trainingMode = mode,
            language = StimulusLanguage.EN,
            rows = rows,
            columns = columns,
            totalItems = total,
            completedItems = total,
            durationMs = durationMs,
            errorCount = 1,
            selfCorrectionCount = 0,
            itemsPerSecond = itemsPerSec,
            avgTimePerItemMs = durationMs.toDouble() / total,
            accuracyPercent = 98.0,
            matrixSeed = 42L,
            timerMode = TimerMode.STOPWATCH,
            notes = ""
        )
    }
}
