package com.example.ran_training.ui.home

import android.content.Context
import com.example.ran_training.domain.model.TrainingProgram
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class ProgramProgressState(
    val activeProgramId: String = TrainingProgram.PLAN_14_DAYS.id,
    val completedDays: Int = 0,
    val completedStepsToday: Set<Int> = emptySet(),
    val lastUpdatedDate: String = LocalDate.now().toString()
) {
    val activeProgram: TrainingProgram
        get() = TrainingProgram.ALL.firstOrNull { it.id == activeProgramId } ?: TrainingProgram.PLAN_14_DAYS

    val currentDayOneBased: Int
        get() = (completedDays + 1).coerceAtMost(activeProgram.totalDays)
}

class TrainingProgramStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<ProgramProgressState> = _state.asStateFlow()

    fun selectProgram(programId: String) {
        _state.update { cur ->
            val updated = cur.copy(
                activeProgramId = programId,
                completedDays = 0,
                completedStepsToday = emptySet(),
                lastUpdatedDate = LocalDate.now().toString()
            )
            persist(updated)
            updated
        }
    }

    fun markStepCompleted(stepIndex: Int) {
        val today = LocalDate.now().toString()
        _state.update { cur ->
            val baseSteps = if (cur.lastUpdatedDate == today) cur.completedStepsToday else emptySet()
            val newSteps = baseSteps + stepIndex
            val totalStepsForDay = cur.activeProgram.exercisesForDay(cur.currentDayOneBased).size
            val finishedDayNow = newSteps.size >= totalStepsForDay && baseSteps.size < totalStepsForDay
            val nextCompletedDays = if (finishedDayNow) {
                (cur.completedDays + 1).coerceAtMost(cur.activeProgram.totalDays)
            } else {
                cur.completedDays
            }
            val updated = cur.copy(
                completedDays = nextCompletedDays,
                completedStepsToday = if (finishedDayNow) emptySet() else newSteps,
                lastUpdatedDate = today
            )
            persist(updated)
            updated
        }
    }

    private fun load(): ProgramProgressState {
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_LAST_DATE, today) ?: today
        val rawSteps = if (savedDate == today) prefs.getString(KEY_TODAY_STEPS, "") ?: "" else ""
        val steps = rawSteps.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        return ProgramProgressState(
            activeProgramId = prefs.getString(KEY_PROGRAM_ID, TrainingProgram.PLAN_14_DAYS.id)
                ?: TrainingProgram.PLAN_14_DAYS.id,
            completedDays = prefs.getInt(KEY_COMPLETED_DAYS, 0).coerceAtLeast(0),
            completedStepsToday = steps,
            lastUpdatedDate = today
        )
    }

    private fun persist(value: ProgramProgressState) {
        prefs.edit()
            .putString(KEY_PROGRAM_ID, value.activeProgramId)
            .putInt(KEY_COMPLETED_DAYS, value.completedDays)
            .putString(KEY_TODAY_STEPS, value.completedStepsToday.sorted().joinToString(","))
            .putString(KEY_LAST_DATE, value.lastUpdatedDate)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "ran_training_programs"
        private const val KEY_PROGRAM_ID = "program_id"
        private const val KEY_COMPLETED_DAYS = "completed_days"
        private const val KEY_TODAY_STEPS = "today_steps"
        private const val KEY_LAST_DATE = "last_date"
    }
}
