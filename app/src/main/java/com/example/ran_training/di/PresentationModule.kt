package com.example.ran_training.di

import com.example.ran_training.data.audio.SpeechRecognitionHelper
import com.example.ran_training.data.audio.VoiceActivityDetector
import com.example.ran_training.ui.history.HistoryViewModel
import com.example.ran_training.ui.home.HomeViewModel
import com.example.ran_training.ui.home.TrainingProgramStore
import com.example.ran_training.ui.navigation.SessionLaunchCoordinator
import com.example.ran_training.ui.session.SessionViewModel
import com.example.ran_training.ui.settings.SessionDetailStore
import com.example.ran_training.ui.settings.SettingsViewModel
import com.example.ran_training.ui.settings.UiPreferencesStore
import com.example.ran_training.ui.summary.SummaryViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin module binding presentation-layer ViewModels, UI preference store, and navigation coordinator.
 */
val presentationModule = module {
    single { UiPreferencesStore(androidContext()) }
    single { SessionDetailStore(androidContext()) }
    single { TrainingProgramStore(androidContext()) }
    single { SessionLaunchCoordinator() }
    factory { VoiceActivityDetector() }
    factory { SpeechRecognitionHelper(androidContext()) }

    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { SessionViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { (sessionId: Long) -> SummaryViewModel(sessionId, get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { HistoryViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get()) }
}
