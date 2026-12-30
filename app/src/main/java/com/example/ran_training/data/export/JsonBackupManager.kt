package com.example.ran_training.data.export

import android.content.Context
import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StroopInstruction
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.model.UserProfile
import com.example.ran_training.domain.repository.ProfileRepository
import com.example.ran_training.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 100% offline JSON backup & restore of all local profiles and training sessions.
 */
class JsonBackupManager(
    private val context: Context?,
    private val profileRepository: ProfileRepository,
    private val sessionRepository: SessionRepository
) {
    data class ImportSummary(
        val importedProfiles: Int,
        val importedSessions: Int
    )

    suspend fun buildBackupJson(): String {
        val profiles = profileRepository.observeProfiles().first()
        val sessions = sessionRepository.getSessionsForExport(SessionFilter())
        return serializeToJson(profiles, sessions)
    }

    suspend fun exportToCacheFile(): File {
        val ctx = requireNotNull(context) { "Android Context required to write backup file" }
        val json = buildBackupJson()
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ran_backup_${System.currentTimeMillis()}.json")
        file.writeText(json, Charsets.UTF_8)
        return file
    }

    suspend fun importFromJson(rawJson: String): ImportSummary {
        val (profiles, sessions) = deserializeFromJson(rawJson)
        val existingProfiles = profileRepository.observeProfiles().first()
        val profileIdMap = mutableMapOf<Long, Long>()
        var createdProfiles = 0

        for (p in profiles) {
            val match = existingProfiles.firstOrNull { it.name.equals(p.name, ignoreCase = true) }
            if (match != null) {
                profileIdMap[p.id] = match.id
            } else {
                val newId = profileRepository.createProfile(p.copy(id = 0L, isDefault = false))
                profileIdMap[p.id] = newId
                createdProfiles++
            }
        }

        val fallbackProfileId = profileRepository.ensureDefaultProfile().id
        val existingSessions = sessionRepository.getSessionsForExport(SessionFilter())
        val existingKeys = existingSessions.map { "${it.profileId}_${it.timestampEpochMs}_${it.matrixSeed}" }.toSet()

        var importedSessions = 0
        for (s in sessions) {
            val targetProfileId = profileIdMap[s.profileId] ?: fallbackProfileId
            val key = "${targetProfileId}_${s.timestampEpochMs}_${s.matrixSeed}"
            if (key !in existingKeys) {
                sessionRepository.saveSession(s.copy(id = 0L, profileId = targetProfileId))
                importedSessions++
            }
        }

        return ImportSummary(
            importedProfiles = createdProfiles,
            importedSessions = importedSessions
        )
    }

    companion object {
        const val SCHEMA_VERSION = 1

        fun serializeToJson(
            profiles: List<UserProfile>,
            sessions: List<SessionRecord>
        ): String {
            val root = JSONObject()
            root.put("schemaVersion", SCHEMA_VERSION)
            root.put("exportedAtEpochMs", System.currentTimeMillis())

            val profilesArr = JSONArray()
            profiles.forEach { p ->
                profilesArr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("avatarColorHex", p.avatarColorHex)
                        put("ageGroup", p.ageGroup ?: JSONObject.NULL)
                        put("isDefault", p.isDefault)
                        put("createdAtEpochMs", p.createdAtEpochMs)
                    }
                )
            }
            root.put("profiles", profilesArr)

            val sessionsArr = JSONArray()
            sessions.forEach { s ->
                sessionsArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("profileId", s.profileId)
                        put("timestampEpochMs", s.timestampEpochMs)
                        put("category", s.category.name)
                        put("trainingMode", s.trainingMode.name)
                        put("language", s.language.name)
                        put("rows", s.rows)
                        put("columns", s.columns)
                        put("totalItems", s.totalItems)
                        put("completedItems", s.completedItems)
                        put("durationMs", s.durationMs)
                        put("errorCount", s.errorCount)
                        put("selfCorrectionCount", s.selfCorrectionCount)
                        put("itemsPerSecond", s.itemsPerSecond)
                        put("avgTimePerItemMs", s.avgTimePerItemMs)
                        put("accuracyPercent", s.accuracyPercent)
                        put("matrixSeed", s.matrixSeed)
                        put("timerMode", s.timerMode.name)
                        put("stroopInstruction", s.stroopInstruction?.name ?: JSONObject.NULL)
                        put("notes", s.notes)
                    }
                )
            }
            root.put("sessions", sessionsArr)
            return root.toString(2)
        }

        fun deserializeFromJson(rawJson: String): Pair<List<UserProfile>, List<SessionRecord>> {
            val root = JSONObject(rawJson)
            val profiles = mutableListOf<UserProfile>()
            val pArr = root.optJSONArray("profiles") ?: JSONArray()
            for (i in 0 until pArr.length()) {
                val obj = pArr.getJSONObject(i)
                profiles.add(
                    UserProfile(
                        id = obj.optLong("id", 0L),
                        name = obj.optString("name", "Learner"),
                        avatarColorHex = obj.optLong("avatarColorHex", 0xFF1673B8L),
                        ageGroup = obj.optString("ageGroup", "").takeIf { it.isNotBlank() && it != "null" },
                        isDefault = obj.optBoolean("isDefault", false),
                        createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                    )
                )
            }

            val sessions = mutableListOf<SessionRecord>()
            val sArr = root.optJSONArray("sessions") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val obj = sArr.getJSONObject(i)
                val stroopStr = obj.optString("stroopInstruction", "")
                val stroop = stroopStr.takeIf { it.isNotBlank() && it != "null" }
                    ?.let { runCatching { StroopInstruction.valueOf(it) }.getOrNull() }
                sessions.add(
                    SessionRecord(
                        id = obj.optLong("id", 0L),
                        profileId = obj.optLong("profileId", 1L),
                        timestampEpochMs = obj.optLong("timestampEpochMs", 0L),
                        category = runCatching { StimulusCategory.valueOf(obj.getString("category")) }
                            .getOrDefault(StimulusCategory.LETTERS),
                        trainingMode = runCatching { TrainingMode.valueOf(obj.getString("trainingMode")) }
                            .getOrDefault(TrainingMode.STANDARD_RAN),
                        language = runCatching { StimulusLanguage.valueOf(obj.getString("language")) }
                            .getOrDefault(StimulusLanguage.EN),
                        rows = obj.optInt("rows", 5),
                        columns = obj.optInt("columns", 10),
                        totalItems = obj.optInt("totalItems", 50),
                        completedItems = obj.optInt("completedItems", 50),
                        durationMs = obj.optLong("durationMs", 1000L),
                        errorCount = obj.optInt("errorCount", 0),
                        selfCorrectionCount = obj.optInt("selfCorrectionCount", 0),
                        itemsPerSecond = obj.optDouble("itemsPerSecond", 0.0),
                        avgTimePerItemMs = obj.optDouble("avgTimePerItemMs", 0.0),
                        accuracyPercent = obj.optDouble("accuracyPercent", 100.0),
                        matrixSeed = obj.optLong("matrixSeed", 0L),
                        timerMode = runCatching { TimerMode.valueOf(obj.getString("timerMode")) }
                            .getOrDefault(TimerMode.STOPWATCH),
                        stroopInstruction = stroop,
                        notes = obj.optString("notes", ""),
                        audioFilePath = null
                    )
                )
            }
            return profiles to sessions
        }
    }
}
