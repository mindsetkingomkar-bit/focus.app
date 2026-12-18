package com.omkar.sankalpfocus

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.omkar.sankalpfocus.data.local.SankalpDatabase
import com.omkar.sankalpfocus.data.local.SettingsDataStore
import com.omkar.sankalpfocus.data.repository.FocusRepository
import com.omkar.sankalpfocus.data.sync.AppsScriptSyncManager
import com.omkar.sankalpfocus.worker.WorkerScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SankalpApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: SankalpDatabase
        private set

    lateinit var settingsDataStore: SettingsDataStore
        private set

    lateinit var syncManager: AppsScriptSyncManager
        private set

    lateinit var repository: FocusRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = SankalpDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        syncManager = AppsScriptSyncManager(database.sankalpDao(), settingsDataStore)
        repository = FocusRepository(database.sankalpDao(), settingsDataStore, syncManager)

        createNotificationChannels()
        WorkerScheduler.scheduleAll(this)

        appScope.launch {
            repository.ensureInitialized()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val timerChannel = NotificationChannel(
                CHANNEL_TIMER_ID,
                "Study Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent lock-screen notification for active study sessions"
                setShowBadge(false)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                "Cabinet & Honesty Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Nightly 9:30 PM Honesty Check-in and rank alerts"
            }
            nm.createNotificationChannel(timerChannel)
            nm.createNotificationChannel(alertsChannel)
        }
    }

    companion object {
        const val CHANNEL_TIMER_ID = "sankalp_study_timer"
        const val CHANNEL_ALERTS_ID = "sankalp_alerts"
    }
}
