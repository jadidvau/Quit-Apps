package com.example

import android.app.Application
import com.example.data.local.QuitSmokeDatabase
import com.example.data.local.UserPreferences
import com.example.data.remote.GitHubUpdateChecker
import com.example.data.repository.QuitSmokeRepository
import com.example.notifications.ReminderWorker

class AppContainer(app: Application) {
    private val database by lazy { QuitSmokeDatabase.getInstance(app) }
    private val userPreferences by lazy { UserPreferences(app) }
    private val updateChecker by lazy { GitHubUpdateChecker() }

    val repository by lazy {
        QuitSmokeRepository(
            brandDao = database.brandDao(),
            smokeLogDao = database.smokeLogDao(),
            tipBookmarkDao = database.tipBookmarkDao(),
            cravingVictoryDao = database.cravingVictoryDao(),
            userPreferences = userPreferences,
            updateChecker = updateChecker
        )
    }
}

class QuitSmokeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderWorker.ensureChannel(this)
    }
}
