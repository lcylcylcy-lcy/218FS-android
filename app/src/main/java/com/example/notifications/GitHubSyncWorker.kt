package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.SaveSerializer
import com.example.data.remote.Cloud218Client
import com.example.data.remote.GitHubSyncClient
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GitHubSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val prefs = PreferencesManager(applicationContext)
        val snapshot = prefs.getSnapshot()

        val githubClient = GitHubSyncClient(
            gitHubSyncDao = db.gitHubSyncDao(),
            webBundleManager = com.example.web.WebBundleManager(applicationContext)
        )
        val outcome = githubClient.checkAndSyncFromGitHub(snapshot.lastNotifiedSha.ifBlank { null })

        if (outcome.success && outcome.hasNewCommit) {
            prefs.setLastNotifiedSha(outcome.newCommitSha)
            if (snapshot.notifyGitHubUpdates) {
                NotificationHelper.showGitHubUpdateNotification(
                    applicationContext,
                    outcome.newCommitSha,
                    outcome.newCommitMessage
                )
            }
        }

        // Flush any queued offline saves / endless scores
        val pendingDao = db.pendingSyncDao()
        val pendingList = pendingDao.getAllPending()
        if (pendingList.isNotEmpty()) {
            val cloud = Cloud218Client()
            val webhook = snapshot.webhookUrlOverride
                .ifBlank { outcome.entity.syncedWebhookUrl }
            var flushed = 0
            val activeSave = db.saveSlotDao().getActiveSave()?.let {
                SaveSerializer.fromJson(it.saveJson, it.profileId)
            }

            pendingList.forEach { item ->
                val ok = when (item.action) {
                    "saveProfile" -> {
                        if (activeSave != null) cloud.saveProfile(webhook, activeSave).ok else true
                    }
                    "submitScore" -> {
                        val obj = runCatching { JSONObject(item.payloadJson) }.getOrNull()
                        if (obj != null && activeSave != null) {
                            cloud.submitEndlessScore(
                                webhookUrl = webhook,
                                save = activeSave,
                                mode = obj.optString("mode", "timed"),
                                heroId = obj.optString("heroId", "pudding"),
                                heroName = obj.optString("heroName", "布丁姊姊"),
                                kills = obj.optInt("kills", 0),
                                survivalSec = obj.optInt("survivalSec", 0),
                                score = obj.optDouble("score", 0.0)
                            ).ok
                        } else true
                    }
                    else -> true
                }
                if (ok) {
                    pendingDao.deleteById(item.id)
                    flushed++
                }
            }

            if (flushed > 0 && snapshot.notifyDailyEvents) {
                NotificationHelper.showEventNotification(
                    applicationContext,
                    "離線戰績已自動上傳雲端",
                    "已將離線期間的 $flushed 筆存檔與無盡排位紀錄同步至雲端。",
                    openTab = "hub"
                )
            }
        }

        // Check champion change for leaderboard push notification
        if (snapshot.notifyLeaderboard) {
            val webhook = snapshot.webhookUrlOverride.ifBlank { outcome.entity.syncedWebhookUrl }
            val champs = Cloud218Client().fetchChampions(webhook)
            if (champs != null && champs.timedNickname.isNotBlank()) {
                if (snapshot.lastChampTimed.isNotBlank() &&
                    snapshot.lastChampTimed != champs.timedNickname
                ) {
                    NotificationHelper.showLeaderboardNotification(
                        applicationContext,
                        "無盡計時賽新榜首誕生！",
                        "${champs.timedNickname} 登頂 218FS 限時無雙榜首，快來挑戰！"
                    )
                }
                prefs.setLastChampions(champs.timedNickname, champs.survivalNickname)
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "github_and_cloud_sync_218fs"

        fun schedule(context: Context, intervalMinutes: Int = 60) {
            val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<GitHubSyncWorker>(safeMinutes, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
