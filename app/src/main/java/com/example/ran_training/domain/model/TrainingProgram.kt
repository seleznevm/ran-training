package com.example.ran_training.domain.model

import com.example.ran_training.ui.home.SetupModeOption

data class ProgramExercise(
    val titleEn: String,
    val titleRu: String,
    val mode: SetupModeOption,
    val rows: Int,
    val cols: Int
)

data class TrainingProgram(
    val id: String,
    val totalDays: Int,
    val nameEn: String,
    val nameRu: String
) {
    fun exercisesForDay(dayOneBased: Int): List<ProgramExercise> {
        val d = (dayOneBased - 1).coerceAtLeast(0)
        return when (d % 4) {
            0 -> listOf(
                ProgramExercise("Warmup Letters", "Разминка: Буквы", SetupModeOption.CLASSIC_LETTERS, 3, 5),
                ProgramExercise("Classic Digits", "Цифры 5×10", SetupModeOption.CLASSIC_DIGITS, 5, 10),
                ProgramExercise("Objects 1000+", "Предметы 5×10", SetupModeOption.CLASSIC_OBJECTS, 5, 10)
            )
            1 -> listOf(
                ProgramExercise("Warmup Colors", "Разминка: Цвета", SetupModeOption.CLASSIC_COLORS, 3, 5),
                ProgramExercise("RAS-2 Fluency", "Чередование RAS-2", SetupModeOption.RAS_2, 5, 10),
                ProgramExercise("Objects 1000+", "Предметы 5×10", SetupModeOption.CLASSIC_OBJECTS, 5, 10)
            )
            2 -> listOf(
                ProgramExercise("Warmup Digits", "Разминка: Цифры", SetupModeOption.CLASSIC_DIGITS, 3, 5),
                ProgramExercise("Stroop Focus", "Струп 5×8", SetupModeOption.STROOP_WORDS, 5, 8),
                ProgramExercise("RAS-3 Mastery", "Чередование RAS-3", SetupModeOption.RAS_3, 5, 10)
            )
            else -> listOf(
                ProgramExercise("Classic Letters", "Буквы 5×10", SetupModeOption.CLASSIC_LETTERS, 5, 10),
                ProgramExercise("Colored Digits", "Цветные цифры", SetupModeOption.COLORED_DIGITS, 4, 6),
                ProgramExercise("Objects 1000+", "Предметы 5×10", SetupModeOption.CLASSIC_OBJECTS, 5, 10)
            )
        }
    }

    companion object {
        val PLAN_14_DAYS = TrainingProgram(
            id = "plan_14",
            totalDays = 14,
            nameEn = "14-Day Core Fluency",
            nameRu = "14 дней: Базовый темп"
        )
        val PLAN_30_DAYS = TrainingProgram(
            id = "plan_30",
            totalDays = 30,
            nameEn = "30-Day RAN Mastery",
            nameRu = "30 дней: Мастер RAN"
        )
        val ALL = listOf(PLAN_14_DAYS, PLAN_30_DAYS)
    }
}
