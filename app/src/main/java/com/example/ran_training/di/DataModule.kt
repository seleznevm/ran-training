package com.example.ran_training.di

import androidx.room.Room
import com.example.ran_training.data.audio.AndroidAudioRecorder
import com.example.ran_training.data.export.CsvExporterImpl
import com.example.ran_training.data.export.JsonBackupManager
import com.example.ran_training.data.export.PdfReportExporter
import com.example.ran_training.data.local.datastore.PreferencesDataStore
import com.example.ran_training.data.local.db.DatabaseMigrations
import com.example.ran_training.data.local.db.RanDatabase
import com.example.ran_training.data.preset.ObjectCatalogLoader
import com.example.ran_training.data.repository.PreferencesRepositoryImpl
import com.example.ran_training.data.repository.ProfileRepositoryImpl
import com.example.ran_training.data.repository.SessionRepositoryImpl
import com.example.ran_training.data.repository.StimulusPresetRepositoryImpl
import com.example.ran_training.data.timer.AndroidTimeProvider
import com.example.ran_training.domain.repository.AudioRecorder
import com.example.ran_training.domain.repository.CsvExporter
import com.example.ran_training.domain.repository.PreferencesRepository
import com.example.ran_training.domain.repository.ProfileRepository
import com.example.ran_training.domain.repository.SessionRepository
import com.example.ran_training.domain.repository.StimulusPresetRepository
import com.example.ran_training.domain.timer.TimeProvider
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dataModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            RanDatabase::class.java,
            RanDatabase.DATABASE_NAME
        )
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()
    }

    single { get<RanDatabase>().profileDao() }
    single { get<RanDatabase>().sessionDao() }
    single { get<RanDatabase>().customStimulusSetDao() }

    single { PreferencesDataStore(androidContext()) }

    single<TimeProvider> { AndroidTimeProvider() }

    single<PreferencesRepository> { PreferencesRepositoryImpl(get()) }
    single<ProfileRepository> { ProfileRepositoryImpl(get(), get()) }
    single<SessionRepository> { SessionRepositoryImpl(get()) }
    single { ObjectCatalogLoader(androidContext()) }
    single<StimulusPresetRepository> { StimulusPresetRepositoryImpl(get(), get()) }

    single<CsvExporter> { CsvExporterImpl(androidContext()) }
    single { PdfReportExporter(androidContext()) }
    single { JsonBackupManager(androidContext(), get(), get()) }
    factory<AudioRecorder> { AndroidAudioRecorder(androidContext()) }
}
