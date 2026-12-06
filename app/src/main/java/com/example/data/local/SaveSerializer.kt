package com.example.data.local

import com.example.data.model.DailyQuestProgress
import com.example.data.model.GitHubCommitInfo
import com.example.data.model.GitHubSyncState
import com.example.data.model.PlayerProfileCosmetics
import com.example.data.model.PlayerSaveData
import com.example.data.model.XmasEventSave
import org.json.JSONArray
import org.json.JSONObject

object SaveSerializer {

    fun toJson(save: PlayerSaveData, stripSecrets: Boolean = false): String {
        val obj = JSONObject().apply {
            put("profileId", save.profileId)
            if (!stripSecrets) {
                put("profileSecret", save.profileSecret)
            }
            put("nickname", save.nickname)
            put("coins", save.coins)
            put("milkMice", save.milkMice)
            put("starterPityCount", save.starterPityCount)
            put("pityCount", save.pityCount)
            put("bearPityCount", save.bearPityCount)
            put("sanctumPityCount", save.sanctumPityCount)
            put("moonPityCount", save.moonPityCount)
            put("sakuraPityCount", save.sakuraPityCount)
            put("graffitiPityCount", save.graffitiPityCount)
            put("starterFateTargetId", save.starterFateTargetId)
            put("starterFatePoints", save.starterFatePoints)
            put("fateTargetId", save.fateTargetId)
            put("fatePoints", save.fatePoints)
            put("featuredFateTargetId", save.featuredFateTargetId)
            put("featuredFatePoints", save.featuredFatePoints)
            put("sanctumFateTargetId", save.sanctumFateTargetId)
            put("sanctumFatePoints", save.sanctumFatePoints)
            put("moonFateTargetId", save.moonFateTargetId)
            put("moonFatePoints", save.moonFatePoints)
            put("sakuraFateTargetId", save.sakuraFateTargetId)
            put("sakuraFatePoints", save.sakuraFatePoints)
            put("graffitiFateTargetId", save.graffitiFateTargetId)
            put("graffitiFatePoints", save.graffitiFatePoints)
            put("selectedHeroId", save.selectedHeroId)
            put("unlockedHeroes", JSONArray(save.unlockedHeroes))
            put("starterChoiceMade", save.starterChoiceMade)
            put("heroConstellations", mapToJsonInt(save.heroConstellations))
            put("clearedStages", JSONArray(save.clearedStages))
            put("clearedStageChallenges", JSONArray(save.clearedStageChallenges))
            put("towerHighestCleared", save.towerHighestCleared)
            put("ownedGears", mapToJsonInt(save.ownedGears))
            put("gearDuplicates", mapToJsonInt(save.gearDuplicates))
            put("gearFusion", mapToJsonInt(save.gearFusion))
            put("equippedGears", JSONObject().apply {
                put("head", save.equippedHeadGear ?: JSONObject.NULL)
                put("face", save.equippedFaceGear ?: JSONObject.NULL)
                put("back", save.equippedBackGear ?: JSONObject.NULL)
            })
            put("unlockedFrames", JSONArray(save.unlockedFrames))
            put("unlockedCallingCards", JSONArray(save.unlockedCallingCards))
            put("unlockedTitles", JSONArray(save.unlockedTitles))
            put("permanentCollectibles", JSONArray(save.permanentCollectibles))
            put("dailyQuestDate", save.dailyQuestDate)
            put("dailyQuests", JSONArray().apply {
                save.dailyQuests.forEach { q ->
                    put(JSONObject().apply {
                        put("id", q.id)
                        put("progress", q.progress)
                        put("claimed", q.claimed)
                        put("target", q.target)
                    })
                }
            })
            put("redeemedCodes", JSONArray(save.redeemedCodes))
            put("seenEnemies", JSONArray(save.seenEnemies))
            put("bestTime", save.bestTime)
            put("totalKills", save.totalKills)
            put("developerMode", save.developerMode)
            put("playerProfile", JSONObject().apply {
                put("bio", save.playerProfile.bio)
                put("avatarFrameId", save.playerProfile.avatarFrameId)
                put("callingCardId", save.playerProfile.callingCardId)
                put("titleId", save.playerProfile.titleId)
                put("favoriteHeroId", save.playerProfile.favoriteHeroId)
            })
            put("xmasEvent", JSONObject().apply {
                put("eventId", save.xmasEvent.eventId)
                put("snowPoints", save.xmasEvent.snowPoints)
                put("totalEarnedSnow", save.xmasEvent.totalEarnedSnow)
                put("dailyDate", save.xmasEvent.dailyDate)
                put("dailyEarnedSnow", save.xmasEvent.dailyEarnedSnow)
                put("dungeonClearsToday", save.xmasEvent.dungeonClearsToday)
                put("claimedMilestones", JSONArray(save.xmasEvent.claimedMilestones))
                put("supplyBoxOpened", save.xmasEvent.supplyBoxOpened)
                put("questKills", save.xmasEvent.questKills)
                put("questClears", save.xmasEvent.questClears)
                put("questClaimedDate", save.xmasEvent.questClaimedDate)
                put("questClaimedIds", JSONArray(save.xmasEvent.questClaimedIds))
            })
        }
        return obj.toString()
    }

