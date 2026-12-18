package com.omkar.sankalpfocus.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.omkar.sankalpfocus.MainActivity
import com.omkar.sankalpfocus.SankalpApplication
import com.omkar.sankalpfocus.domain.DateUtils
import com.omkar.sankalpfocus.service.PermissionHelper
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailyPenaltyWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SankalpApplication
        val repo = app.repository
        val settings = app.settingsDataStore
        repo.ensureInitialized()

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val today = DateUtils.todayDateKey(now)
        val prefs = settings.getSnapshot()

        repo.evaluateMidnightZeroStudyPenalty()

        val isLateNightWindow = (hour == 23 && minute >= 30) || (hour in 0..5)
        if (isLateNightWindow && prefs.lastLateNightPenaltyDateKey != today) {
            val lateNightMins = PermissionHelper.getLateNightUsageMinutes(applicationContext)
            if (lateNightMins > 5) {
                repo.applyPenalty(
                    amount = 2,
                    reason = "Late-Night Phone Penalty (${lateNightMins}m between 11:30 PM - 6:00 AM)"
                )
                settings.setLastLateNightPenaltyDateKey(today)
            }
        }

        val isPastHonestyHour = (hour == 21 && minute >= 30) || hour >= 22
        if (isPastHonestyHour && prefs.lastHonestyCheckDateKey != today) {
            settings.setHonestyCheckState(today, pending = true)
            postHonestyCheckNotification()
        }

        return Result.success()
    }

    private fun postHonestyCheckNotification() {
        val openIntent = PendingIntent.getActivity(
            applicationContext,
            2001,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(
            applicationContext,
            SankalpApplication.CHANNEL_ALERTS_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("9:30 PM Honesty Check-In")
            .setContentText("Did any custom bad habits slip in today? Tap to complete your daily oath check.")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(2001, notification)
    }
}

class DailySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SankalpApplication
        app.repository.ensureInitialized()
        app.repository.backupToDrive()
        return Result.success()
    }
}

object WorkerScheduler {
    private const val PENALTY_WORK_NAME = "sankalp_daily_penalty_monitor"
    private const val SYNC_WORK_NAME = "sankalp_daily_drive_sync"

    fun scheduleAll(context: Context) {
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(
                context.applicationContext,
                androidx.work.Configuration.Builder().build()
            )
        }
        val wm = WorkManager.getInstance(context)

        val penaltyWork = PeriodicWorkRequestBuilder<DailyPenaltyWorker>(
            15, TimeUnit.MINUTES
        ).build()

        wm.enqueueUniquePeriodicWork(
            PENALTY_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            penaltyWork
        )

        val syncConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncWork = PeriodicWorkRequestBuilder<DailySyncWorker>(
            24, TimeUnit.HOURS
        )
            .setConstraints(syncConstraints)
            .build()

        wm.enqueueUniquePeriodicWork(
            SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            syncWork
        )
    }
}
