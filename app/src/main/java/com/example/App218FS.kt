package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.NetworkMonitor
import com.example.data.repository.GameRepository
import com.example.notifications.DailyAndEventReminderWorker
import com.example.notifications.GitHubSyncWorker
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class App218FS : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var networkMonitor: NetworkMonitor
        private set
    lateinit var gameRepository: GameRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        networkMonitor = NetworkMonitor(this)
        gameRepository = GameRepository(
            context = this,
            db = database,
            prefs = preferencesManager,
            networkMonitor = networkMonitor
        )

        NotificationHelper.ensureChannels(this)
        DailyAndEventReminderWorker.schedule(this)
        applicationScope.launch {
            val prefs = preferencesManager.getSnapshot()
            GitHubSyncWorker.schedule(this@App218FS, prefs.autoSyncIntervalMinutes)
            gameRepository.ensureInitialized()
        }
    }
}
