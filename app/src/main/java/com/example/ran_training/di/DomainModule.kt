package com.example.ran_training.di

import com.example.ran_training.domain.analytics.AdaptivePacerCalculator
import com.example.ran_training.domain.analytics.AnalyticsAggregator
import com.example.ran_training.domain.analytics.FatigueAnalyzer
import com.example.ran_training.domain.analytics.SessionMetricsCalculator
import com.example.ran_training.domain.analytics.StreakCalculator
import com.example.ran_training.domain.generator.DefaultMatrixGenerator
import com.example.ran_training.domain.generator.MatrixGenerator
import com.example.ran_training.domain.timer.SessionTimer
import com.example.ran_training.domain.usecase.CalculateSessionAnalyticsUseCase
import com.example.ran_training.domain.usecase.CalculateStreakUseCase
import com.example.ran_training.domain.usecase.ExportSessionsCsvUseCase
import com.example.ran_training.domain.usecase.GenerateMatrixUseCase
import com.example.ran_training.domain.usecase.GetDashboardSummaryUseCase
import com.example.ran_training.domain.usecase.GetHistoryUseCase
import com.example.ran_training.domain.usecase.ManageProfilesUseCase
import com.example.ran_training.domain.usecase.SaveSessionUseCase
import org.koin.dsl.module

/**
 * Koin module binding pure-Kotlin domain services, calculators, timer factory, and use cases.
 */
val domainModule = module {
    single<MatrixGenerator> { DefaultMatrixGenerator(get()) }
    single { SessionMetricsCalculator() }
    single { AnalyticsAggregator() }
    single { StreakCalculator(get()) }
    single { AdaptivePacerCalculator() }
    single { FatigueAnalyzer() }

    factory { SessionTimer(get()) }

    factory { GenerateMatrixUseCase(get(), get()) }
    factory { SaveSessionUseCase(get(), get()) }
    factory { CalculateSessionAnalyticsUseCase(get(), get(), get()) }
    factory { GetHistoryUseCase(get()) }
    factory { CalculateStreakUseCase(get(), get()) }
    factory { GetDashboardSummaryUseCase(get(), get(), get()) }
    factory { ExportSessionsCsvUseCase(get(), get(), get()) }
    factory { ManageProfilesUseCase(get(), get(), get()) }
}
