package com.example.ran_training

import android.app.Application
import com.example.ran_training.di.dataModule
import com.example.ran_training.di.domainModule
import com.example.ran_training.di.presentationModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class RanTrainerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidLogger(Level.ERROR)
                androidContext(this@RanTrainerApp)
                modules(dataModule, domainModule, presentationModule)
            }
        }
    }
}
