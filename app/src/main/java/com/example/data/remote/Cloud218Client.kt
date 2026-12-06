package com.example.data.remote

import com.example.data.catalog.GameCatalogs
import com.example.data.local.SaveSerializer
import com.example.data.model.ChampionsInfo
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PlayerSaveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class CloudActionResult(
    val ok: Boolean,
    val error: String = "",
    val payload: JSONObject = JSONObject()
)

class Cloud218Client {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val textMediaType = "text/plain; charset=utf-8".toMediaType()

    fun hashSecret(secret: String): String {
        val clean = secret.trim()
        if (clean.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private suspend fun postAction(
        webhookUrl: String,
        action: String,
        body: JSONObject
    ): CloudActionResult = withContext(Dispatchers.IO) {
        val targetUrl = webhookUrl.ifBlank { GameCatalogs.DEFAULT_WEBHOOK_URL }
        runCatching {
            val reqJson = JSONObject(body.toString()).apply {
                put("action", action)
            }
            val request = Request.Builder()
                .url(targetUrl)
                .post(reqJson.toString().toRequestBody(textMediaType))
                .header("Accept", "application/json")
                .build()
            http.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext CloudActionResult(false, "伺服器 HTTP ${resp.code}")
                }
                val parsed = JSONObject(raw)
                val ok = parsed.optBoolean("ok", false)
                CloudActionResult(
                    ok = ok,
                    error = parsed.optString("error", if (ok) "" else "雲端回應失敗"),
                    payload = parsed
                )
            }
        }.getOrElse { e ->
            CloudActionResult(false, e.message ?: "網路連線失敗")
        }
    }

    suspend fun fetchChampions(webhookUrl: String): ChampionsInfo? {
        val res = postAction(webhookUrl, "getChampions", JSONObject())
        if (!res.ok) return null
        return ChampionsInfo(
            timedProfileId = res.payload.optString("timedProfileId", ""),
            timedNickname = res.payload.optString("timedNickname", ""),
            survivalProfileId = res.payload.optString("survivalProfileId", ""),
            survivalNickname = res.payload.optString("survivalNickname", ""),
            fetchedAt = System.currentTimeMillis()
        )
    }

    suspend fun fetchLeaderboard(
        webhookUrl: String,
        mode: String,
        myProfileId: String
    ): Pair<List<LeaderboardEntry>, ChampionsInfo?>? {
        val safeMode = if (mode == "survival") "survival" else "timed"
        val res = postAction(webhookUrl, "listLeaderboard", JSONObject().apply {
            put("mode", safeMode)
        })
        if (!res.ok) return null
        val arr = res.payload.optJSONArray("entries") ?: JSONArray()
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pid = o.optString("profileId", "")
                add(
                    LeaderboardEntry(
                        id = o.optString("id", "${pid}__$safeMode"),
                        profileId = pid,
                        nickname = o.optString("nickname", "無名夥伴"),
                        mode = safeMode,
                        heroId = o.optString("heroId", "pudding"),
                        heroName = o.optString("heroName", "布丁姊姊"),
                        kills = o.optInt("kills", 0),
                        survivalSec = o.optInt("survivalSec", 0),
                        score = o.optDouble("score", 0.0),
                        updatedAt = o.optLong("updatedAt", 0L),
                        isMine = myProfileId.isNotBlank() && pid == myProfileId
                    )
                )
            }
        }
        val champsObj = res.payload.optJSONObject("champions")
        val champs = champsObj?.let {
            ChampionsInfo(
                timedProfileId = it.optString("timedProfileId", ""),
                timedNickname = it.optString("timedNickname", ""),
                survivalProfileId = it.optString("survivalProfileId", ""),
                survivalNickname = it.optString("survivalNickname", ""),
                fetchedAt = System.currentTimeMillis()
            )
        }
        return list to champs
    }

    suspend fun saveProfile(webhookUrl: String, save: PlayerSaveData): CloudActionResult {
        val cleanSaveObj = JSONObject(SaveSerializer.toJson(save, stripSecrets = true))
        val body = JSONObject().apply {
            put("profileId", save.profileId)
            put("nickname", save.nickname)
            put("ownerSecretHash", hashSecret(save.profileSecret))
            put("saveData", cleanSaveObj)
        }
        return postAction(webhookUrl, "saveProfile", body)
    }

    suspend fun bindProfile(webhookUrl: String, save: PlayerSaveData): CloudActionResult {
        val cleanSaveObj = JSONObject(SaveSerializer.toJson(save, stripSecrets = true))
        val body = JSONObject().apply {
            put("profileId", save.profileId)
            put("nickname", save.nickname)
            put("ownerSecretHash", hashSecret(save.profileSecret))
            put("saveData", cleanSaveObj)
        }
        return postAction(webhookUrl, "bindProfile", body)
    }

    suspend fun lookupProfile(
        webhookUrl: String,
        nicknameOrId: String,
        ownerSecret: String
    ): Result<PlayerSaveData> {
        val body = JSONObject().apply {
            if (nicknameOrId.startsWith("p_")) {
                put("profileId", nicknameOrId)
            } else {
                put("nickname", nicknameOrId)
            }
            put("ownerSecretHash", hashSecret(ownerSecret))
        }
        val res = postAction(webhookUrl, "lookupProfile", body)
        if (!res.ok) return Result.failure(IllegalStateException(res.error.ifBlank { "找不到存檔或引繼碼錯誤" }))
        val profileObj = res.payload.optJSONObject("profile") ?: res.payload
        val pid = profileObj.optString("profileId", nicknameOrId)
        val nick = profileObj.optString("nickname", nicknameOrId)
        val saveObj = profileObj.optJSONObject("saveData") ?: JSONObject()
        val parsed = SaveSerializer.fromJson(saveObj.toString(), fallbackProfileId = pid, fallbackSecret = ownerSecret)
            .copy(profileId = pid, nickname = nick.ifBlank { parsedNicknameFallback(saveObj) }, profileSecret = ownerSecret)
        return Result.success(parsed)
    }

    private fun parsedNicknameFallback(saveObj: JSONObject): String =
        saveObj.optString("nickname", "218 探險家").ifBlank { "218 探險家" }

    suspend fun submitEndlessScore(
        webhookUrl: String,
        save: PlayerSaveData,
        mode: String,
        heroId: String,
        heroName: String,
        kills: Int,
        survivalSec: Int,
        score: Double
    ): CloudActionResult {
        val cleanSaveObj = JSONObject(SaveSerializer.toJson(save, stripSecrets = true))
        val body = JSONObject().apply {
            put("profileId", save.profileId)
            put("nickname", save.nickname)
            put("ownerSecretHash", hashSecret(save.profileSecret))
            put("mode", if (mode == "survival") "survival" else "timed")
            put("heroId", heroId)
            put("heroName", heroName)
            put("kills", kills)
            put("survivalSec", survivalSec)
            put("score", score)
            put("saveData", cleanSaveObj)
        }
        return postAction(webhookUrl, "submitScore", body)
    }

    suspend fun deleteLeaderboardEntry(
        webhookUrl: String,
        entryId: String,
        profileId: String,
        ownerSecret: String
    ): CloudActionResult {
        val body = JSONObject().apply {
            put("entryId", entryId)
            put("profileId", profileId)
            put("ownerSecretHash", hashSecret(ownerSecret))
        }
        return postAction(webhookUrl, "deleteScore", body)
    }
}
