package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.SaveSerializer
import com.example.data.model.PlayerSaveData
import java.util.concurrent.TimeUnit

class DailyAndEventReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsManager = PreferencesManager(applicationContext)
        val prefs = prefsManager.getSnapshot()
        if (!prefs.notifyDailyEvents) return Result.success()

        val db = AppDatabase.getInstance(applicationContext)
        val activeSlot = db.saveSlotDao().getActiveSave()
        val save = if (activeSlot != null) {
            SaveSerializer.fromJson(activeSlot.saveJson, activeSlot.profileId)
        } else {
            PlayerSaveData()
        }

        val status = DailyEventTracker.evaluate(save)

        // 1. Seasonal Event spotlight notification (once per event)
        if (status.xmasEventActive && prefs.lastNotifiedEventId != "xmas_2026_elsa_beiruta") {
            NotificationHelper.showEventNotification(
                context = applicationContext,
                title = "🎄 218FS 2026 聖誕限定活動進行中！",
                body = "「你有大冰：搶奪 Elsa 的貝貝貝如塔」現正開放！每日雪特上限 80，快來挑戰暴走雪橇王領取 50 奶鼠與限定稱號！",
                openTab = "hub"
            )
            prefsManager.setLastNotifiedEventId("xmas_2026_elsa_beiruta")
        }

        // 2. Daily reset pre-reminder (once per Taipei day when hour >= configured reminder hour)
        if (status.taipeiHour >= prefs.dailyReminderHour &&
            prefs.lastDailyReminderDate != status.taipeiDate &&
            status.hasPendingDailyOrEventWork
        ) {
            val (title, body) = DailyEventTracker.buildReminderContent(status)
            NotificationHelper.showEventNotification(
                context = applicationContext,
                title = title,
                body = body,
                openTab = "hub"
            )
            prefsManager.setLastDailyReminderDate(status.taipeiDate)
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "daily_and_event_reminder_218fs"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyAndEventReminderWorker>(1, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
