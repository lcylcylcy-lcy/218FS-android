package com.example.data.repository

import android.content.Context
import com.example.data.catalog.GameCatalogs
import com.example.data.catalog.GearsCatalog
import com.example.data.catalog.StagesCatalog
import com.example.data.local.AppDatabase
import com.example.data.local.GitHubSyncEntity
import com.example.data.local.LeaderboardCacheEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SaveSerializer
import com.example.data.local.SaveSlotEntity
import com.example.data.model.ChampionsInfo
import com.example.data.model.DailyQuestProgress
import com.example.data.model.GachaPoolDef
import com.example.data.model.GachaRollResult
import com.example.data.model.GearBonuses
import com.example.data.model.GearDef
import com.example.data.model.GitHubSyncState
import com.example.data.model.HeroDef
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PlayerSaveData
import com.example.data.remote.Cloud218Client
import com.example.data.remote.GitHubCheckOutcome
import com.example.data.remote.GitHubSyncClient
import com.example.data.remote.NetworkMonitor
import com.example.notifications.NotificationHelper
import com.example.web.WebBundleManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

class GameRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: PreferencesManager,
    private val networkMonitor: NetworkMonitor
) {
    private val saveSlotDao = db.saveSlotDao()
    private val leaderboardDao = db.leaderboardDao()
    private val pendingSyncDao = db.pendingSyncDao()
    private val gitHubSyncDao = db.gitHubSyncDao()

    val webBundleManager = WebBundleManager(context)
    private val cloudClient = Cloud218Client()
    private val gitHubClient = GitHubSyncClient(gitHubSyncDao, webBundleManager)

    private val _champions = MutableStateFlow(ChampionsInfo())
    val champions: StateFlow<ChampionsInfo> = _champions.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    val pendingSyncCount: Flow<Int> = pendingSyncDao.observePendingCount()

    val activeSaveFlow: Flow<PlayerSaveData> = saveSlotDao.observeActiveSave().map { slot ->
        if (slot == null) createDefaultSave()
        else ensureDailyFresh(SaveSerializer.fromJson(slot.saveJson, slot.profileId))
    }

    val allLocalSlotsFlow: Flow<List<SaveSlotEntity>> = saveSlotDao.observeAllSlots()

    val gitHubSyncFlow: Flow<GitHubSyncState> = gitHubSyncDao.observeSyncState().map { entity ->
        SaveSerializer.toGitHubSyncState(entity)
    }

    fun observeLeaderboard(mode: String, myProfileId: String): Flow<List<LeaderboardEntry>> =
        leaderboardDao.observeByMode(mode).map { rows ->
            rows.map { r ->
                LeaderboardEntry(
                    id = r.id,
                    profileId = r.profileId,
                    nickname = r.nickname,
                    mode = r.mode,
                    heroId = r.heroId,
                    heroName = r.heroName,
                    kills = r.kills,
                    survivalSec = r.survivalSec,
                    score = r.score,
                    updatedAt = r.updatedAt,
                    isMine = myProfileId.isNotBlank() && r.profileId == myProfileId
                )
            }
        }

    suspend fun ensureInitialized() {
        val current = saveSlotDao.getActiveSave()
        if (current == null) {
            val fresh = ensureDailyFresh(createDefaultSave())
            persistLocalSave(fresh, queueCloud = false)
        }
        val gh = gitHubSyncDao.getSyncState()
        if (gh == null) {
            gitHubSyncDao.upsert(GitHubSyncEntity())
        }
        if (networkMonitor.checkCurrentlyOnline()) {
            flushPendingSync()
        }
    }

    private fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Taipei")
        return sdf.format(Date())
    }

    private fun createDefaultSave(): PlayerSaveData {
        val pid = "p_${System.currentTimeMillis().toString(36)}_${UUID.randomUUID().toString().take(6)}"
        val secret = UUID.randomUUID().toString().replace("-", "").take(10)
        return PlayerSaveData(
            profileId = pid,
            profileSecret = secret,
            nickname = "218 探險家",
            coins = 200,
            milkMice = 15,
            unlockedHeroes = emptyList(),
            selectedHeroId = "pudding",
            dailyQuestDate = todayDateKey(),
            dailyQuests = rollDailyQuests(),
            xmasEvent = com.example.data.model.XmasEventSave(dailyDate = todayDateKey(), questClaimedDate = todayDateKey())
        )
    }

    private fun rollDailyQuests(): List<DailyQuestProgress> =
        GameCatalogs.dailyQuestPool.shuffled().take(3).map { DailyQuestProgress(it.id, 0, false) }

    private fun ensureDailyFresh(save: PlayerSaveData): PlayerSaveData {
        val today = todayDateKey()
        var next = save
        if (next.dailyQuestDate != today || next.dailyQuests.isEmpty()) {
            next = next.copy(
                dailyQuestDate = today,
                dailyQuests = rollDailyQuests()
            )
        }
        if (next.xmasEvent.dailyDate != today) {
            next = next.copy(
                xmasEvent = next.xmasEvent.copy(
                    dailyDate = today,
                    dailyEarnedSnow = 0,
                    dungeonClearsToday = 0,
                    questKills = 0,
                    questClears = 0,
                    questClaimedDate = today,
                    questClaimedIds = emptyList()
                )
            )
        }
        return next
    }

    suspend fun getCurrentSave(): PlayerSaveData {
        val slot = saveSlotDao.getActiveSave()
        return if (slot == null) {
            createDefaultSave().also { persistLocalSave(it, queueCloud = false) }
        } else {
            ensureDailyFresh(SaveSerializer.fromJson(slot.saveJson, slot.profileId))
        }
    }

    suspend fun updateSave(queueCloud: Boolean = true, transform: (PlayerSaveData) -> PlayerSaveData): PlayerSaveData {
        val current = getCurrentSave()
        val updated = ensureDailyFresh(transform(current))
        persistLocalSave(updated, queueCloud)
        return updated
    }

    private suspend fun persistLocalSave(save: PlayerSaveData, queueCloud: Boolean) {
        saveSlotDao.clearActiveFlags()
        saveSlotDao.upsert(
            SaveSlotEntity(
                profileId = save.profileId,
                nickname = save.nickname,
                saveJson = SaveSerializer.toJson(save),
                isActive = true,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (queueCloud) {
            if (networkMonitor.checkCurrentlyOnline()) {
                val webhook = resolveWebhookUrl()
                val res = cloudClient.saveProfile(webhook, save)
                if (!res.ok) {
                    enqueuePending("saveProfile", "{}")
                }
            } else {
                enqueuePending("saveProfile", "{}")
            }
        }
    }

    private suspend fun enqueuePending(action: String, payloadJson: String) {
        pendingSyncDao.enqueue(
            PendingSyncEntity(
                action = action,
                payloadJson = payloadJson,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun resolveWebhookUrl(): String {
        val p = prefs.getSnapshot()
        if (p.webhookUrlOverride.isNotBlank()) return p.webhookUrlOverride
        val gh = gitHubSyncDao.getSyncState()
        return gh?.syncedWebhookUrl?.takeIf { it.isNotBlank() } ?: GameCatalogs.DEFAULT_WEBHOOK_URL
    }

    suspend fun checkGitHubUpdates(
        triggerNotificationIfNew: Boolean = true,
        forceWebSync: Boolean = false
    ): GitHubCheckOutcome {
        val snap = prefs.getSnapshot()
        val outcome = gitHubClient.checkAndSyncFromGitHub(
            previousKnownSha = snap.lastNotifiedSha.ifBlank { null },
            forceWebSync = forceWebSync
        )
        if (outcome.success && outcome.hasNewCommit) {
            prefs.setLastNotifiedSha(outcome.newCommitSha)
            if (triggerNotificationIfNew && snap.notifyGitHubUpdates) {
                NotificationHelper.showGitHubUpdateNotification(
                    context,
                    outcome.newCommitSha,
                    outcome.newCommitMessage
                )
            }
        }
        com.example.widget.Widget218FSProvider.requestUpdate(context)
        return outcome
    }

    suspend fun syncWebSaveSnapshot(rawJson: String) {
        val parsed = runCatching { SaveSerializer.fromJson(rawJson, "") }.getOrNull() ?: return
        persistLocalSave(parsed, queueCloud = false)
        com.example.widget.Widget218FSProvider.requestUpdate(context)
    }

    suspend fun flushPendingSync(): Int {
        if (!networkMonitor.checkCurrentlyOnline()) return 0
        val pending = pendingSyncDao.getAllPending()
        if (pending.isEmpty()) return 0
        val webhook = resolveWebhookUrl()
        val activeSave = getCurrentSave()
        var synced = 0
        pending.forEach { item ->
            val ok = when (item.action) {
                "saveProfile" -> cloudClient.saveProfile(webhook, activeSave).ok
                "submitScore" -> {
                    val o = runCatching { JSONObject(item.payloadJson) }.getOrNull()
                    if (o != null) {
                        cloudClient.submitEndlessScore(
                            webhookUrl = webhook,
                            save = activeSave,
                            mode = o.optString("mode", "timed"),
                            heroId = o.optString("heroId", "pudding"),
                            heroName = o.optString("heroName", "布丁姊姊"),
                            kills = o.optInt("kills", 0),
                            survivalSec = o.optInt("survivalSec", 0),
                            score = o.optDouble("score", 0.0)
                        ).ok
                    } else true
                }
                else -> true
            }
            if (ok) {
                pendingSyncDao.deleteById(item.id)
                synced++
            }
        }
        return synced
    }

    // --- Hero Unlock / Starter Choice / Constellation ---
    fun isHeroUnlocked(save: PlayerSaveData, heroId: String): Boolean {
        if (save.developerMode) return true
        return heroId in save.unlockedHeroes
    }

    suspend fun claimStarterHero(heroId: String): PlayerSaveData = updateSave { save ->
        if (save.starterChoiceMade || heroId !in listOf("pudding", "bigSteelGate")) return@updateSave save
        val unlocked = (save.unlockedHeroes + heroId).distinct()
        save.copy(
            unlockedHeroes = unlocked,
            starterChoiceMade = true,
            selectedHeroId = heroId
        )
    }

    suspend fun freeUnlockPudding(): PlayerSaveData = updateSave { save ->
        if ("pudding" in save.unlockedHeroes) return@updateSave save
        save.copy(
            unlockedHeroes = (save.unlockedHeroes + "pudding").distinct(),
            selectedHeroId = "pudding"
        )
    }

    suspend fun selectHero(heroId: String): PlayerSaveData = updateSave(queueCloud = false) { save ->
        save.copy(selectedHeroId = heroId)
    }

    // --- Gacha Logic ---
    fun isGachaPoolUnlocked(save: PlayerSaveData, pool: GachaPoolDef): Boolean {
        if (save.developerMode || pool.unlockStage == null) return true
        return pool.unlockStage in save.clearedStages
    }

    fun getPoolPity(save: PlayerSaveData, poolId: String): Int = when (poolId) {
        "starter" -> save.starterPityCount
        "star" -> save.pityCount
        "bear" -> save.bearPityCount
        "sanctum" -> save.sanctumPityCount
        "moonlight" -> save.moonPityCount
        "sakuraCourt" -> save.sakuraPityCount
        "graffitiRock" -> save.graffitiPityCount
        else -> save.pityCount
    }

    fun getPoolFateTarget(save: PlayerSaveData, poolId: String): String = when (poolId) {
        "starter" -> save.starterFateTargetId
        "star" -> save.fateTargetId
        "bear" -> save.featuredFateTargetId
        "sanctum" -> save.sanctumFateTargetId
        "moonlight" -> save.moonFateTargetId
        "sakuraCourt" -> save.sakuraFateTargetId
        "graffitiRock" -> save.graffitiFateTargetId
        else -> "pudding"
    }

    fun getPoolFatePoints(save: PlayerSaveData, poolId: String): Int = when (poolId) {
        "starter" -> save.starterFatePoints
        "star" -> save.fatePoints
        "bear" -> save.featuredFatePoints
        "sanctum" -> save.sanctumFatePoints
        "moonlight" -> save.moonFatePoints
        "sakuraCourt" -> save.sakuraFatePoints
        "graffitiRock" -> save.graffitiFatePoints
        else -> 0
    }

    suspend fun setPoolFateTarget(poolId: String, heroId: String): PlayerSaveData = updateSave(queueCloud = false) { save ->
        when (poolId) {
            "starter" -> save.copy(starterFateTargetId = heroId, starterFatePoints = 0)
            "star" -> save.copy(fateTargetId = heroId, fatePoints = 0)
            "bear" -> save.copy(featuredFateTargetId = heroId, featuredFatePoints = 0)
            "sanctum" -> save.copy(sanctumFateTargetId = heroId, sanctumFatePoints = 0)
            "moonlight" -> save.copy(moonFateTargetId = heroId, moonFatePoints = 0)
            "sakuraCourt" -> save.copy(sakuraFateTargetId = heroId, sakuraFatePoints = 0)
            "graffitiRock" -> save.copy(graffitiFateTargetId = heroId, graffitiFatePoints = 0)
            else -> save
        }
    }

    suspend fun performGacha(pool: GachaPoolDef, count: Int): Result<List<GachaRollResult>> {
        val current = getCurrentSave()
        if (!isGachaPoolUnlocked(current, pool)) {
            return Result.failure(IllegalStateException("需先通關 ${pool.unlockStage} 才能解鎖此卡池"))
        }
        val cost = count
        if (current.milkMice < cost) {
            return Result.failure(IllegalStateException("奶鼠不足（需要 $cost 隻奶鼠）"))
        }

        var working = current.copy(milkMice = current.milkMice - cost)
        val results = mutableListOf<GachaRollResult>()
        var hasHeroInBatch = false
        var hasSsrGearInBatch = false

        for (i in 0 until count) {
            val guaranteeSRPlus = (count == 10 && i == count - 1 && results.none { it.rarity != "R" })
            val curPity = getPoolPity(working, pool.id) + 1
            working = setPoolPity(working, pool.id, curPity)

            val isHardPity = curPity >= pool.pityLimit
            val softStart = pool.pityLimit - 2
            val softBonus = if (curPity >= softStart) (curPity - (softStart - 1)) * 0.22 else 0.0
            val baseRate = if (curPity < softStart) 0.008 else (0.012 + softBonus)
            val heroRate = if (isHardPity) 1.0 else (baseRate * if (hasHeroInBatch) 0.22 else 1.0).coerceAtMost(1.0)

            if (Random.nextDouble() < heroRate) {
                hasHeroInBatch = true
                working = setPoolPity(working, pool.id, 0)
                val targetId = getPoolFateTarget(working, pool.id)
                    .takeIf { it in pool.heroIds } ?: pool.heroIds.first()
                val others = pool.heroIds.filter { it != targetId }
                val fatePts = getPoolFatePoints(working, pool.id)
                var chosenId = targetId
                var fateNotice = ""
                var nextFatePts = fatePts

                if (others.isNotEmpty()) {
                    if (fatePts >= 1) {
                        chosenId = targetId
                        nextFatePts = 0
                        fateNotice = " · 🎯 定軌值滿必中！"
                    } else if (Random.nextDouble() < 0.5) {
                        chosenId = targetId
                        nextFatePts = 0
                        fateNotice = " · 🎯 命中定軌！"
                    } else {
                        chosenId = others.random()
                        nextFatePts = 1
                        fateNotice = " · 🧭 歪了！定軌值 1/1"
                    }
                }
                working = setPoolFatePoints(working, pool.id, nextFatePts)
                val hero = GameCatalogs.defaultHeroes.firstOrNull { it.id == chosenId } ?: GameCatalogs.defaultHeroes.first()

                if (chosenId !in working.unlockedHeroes) {
                    working = working.copy(unlockedHeroes = (working.unlockedHeroes + chosenId).distinct())
                    results += GachaRollResult(
                        rarity = "UR",
                        kind = "hero",
                        itemId = hero.id,
                        name = hero.name,
                        iconOrUrl = hero.imgUrl,
                        tag = "NEW! UR 夥伴$fateNotice",
                        subText = hero.roleTag
                    )
                } else {
                    val curConst = working.heroConstellations[chosenId] ?: 0
                    if (curConst >= 6) {
                        working = working.copy(coins = working.coins + 350)
                        results += GachaRollResult(
                            rarity = "UR",
                            kind = "heroDup",
                            itemId = hero.id,
                            name = "${hero.name}（命座已滿）",
                            iconOrUrl = hero.imgUrl,
                            tag = "命座 C6 已滿 · +350 金幣$fateNotice",
                            subText = "重複 UR 補償"
                        )
                    } else {
                        val nextConst = curConst + 1
                        val map = working.heroConstellations.toMutableMap()
                        map[chosenId] = nextConst
                        working = working.copy(heroConstellations = map)
                        results += GachaRollResult(
                            rarity = "UR",
                            kind = "heroDup",
                            itemId = hero.id,
                            name = "${hero.name} · 命座突破",
                            iconOrUrl = hero.imgUrl,
                            tag = "命座 C$nextConst/6 · 攻+${nextConst * 4}% 冷卻-${nextConst * 2}%$fateNotice",
                            subText = "永久角色強化已生效"
                        )
                    }
                }
            } else {
                val ssrRate = if (hasSsrGearInBatch) 0.004 else if (guaranteeSRPlus) 0.025 else 0.018
                val srRate = 0.23
                val roll = Random.nextDouble()
                val rarity = when {
                    roll < ssrRate -> { hasSsrGearInBatch = true; "SSR" }
                    guaranteeSRPlus || roll < ssrRate + srRate -> "SR"
                    else -> "R"
                }
                val candidates = GearsCatalog.defaultGears.filter { !it.eventExclusive && it.rarity == rarity }
                val gear = candidates.random()
                val ownedLv = working.ownedGears[gear.id] ?: 0
                val curStar = (working.gearFusion[gear.id] ?: 0).coerceIn(0, 5)
                val tag: String
                if (ownedLv <= 0) {
                    val map = working.ownedGears.toMutableMap()
                    map[gear.id] = 1
                    working = working.copy(ownedGears = map)
                    tag = "NEW! 配飾入手"
                } else if (curStar < 5) {
                    val dupes = working.gearDuplicates.toMutableMap()
                    val nextD = (dupes[gear.id] ?: 0) + 1
                    dupes[gear.id] = nextD
                    working = working.copy(gearDuplicates = dupes)
                    val req = gear.fusionDupeCost(curStar)
                    tag = if (nextD >= req) "材料 +1 ($nextD/$req 可突破!)" else "材料 +1 ($nextD/$req)"
                } else {
                    val comp = when (rarity) { "SSR" -> 600; "SR" -> 280; else -> 120 }
                    working = working.copy(coins = working.coins + comp)
                    tag = "滿星轉換 +$comp 金幣"
                }
                results += GachaRollResult(
                    rarity = rarity,
                    kind = "gear",
                    itemId = gear.id,
                    name = gear.name,
                    iconOrUrl = gear.icon,
                    tag = tag,
                    subText = gear.slotName
                )
            }
        }

        updateSave(queueCloud = true) { working }
        return Result.success(results)
    }

    private fun setPoolPity(save: PlayerSaveData, poolId: String, value: Int): PlayerSaveData = when (poolId) {
        "starter" -> save.copy(starterPityCount = value)
        "star" -> save.copy(pityCount = value)
        "bear" -> save.copy(bearPityCount = value)
        "sanctum" -> save.copy(sanctumPityCount = value)
        "moonlight" -> save.copy(moonPityCount = value)
        "sakuraCourt" -> save.copy(sakuraPityCount = value)
        "graffitiRock" -> save.copy(graffitiPityCount = value)
        else -> save
    }

    private fun setPoolFatePoints(save: PlayerSaveData, poolId: String, value: Int): PlayerSaveData = when (poolId) {
        "starter" -> save.copy(starterFatePoints = value)
        "star" -> save.copy(fatePoints = value)
        "bear" -> save.copy(featuredFatePoints = value)
        "sanctum" -> save.copy(sanctumFatePoints = value)
        "moonlight" -> save.copy(moonFatePoints = value)
        "sakuraCourt" -> save.copy(sakuraFatePoints = value)
        "graffitiRock" -> save.copy(graffitiFatePoints = value)
        else -> save
    }

    // --- Gear Operations ---
    fun calcEquippedGearBonuses(save: PlayerSaveData): GearBonuses {
        var hp = 0
        var atk = 0f
        var spd = 0f
        var pickup = 0
        listOfNotNull(save.equippedHeadGear, save.equippedFaceGear, save.equippedBackGear).forEach { id ->
            val gear = GearsCatalog.defaultGears.firstOrNull { it.id == id } ?: return@forEach
            val lv = save.ownedGears[id] ?: 0
            if (lv <= 0) return@forEach
            val star = (save.gearFusion[id] ?: 0).coerceIn(0, 5)
            val starMult = 1f + star * 0.25f
            hp += (gear.hpBonus * lv * starMult).roundToInt()
            atk += gear.atkBonus * lv * starMult
            spd += gear.spdBonus * lv * starMult
            pickup += (gear.pickupBonus * lv * starMult).roundToInt()
        }
        return GearBonuses(hp, atk, spd, pickup)
    }

    suspend fun toggleEquipGear(gear: GearDef): PlayerSaveData = updateSave { save ->
        if ((save.ownedGears[gear.id] ?: 0) <= 0) return@updateSave save
        when (gear.slot) {
            "head" -> save.copy(equippedHeadGear = if (save.equippedHeadGear == gear.id) null else gear.id)
            "face" -> save.copy(equippedFaceGear = if (save.equippedFaceGear == gear.id) null else gear.id)
            else -> save.copy(equippedBackGear = if (save.equippedBackGear == gear.id) null else gear.id)
        }
    }

    suspend fun autoEquipBestGears(): PlayerSaveData = updateSave { save ->
        fun bestForSlot(slot: String): String? = GearsCatalog.defaultGears
            .filter { it.slot == slot && (save.ownedGears[it.id] ?: 0) > 0 }
            .maxByOrNull { g ->
                val lv = save.ownedGears[g.id] ?: 1
                val star = save.gearFusion[g.id] ?: 0
                val rScore = when (g.rarity) { "SSR" -> 300; "SR" -> 180; else -> 100 }
                rScore + lv * 20 + star * 60
            }?.id

        save.copy(
            equippedHeadGear = bestForSlot("head"),
            equippedFaceGear = bestForSlot("face"),
            equippedBackGear = bestForSlot("back")
        )
    }

    suspend fun upgradeGear(gear: GearDef): Result<PlayerSaveData> {
        val current = getCurrentSave()
        val lv = current.ownedGears[gear.id] ?: 0
        if (lv <= 0) return Result.failure(IllegalStateException("尚未獲得此裝備"))
        if (lv >= gear.maxLevel) return Result.failure(IllegalStateException("已達最高等級"))
        val cost = gear.upgradeCost(lv)
        if (current.coins < cost) return Result.failure(IllegalStateException("金幣不足（需 $cost 金幣）"))
        val next = updateSave { save ->
            val owned = save.ownedGears.toMutableMap()
            owned[gear.id] = lv + 1
            save.copy(coins = save.coins - cost, ownedGears = owned)
        }
        return Result.success(next)
    }

    suspend fun fuseGear(gear: GearDef): Result<PlayerSaveData> {
        val current = getCurrentSave()
        val lv = current.ownedGears[gear.id] ?: 0
        if (lv <= 0) return Result.failure(IllegalStateException("尚未獲得此裝備"))
        val star = (current.gearFusion[gear.id] ?: 0).coerceIn(0, 5)
        if (star >= 5) return Result.failure(IllegalStateException("已達 5★ 滿星突破"))
        val dupeNeed = gear.fusionDupeCost(star)
        val dupeOwned = current.gearDuplicates[gear.id] ?: 0
        if (dupeOwned < dupeNeed) return Result.failure(IllegalStateException("重複材料不足（需要 $dupeNeed 個）"))
        val goldNeed = gear.fusionGoldCost(star)
        if (current.coins < goldNeed) return Result.failure(IllegalStateException("金幣不足（需要 $goldNeed 金幣）"))
        val next = updateSave { save ->
            val dupes = save.gearDuplicates.toMutableMap()
            val stars = save.gearFusion.toMutableMap()
            dupes[gear.id] = dupeOwned - dupeNeed
            stars[gear.id] = star + 1
            save.copy(
                coins = save.coins - goldNeed,
                gearDuplicates = dupes,
                gearFusion = stars
            )
        }
        return Result.success(next)
    }

    // --- Quests & Battle Settlement ---
    suspend fun recordBattleResult(
        stageId: String,
        isTower: Boolean,
        towerFloor: Int,
        endlessMode: String?, // null | "timed" | "survival"
        isXmasDungeon: Boolean,
        victory: Boolean,
        kills: Int,
        survivalSec: Int,
        coinsCollected: Int,
        cratesBroken: Int,
        awakensCount: Int,
        challengeCleared: Boolean,
        heroId: String,
        seenEnemyTypes: Set<String>
    ): Pair<PlayerSaveData, Pair<Int, Int>> {
        var bonusCoins = coinsCollected
        var bonusMice = 0

        val updated = updateSave { save ->
            var next = save
            val newKills = next.totalKills + kills
            val newBestTime = maxOf(next.bestTime, survivalSec)

            val seen = (next.seenEnemies + seenEnemyTypes).distinct()
            val cleared = next.clearedStages.toMutableList()
            val challenges = next.clearedStageChallenges.toMutableList()
            var towerMax = next.towerHighestCleared

            if (isXmasDungeon) {
                val curXmas = next.xmasEvent
                if (victory && curXmas.dungeonClearsToday < 3) {
                    val remainingCap = (80 - curXmas.dailyEarnedSnow).coerceAtLeast(0)
                    val snowGain = minOf(20, remainingCap)
                    next = next.copy(
                        xmasEvent = curXmas.copy(
                            snowPoints = curXmas.snowPoints + snowGain,
                            totalEarnedSnow = curXmas.totalEarnedSnow + snowGain,
                            dailyEarnedSnow = curXmas.dailyEarnedSnow + snowGain,
                            dungeonClearsToday = curXmas.dungeonClearsToday + 1,
                            questClears = curXmas.questClears + 1,
                            questKills = curXmas.questKills + kills
                        )
                    )
                    bonusCoins += 400
                    bonusMice += 2
                } else {
                    next = next.copy(
                        xmasEvent = curXmas.copy(questKills = curXmas.questKills + kills)
                    )
                }
            } else if (endlessMode == null && victory) {
                if (isTower) {
                    val floorCfg = StagesCatalog.getTowerFloorConfig(towerFloor)
                    val first = towerFloor > towerMax
                    if (first) towerMax = towerFloor
                    bonusCoins += if (first) floorCfg.firstClearCoins else floorCfg.repeatClearCoins
                    bonusMice += if (first) floorCfg.firstClearMice else floorCfg.repeatClearMice
                } else {
                    val stage = StagesCatalog.defaultStages.firstOrNull { it.id == stageId }
                    if (stage != null) {
                        val first = stage.id !in cleared
                        if (first) cleared.add(stage.id)
                        bonusCoins += if (first) stage.firstClearCoins else stage.repeatClearCoins
                        bonusMice += if (first) stage.firstClearMice else stage.repeatClearMice
                    }
                }
            }

            if (challengeCleared && endlessMode == null && !isTower && !isXmasDungeon && stageId !in challenges) {
                challenges.add(stageId)
                bonusMice += 5
            }

            // Advance Daily Quests
            val updatedQuests = next.dailyQuests.map { qp ->
                val def = GameCatalogs.dailyQuestPool.firstOrNull { it.id == qp.id } ?: return@map qp
                val delta = when (def.type) {
                    "kills" -> kills
                    "crates" -> cratesBroken
                    "clears" -> if (victory) 1 else 0
                    "survive" -> survivalSec
                    "awakens" -> awakensCount
                    "coinsEarned" -> bonusCoins
                    else -> 0
                }
                qp.copy(progress = (qp.progress + delta).coerceAtMost(def.target))
            }

            next.copy(
                coins = next.coins + bonusCoins,
                milkMice = next.milkMice + bonusMice,
                totalKills = newKills,
                bestTime = newBestTime,
                clearedStages = cleared,
                clearedStageChallenges = challenges,
                towerHighestCleared = towerMax,
                seenEnemies = seen,
                dailyQuests = updatedQuests
            )
        }

        if (endlessMode != null && kills > 0) {
            val hero = GameCatalogs.defaultHeroes.firstOrNull { it.id == heroId }
            val score = if (endlessMode == "timed") kills.toDouble() else survivalSec * 1000.0 + kills
            submitEndlessScore(updated, endlessMode, heroId, hero?.name ?: "夥伴", kills, survivalSec, score)
        }

        return updated to (bonusCoins to bonusMice)
    }

    suspend fun claimDailyQuest(questId: String): PlayerSaveData = updateSave { save ->
        val def = GameCatalogs.dailyQuestPool.firstOrNull { it.id == questId } ?: return@updateSave save
        val qp = save.dailyQuests.firstOrNull { it.id == questId } ?: return@updateSave save
        if (qp.claimed || qp.progress < def.target) return@updateSave save
        val nextQuests = save.dailyQuests.map {
            if (it.id == questId) it.copy(claimed = true) else it
        }
        save.copy(
            coins = save.coins + def.rewardCoins,
            milkMice = save.milkMice + def.rewardMice,
            dailyQuests = nextQuests
        )
    }

    // --- Xmas 2026 Event ---
    suspend fun claimXmasDailyQuest(questId: String, target: Int, rewardSnow: Int): PlayerSaveData =
        updateSave { save ->
            val xm = save.xmasEvent
            if (questId in xm.questClaimedIds) return@updateSave save
            val currentProg = if (questId == "xmas_q_kills") xm.questKills else xm.questClears
            if (currentProg < target) return@updateSave save
            val gain = minOf(rewardSnow, (80 - xm.dailyEarnedSnow).coerceAtLeast(0))
            save.copy(
                xmasEvent = xm.copy(
                    snowPoints = xm.snowPoints + gain,
                    totalEarnedSnow = xm.totalEarnedSnow + gain,
                    dailyEarnedSnow = xm.dailyEarnedSnow + gain,
                    questClaimedIds = xm.questClaimedIds + questId
                )
            )
        }

    suspend fun claimXmasMilestone(milestoneId: String): PlayerSaveData = updateSave { save ->
        val xm = save.xmasEvent
        val def = GameCatalogs.xmasMilestones.firstOrNull { it.id == milestoneId } ?: return@updateSave save
        if (milestoneId in xm.claimedMilestones || xm.totalEarnedSnow < def.target) return@updateSave save
        var next = save.copy(
            xmasEvent = xm.copy(claimedMilestones = xm.claimedMilestones + milestoneId)
        )
        when (milestoneId) {
            "frame_xmas_frost" -> next = next.copy(unlockedFrames = (next.unlockedFrames + "xmas_2026_frost").distinct())
            "title_bing" -> next = next.copy(unlockedTitles = (next.unlockedTitles + "冰冰冰冰蹦").distinct())
            "card_xmas_snow" -> next = next.copy(unlockedCallingCards = (next.unlockedCallingCards + "xmas_2026_snow").distinct())
            "collectible_50_mice" -> next = next.copy(
                milkMice = next.milkMice + 50,
                permanentCollectibles = (next.permanentCollectibles + "mini_snowman_2026").distinct()
            )
            "gear_elsa_beiruta" -> {
                val owned = next.ownedGears.toMutableMap()
                if ((owned["elsa_beiruta"] ?: 0) <= 0) owned["elsa_beiruta"] = 1
                next = next.copy(ownedGears = owned)
            }
            "badge_snowman_master" -> next = next.copy(
                permanentCollectibles = (next.permanentCollectibles + "snowman_master_2026").distinct()
            )
        }
        next
    }

    suspend fun openXmasSupplyBox(): Result<Pair<PlayerSaveData, String>> {
        val cur = getCurrentSave()
        val xm = cur.xmasEvent
        if (xm.totalEarnedSnow < 400) return Result.failure(IllegalStateException("累計雪特需達 400 才能開啟補給箱"))
        if (xm.snowPoints < 40) return Result.failure(IllegalStateException("雪特不足（需要 40 雪特）"))
        val rollMice = if (Random.nextFloat() < 0.45f) 3 else 1
        val rollCoins = Random.nextInt(300, 901)
        val next = updateSave { save ->
            save.copy(
                coins = save.coins + rollCoins,
                milkMice = save.milkMice + rollMice,
                xmasEvent = save.xmasEvent.copy(
                    snowPoints = save.xmasEvent.snowPoints - 40,
                    supplyBoxOpened = save.xmasEvent.supplyBoxOpened + 1
                )
            )
        }
        return Result.success(next to "獲得 $rollCoins 金幣 + $rollMice 奶鼠！")
    }

    // --- Redeem Codes & Profile ---
    suspend fun redeemCode(rawCode: String): Result<String> {
        val code = rawCode.trim()
        if (code.isEmpty()) return Result.failure(IllegalStateException("請先輸入兌換碼"))
        if (code.equals("vip6767", ignoreCase = true)) {
            updateSave { it.copy(developerMode = true) }
            return Result.success("開發者模式已開啟！全角色、全關卡、全卡池暫時解鎖。")
        }
        if (code == "李承祐好帥") {
            val cur = getCurrentSave()
            val key = "li_chengyou_handsome"
            if (key in cur.redeemedCodes) {
                return Result.failure(IllegalStateException("這組兌換碼已使用過，每個存檔只能兌換一次"))
            }
            updateSave {
                it.copy(
                    milkMice = it.milkMice + 10,
                    redeemedCodes = it.redeemedCodes + key
                )
            }
            return Result.success("兌換成功！獲得 10 隻奶鼠！")
        }
        return Result.failure(IllegalStateException("兌換碼無效，請確認後再試"))
    }

    suspend fun updateProfile(nickname: String, bio: String, titleId: String, favoriteHeroId: String): PlayerSaveData =
        updateSave { save ->
            val cleanNick = nickname.trim().take(16).ifBlank { save.nickname }
            save.copy(
                nickname = cleanNick,
                playerProfile = save.playerProfile.copy(
                    bio = bio.trim().take(60),
                    titleId = titleId,
                    favoriteHeroId = favoriteHeroId
                )
            )
        }

    suspend fun syncWithCloudNow(): Result<String> {
        if (!networkMonitor.checkCurrentlyOnline()) {
            return Result.failure(IllegalStateException("目前處於離線狀態，已保留於本地同步佇列"))
        }
        val webhook = resolveWebhookUrl()
        val save = getCurrentSave()
        val res = cloudClient.bindProfile(webhook, save)
        return if (res.ok) {
            flushPendingSync()
            Result.success("雲端存檔與佇列同步成功！")
        } else {
            Result.failure(IllegalStateException(res.error.ifBlank { "雲端同步失敗" }))
        }
    }

    suspend fun restoreFromCloud(nicknameOrId: String, secret: String): Result<PlayerSaveData> {
        if (!networkMonitor.checkCurrentlyOnline()) {
            return Result.failure(IllegalStateException("需連線網路才能從雲端繼承存檔"))
        }
        val webhook = resolveWebhookUrl()
        val lookup = cloudClient.lookupProfile(webhook, nicknameOrId.trim(), secret.trim())
        return lookup.map { loaded ->
            val fresh = ensureDailyFresh(loaded)
            persistLocalSave(fresh, queueCloud = false)
            fresh
        }
    }

    // --- Leaderboard ---
    suspend fun refreshLeaderboard(mode: String): Result<List<LeaderboardEntry>> {
        val safeMode = if (mode == "survival") "survival" else "timed"
        val cur = getCurrentSave()
        if (!networkMonitor.checkCurrentlyOnline()) {
            return Result.success(
                leaderboardDao.observeByMode(safeMode).first().map {
                    LeaderboardEntry(it.id, it.profileId, it.nickname, it.mode, it.heroId, it.heroName, it.kills, it.survivalSec, it.score, it.updatedAt, it.profileId == cur.profileId)
                }
            )
        }
        val webhook = resolveWebhookUrl()
        val fetched = cloudClient.fetchLeaderboard(webhook, safeMode, cur.profileId)
            ?: return Result.failure(IllegalStateException("讀取雲端排行榜失敗"))
        val (entries, champs) = fetched
        if (champs != null) {
            _champions.value = champs
            prefs.setLastChampions(champs.timedNickname, champs.survivalNickname)
        }
        leaderboardDao.clearMode(safeMode)
        leaderboardDao.insertAll(
            entries.map {
                LeaderboardCacheEntity(
                    id = it.id,
                    profileId = it.profileId,
                    nickname = it.nickname,
                    mode = it.mode,
                    heroId = it.heroId,
                    heroName = it.heroName,
                    kills = it.kills,
                    survivalSec = it.survivalSec,
                    score = it.score,
                    updatedAt = it.updatedAt
                )
            }
        )
        return Result.success(entries)
    }

    suspend fun submitEndlessScore(
        save: PlayerSaveData,
        mode: String,
        heroId: String,
        heroName: String,
        kills: Int,
        survivalSec: Int,
        score: Double
    ) {
        if (networkMonitor.checkCurrentlyOnline()) {
            val webhook = resolveWebhookUrl()
            val res = cloudClient.submitEndlessScore(webhook, save, mode, heroId, heroName, kills, survivalSec, score)
            if (res.ok) {
                refreshLeaderboard(mode)
                return
            }
        }
        val payload = JSONObject().apply {
            put("mode", mode)
            put("heroId", heroId)
            put("heroName", heroName)
            put("kills", kills)
            put("survivalSec", survivalSec)
            put("score", score)
        }.toString()
        enqueuePending("submitScore", payload)
    }

    suspend fun deleteLeaderboardEntry(entryId: String): Result<Unit> {
        val cur = getCurrentSave()
        if (!networkMonitor.checkCurrentlyOnline()) {
            return Result.failure(IllegalStateException("需連線網路才能刪除雲端紀錄"))
        }
        val webhook = resolveWebhookUrl()
        val res = cloudClient.deleteLeaderboardEntry(webhook, entryId, cur.profileId, cur.profileSecret)
        return if (res.ok) {
            leaderboardDao.deleteEntry(entryId)
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException(res.error.ifBlank { "刪除失敗" }))
        }
    }
}
