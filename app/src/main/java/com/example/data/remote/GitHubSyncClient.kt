package com.example.data.remote

import com.example.data.catalog.GameCatalogs
import com.example.data.catalog.GearsCatalog
import com.example.data.catalog.StagesCatalog
import com.example.data.local.GitHubSyncDao
import com.example.data.local.GitHubSyncEntity
import com.example.data.local.SaveSerializer
import com.example.data.model.GitHubCommitInfo
import com.example.web.WebBundleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GitHubCheckOutcome(
    val success: Boolean,
    val hasNewCommit: Boolean,
    val otaBundleUpdated: Boolean,
    val newCommitSha: String,
    val newCommitMessage: String,
    val entity: GitHubSyncEntity,
    val error: String? = null
)

class GitHubSyncClient(
    private val gitHubSyncDao: GitHubSyncDao,
    private val webBundleManager: WebBundleManager? = null
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun checkAndSyncFromGitHub(
        previousKnownSha: String? = null,
        forceWebSync: Boolean = false
    ): GitHubCheckOutcome =
        withContext(Dispatchers.IO) {
            val existing = gitHubSyncDao.getSyncState() ?: GitHubSyncEntity()
            val baselineSha = previousKnownSha?.takeIf { it.isNotBlank() } ?: existing.currentSha
            runCatching {
                val commitsReq = Request.Builder()
                    .url("https://api.github.com/repos/lcylcylcy-lcy/218FS/commits?per_page=15")
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "218FS-Android")
                    .build()

                val commitsList = mutableListOf<GitHubCommitInfo>()
                http.newCall(commitsReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("GitHub API HTTP ${resp.code}")
                    }
                    val body = resp.body?.string() ?: "[]"
                    val arr = JSONArray(body)
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val sha = item.optString("sha")
                        val commitObj = item.optJSONObject("commit")
                        val msg = commitObj?.optString("message")?.lineSequence()?.firstOrNull().orEmpty()
                        val committer = commitObj?.optJSONObject("committer")
                        val authorName = committer?.optString("name").orEmpty().ifBlank { "lcylcylcy-lcy" }
                        val dateIso = committer?.optString("date").orEmpty()
                        if (sha.isNotBlank()) {
                            commitsList += GitHubCommitInfo(
                                sha = sha,
                                shortSha = sha.take(7),
                                message = msg,
                                author = authorName,
                                dateIso = dateIso
                            )
                        }
                    }
                }

                var releaseTag = existing.latestReleaseTag
                var releaseUrl = "https://github.com/lcylcylcy-lcy/218FS/releases"
                runCatching {
                    val relReq = Request.Builder()
                        .url("https://api.github.com/repos/lcylcylcy-lcy/218FS/releases/latest")
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "218FS-Android")
                        .build()
                    http.newCall(relReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val relObj = JSONObject(resp.body?.string() ?: "{}")
                            releaseTag = relObj.optString("tag_name", "")
                            val html = relObj.optString("html_url", "")
                            if (html.isNotBlank()) releaseUrl = html
                        }
                    }
                }

                val head = commitsList.firstOrNull()
                val newShortSha = head?.shortSha ?: existing.currentSha
                val fullSha = head?.sha ?: newShortSha
                val hasNew = head != null && baselineSha.isNotBlank() &&
                    !head.sha.startsWith(baselineSha) && !baselineSha.startsWith(newShortSha)

                // Sync web bundle from GitHub whenever there's a new commit, OTA sha differs, or forced
                var otaUpdated = false
                if (webBundleManager != null && head != null) {
                    val activeOtaSha = webBundleManager.getActiveOtaSha()
                    val needsBundleSync = forceWebSync || hasNew || (activeOtaSha.isNotBlank() && activeOtaSha != newShortSha) || !webBundleManager.isUsingOtaBundle()
                    if (needsBundleSync) {
                        val otaRes = webBundleManager.syncWebBundleFromGitHub(http, fullSha)
                        otaUpdated = otaRes.updated
                    }
                }

                var syncedWebhook = existing.syncedWebhookUrl
                runCatching {
                    val cfgReq = Request.Builder()
                        .url("https://raw.githubusercontent.com/lcylcylcy-lcy/218FS/$fullSha/public/cloud-config.js")
                        .header("User-Agent", "218FS-Android")
                        .build()
                    http.newCall(cfgReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val text = resp.body?.string().orEmpty()
                            val match = Regex("""https://script\.google\.com/macros/s/[^'"\s]+/exec""").find(text)
                            if (match != null) {
                                syncedWebhook = match.value
                            }
                        }
                    }
                }

                val stageCount = StagesCatalog.defaultStages.size
                val heroCount = GameCatalogs.defaultHeroes.size
                val gearCount = GearsCatalog.defaultGears.size

                val statusMsg = when {
                    otaUpdated -> "已同步 GitHub 最新版本 ($newShortSha)"
                    hasNew -> "偵測到 GitHub 新版本 ($newShortSha)"
                    else -> "已是 GitHub 最新版本 ($newShortSha)"
                }

                val updated = existing.copy(
                    currentSha = newShortSha,
                    latestCommitMessage = head?.message ?: existing.latestCommitMessage,
                    latestCommitDate = head?.dateIso ?: existing.latestCommitDate,
                    latestReleaseTag = releaseTag,
                    latestReleaseUrl = releaseUrl,
                    syncedWebhookUrl = syncedWebhook,
                    syncedStageCount = stageCount,
                    syncedHeroCount = heroCount,
                    syncedGearCount = gearCount,
                    commitsJson = if (commitsList.isNotEmpty()) SaveSerializer.commitsToJson(commitsList) else existing.commitsJson,
                    statusMessage = statusMsg,
                    lastSyncedAt = System.currentTimeMillis()
                )
                gitHubSyncDao.upsert(updated)
                GitHubCheckOutcome(
                    success = true,
                    hasNewCommit = hasNew,
                    otaBundleUpdated = otaUpdated,
                    newCommitSha = newShortSha,
                    newCommitMessage = updated.latestCommitMessage,
                    entity = updated
                )
            }.getOrElse { err ->
                val activeSha = webBundleManager?.getActiveOtaSha()?.ifBlank { existing.currentSha } ?: existing.currentSha
                val offlineState = existing.copy(
                    statusMessage = "無法連線 GitHub · 目前使用版本 ($activeSha)"
                )
                GitHubCheckOutcome(
                    success = false,
                    hasNewCommit = false,
                    otaBundleUpdated = false,
                    newCommitSha = activeSha,
                    newCommitMessage = existing.latestCommitMessage,
                    entity = offlineState,
                    error = err.message
                )
            }
        }
}
