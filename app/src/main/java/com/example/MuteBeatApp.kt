package com.example

import android.app.Application
import com.example.data.MuteBeatDatabase
import com.example.data.MuteBeatRepository
import com.example.data.PreferencesRepository
import com.example.engine.MuteBeatCoordinator

class AppContainer(application: Application) {
    private val database = MuteBeatDatabase.getInstance(application)
    val preferencesRepository = PreferencesRepository(application)
    val repository = MuteBeatRepository(
        adEventDao = database.adEventDao(),
        detectionRuleDao = database.detectionRuleDao()
    )
    val coordinator = MuteBeatCoordinator(
        context = application,
        repository = repository,
        preferencesRepository = preferencesRepository
    )
}

class MuteBeatApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