    fun fromJson(rawJson: String, fallbackProfileId: String = "", fallbackSecret: String = ""): PlayerSaveData {
        return runCatching {
            val obj = JSONObject(rawJson)
            val eq = obj.optJSONObject("equippedGears")
            val pp = obj.optJSONObject("playerProfile")
            val xm = obj.optJSONObject("xmas2026Event") ?: obj.optJSONObject("xmasEvent")
            val xmDaily = xm?.optJSONObject("daily")
            val dqArr = obj.optJSONArray("dailyQuests")
            val dailyQuests = buildList {
                if (dqArr != null) {
                    for (i in 0 until dqArr.length()) {
                        val item = dqArr.optJSONObject(i) ?: continue
                        val id = item.optString("id")
                        if (id.isNotBlank()) {
                            add(
                                DailyQuestProgress(
                                    id = id,
                                    progress = item.optInt("progress", 0),
                                    claimed = item.optBoolean("claimed", false),
                                    target = item.optInt("target", 1).coerceAtLeast(1)
                                )
                            )
                        }
                    }
                }
            }
            PlayerSaveData(
                profileId = obj.optString("profileId").ifBlank { fallbackProfileId },
                profileSecret = obj.optString("profileSecret").ifBlank { fallbackSecret },
                nickname = obj.optString("nickname").ifBlank { "218 探險家" },
                coins = obj.optInt("coins", 120).coerceAtLeast(0),
                milkMice = obj.optInt("milkMice", 10).coerceAtLeast(0),
                starterPityCount = obj.optInt("starterPityCount", 0).coerceAtLeast(0),
                pityCount = obj.optInt("pityCount", 0).coerceAtLeast(0),
                bearPityCount = obj.optInt("bearPityCount", 0).coerceAtLeast(0),
                sanctumPityCount = obj.optInt("sanctumPityCount", 0).coerceAtLeast(0),
                moonPityCount = obj.optInt("moonPityCount", 0).coerceAtLeast(0),
                sakuraPityCount = obj.optInt("sakuraPityCount", 0).coerceAtLeast(0),
                graffitiPityCount = obj.optInt("graffitiPityCount", 0).coerceAtLeast(0),
                starterFateTargetId = obj.optString("starterFateTargetId", "pudding"),
                starterFatePoints = obj.optInt("starterFatePoints", 0),
                fateTargetId = obj.optString("fateTargetId", "aooni"),
                fatePoints = obj.optInt("fatePoints", 0),
                featuredFateTargetId = obj.optString("featuredFateTargetId", "bear"),
                featuredFatePoints = obj.optInt("featuredFatePoints", 0),
                sanctumFateTargetId = obj.optString("sanctumFateTargetId", "gloryGod"),
                sanctumFatePoints = obj.optInt("sanctumFatePoints", 0),
                moonFateTargetId = obj.optString("moonFateTargetId", "moonYue"),
                moonFatePoints = obj.optInt("moonFatePoints", 0),
                sakuraFateTargetId = obj.optString("sakuraFateTargetId", "sakuraClock"),
                sakuraFatePoints = obj.optInt("sakuraFatePoints", 0),
                graffitiFateTargetId = obj.optString("graffitiFateTargetId", "xiYuXu"),
                graffitiFatePoints = obj.optInt("graffitiFatePoints", 0),
                selectedHeroId = obj.optString("selectedHeroId", "pudding"),
                unlockedHeroes = jsonToStringList(obj.optJSONArray("unlockedHeroes")),
                starterChoiceMade = obj.optBoolean("starterChoiceMade", false),
                heroConstellations = jsonToIntMap(obj.optJSONObject("heroConstellations")),
                clearedStages = jsonToStringList(obj.optJSONArray("clearedStages")),
                clearedStageChallenges = jsonToStringList(obj.optJSONArray("clearedStageChallenges")),
                towerHighestCleared = obj.optInt("towerHighestCleared", 0).coerceAtLeast(0),
                ownedGears = jsonToIntMap(obj.optJSONObject("ownedGears")),
                gearDuplicates = jsonToIntMap(obj.optJSONObject("gearDuplicates")),
                gearFusion = jsonToIntMap(obj.optJSONObject("gearFusion")),
                equippedHeadGear = eq?.optString("head")?.takeIf { it.isNotBlank() && it != "null" },
                equippedFaceGear = eq?.optString("face")?.takeIf { it.isNotBlank() && it != "null" },
                equippedBackGear = eq?.optString("back")?.takeIf { it.isNotBlank() && it != "null" },
                unlockedFrames = jsonToStringList(obj.optJSONArray("unlockedFrames")).ifEmpty { listOf("default") },
                unlockedCallingCards = jsonToStringList(obj.optJSONArray("unlockedCallingCards")).ifEmpty { listOf("default") },
                unlockedTitles = jsonToStringList(obj.optJSONArray("unlockedTitles")),
                permanentCollectibles = jsonToStringList(obj.optJSONArray("permanentCollectibles")),
                dailyQuestDate = obj.optString("dailyQuestDate", ""),
                dailyQuests = dailyQuests,
                redeemedCodes = jsonToStringList(obj.optJSONArray("redeemedCodes")),
                seenEnemies = jsonToStringList(obj.optJSONArray("seenEnemies")),
                bestTime = obj.optInt("bestTime", 0).coerceAtLeast(0),
                totalKills = obj.optInt("totalKills", 0).coerceAtLeast(0),
                developerMode = obj.optBoolean("developerMode", false),
                playerProfile = PlayerProfileCosmetics(
                    bio = pp?.optString("bio", "") ?: "",
                    avatarFrameId = pp?.optString("avatarFrameId", "default")?.ifBlank { "default" } ?: "default",
                    callingCardId = pp?.optString("callingCardId", "default")?.ifBlank { "default" } ?: "default",
                    titleId = pp?.optString("titleId", "") ?: "",
                    favoriteHeroId = pp?.optString("favoriteHeroId", "pudding")?.ifBlank { "pudding" } ?: "pudding"
                ),
                xmasEvent = run {
                    val totalEarned = xm?.optInt("totalEarned", xm.optInt("totalEarnedSnow", 0)) ?: 0
                    val spent = xm?.optInt("spent", 0) ?: 0
                    val availableSnow = if (xm?.has("snowPoints") == true) {
                        xm.optInt("snowPoints", 0)
                    } else {
                        (totalEarned - spent).coerceAtLeast(0)
                    }
                    val dailyDateStr = xmDaily?.optString("date", "")
                        ?.ifBlank { xm?.optString("dailyDate", "") ?: "" }
                        ?: (xm?.optString("dailyDate", "") ?: "")
                    val dailyEarned = xmDaily?.optInt("dailyEarned", 0)
                        ?: (xm?.optInt("dailyEarnedSnow", 0) ?: 0)
                    val dungeonClears = xmDaily?.optInt("dungeonClears", 0)
                        ?: (xm?.optInt("dungeonClearsToday", 0) ?: 0)
                    val claimedIds = buildList {
                        addAll(jsonToStringList(xm?.optJSONArray("questClaimedIds")))
                        if (xmDaily?.optBoolean("quest1Claimed", false) == true) add("xmas_q_clears")
                        if (xmDaily?.optBoolean("quest2Claimed", false) == true) add("xmas_q_kills")
                    }.distinct()
                    XmasEventSave(
                        eventId = xm?.optString("eventId", "xmas_2026_elsa_beiruta") ?: "xmas_2026_elsa_beiruta",
                        snowPoints = availableSnow,
                        totalEarnedSnow = totalEarned,
                        dailyDate = dailyDateStr,
                        dailyEarnedSnow = dailyEarned,
                        dungeonClearsToday = dungeonClears,
                        claimedMilestones = jsonToStringList(xm?.optJSONArray("claimedMilestones")),
                        supplyBoxOpened = xm?.optInt("supplyBoxCount", xm.optInt("supplyBoxOpened", 0)) ?: 0,
                        questKills = xmDaily?.optInt("quest2Kills", xm?.optInt("questKills", 0) ?: 0) ?: 0,
                        questClears = xmDaily?.optInt("quest1Clears", xm?.optInt("questClears", 0) ?: 0) ?: 0,
                        questClaimedDate = dailyDateStr,
                        questClaimedIds = claimedIds
                    )
                }
            )
        }.getOrElse {
            PlayerSaveData(profileId = fallbackProfileId, profileSecret = fallbackSecret)
        }
    }

