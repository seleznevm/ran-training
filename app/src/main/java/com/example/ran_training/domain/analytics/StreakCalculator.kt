package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StreakInfo
import com.example.ran_training.domain.timer.TimeProvider
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure-Kotlin daily practice streak calculator using calendar days in the learner's timezone.
 */
class StreakCalculator(
    private val timeProvider: TimeProvider
) {

    /**
     * Calculates current streak, longest streak, and today's activity from [sessions].
     *
     * @param sessions Historical sessions for a profile.
     * @param dailyGoalMinutes Optional minimum practice minutes required for a day to count
     *        toward a streak (`0` means any completed session on that day counts).
     * @param nowEpochMs Reference wall-clock epoch ms (defaults to [TimeProvider.currentTimeMillis]).
     * @param zoneId Time zone used to bucket timestamps into calendar dates.
     */
    fun calculate(
        sessions: List<SessionRecord>,
        dailyGoalMinutes: Int = 0,
        nowEpochMs: Long = timeProvider.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): StreakInfo {
        if (sessions.isEmpty()) return StreakInfo()

        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val sessionsByDate = sessions.groupBy { record ->
            Instant.ofEpochMilli(record.timestampEpochMs).atZone(zoneId).toLocalDate()
        }

        val minDurationMs = dailyGoalMinutes.coerceAtLeast(0).toLong() * 60_000L
        val qualifyingDates = sessionsByDate
            .filterValues { daySessions ->
                if (minDurationMs <= 0L) {
                    daySessions.isNotEmpty()
                } else {
                    daySessions.sumOf { it.durationMs.coerceAtLeast(0L) } >= minDurationMs
                }
            }
            .keys
            .filter { !it.isAfter(today) }
            .sorted()

        val sessionsToday = sessionsByDate[today]?.size ?: 0
        val practicedToday = today in qualifyingDates
        val lastSessionEpochMs = sessions.maxOfOrNull { it.timestampEpochMs }

        if (qualifyingDates.isEmpty()) {
            return StreakInfo(
                currentStreakDays = 0,
                longestStreakDays = 0,
                practicedToday = false,
                sessionsToday = sessionsToday,
                lastSessionEpochMs = lastSessionEpochMs
            )
        }

        val qualifyingSet = qualifyingDates.toHashSet()

        // Current streak: anchored at today if practiced today, otherwise yesterday so the
        // learner's active streak remains intact until the end of the current day.
        val anchorDate = when {
            today in qualifyingSet -> today
            today.minusDays(1) in qualifyingSet -> today.minusDays(1)
            else -> null
        }

        var currentStreak = 0
        if (anchorDate != null) {
            var cursor: LocalDate = anchorDate
            while (cursor in qualifyingSet) {
                currentStreak++
                cursor = cursor.minusDays(1)
            }
        }

        // Longest streak across all qualifying dates.
        var longestStreak = 1
        var runLength = 1
        for (i in 1 until qualifyingDates.size) {
            if (qualifyingDates[i] == qualifyingDates[i - 1].plusDays(1)) {
                runLength++
                if (runLength > longestStreak) longestStreak = runLength
            } else {
                runLength = 1
            }
        }

        return StreakInfo(
            currentStreakDays = currentStreak,
            longestStreakDays = maxOf(longestStreak, currentStreak),
            practicedToday = practicedToday,
            sessionsToday = sessionsToday,
            lastSessionEpochMs = lastSessionEpochMs
        )
    }
}