    fun commitsToJson(commits: List<GitHubCommitInfo>): String {
        val arr = JSONArray()
        commits.forEach { c ->
            arr.put(JSONObject().apply {
                put("sha", c.sha)
                put("shortSha", c.shortSha)
                put("message", c.message)
                put("author", c.author)
                put("dateIso", c.dateIso)
            })
        }
        return arr.toString()
    }

    fun commitsFromJson(raw: String): List<GitHubCommitInfo> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    GitHubCommitInfo(
                        sha = o.optString("sha"),
                        shortSha = o.optString("shortSha"),
                        message = o.optString("message"),
                        author = o.optString("author"),
                        dateIso = o.optString("dateIso")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun toGitHubSyncState(entity: GitHubSyncEntity?): GitHubSyncState {
        if (entity == null) return GitHubSyncState()
        return GitHubSyncState(
            repoSlug = entity.repoSlug,
            currentSha = entity.currentSha,
            latestCommitMessage = entity.latestCommitMessage,
            latestCommitDate = entity.latestCommitDate,
            latestReleaseTag = entity.latestReleaseTag,
            latestReleaseUrl = entity.latestReleaseUrl,
            syncedWebhookUrl = entity.syncedWebhookUrl,
            syncedStageCount = entity.syncedStageCount,
            syncedHeroCount = entity.syncedHeroCount,
            syncedGearCount = entity.syncedGearCount,
            lastSyncedAt = entity.lastSyncedAt,
            hasUpdateAvailable = false,
            commits = commitsFromJson(entity.commitsJson),
            statusMessage = entity.statusMessage
        )
    }

    private fun mapToJsonInt(map: Map<String, Int>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj
    }

    private fun jsonToIntMap(obj: JSONObject?): Map<String, Int> {
        if (obj == null) return emptyMap()
        val out = linkedMapOf<String, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optInt(k, 0)
        }
        return out
    }

    private fun jsonToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i)
            if (s.isNotBlank() && !out.contains(s)) out.add(s)
        }
        return out
    }
}
