package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class StageDef(
    val id: String,
    val chapter: Int,
    val fullName: String,
    val icon: String,
    val biome: String,
    val desc: String,
    val bossName: String,
    val bossType: String,
    val bossHp: Int,
    val bossDmg: Int,
    val bossAccentHex: String,
    val hpMult: Float,
    val spdMult: Float,
    val dmgMult: Float,
    val spawnMult: Float,
    val expMult: Float,
    val coinMult: Float,
    val firstClearCoins: Int,
    val firstClearMice: Int,
    val repeatClearCoins: Int,
    val repeatClearMice: Int,
    val tileEvenHex: String,
    val tileOddHex: String,
    val challengeDesc: String = "",
    val challengeTarget: Int = 0,
    val challengeType: String = ""
)

@Immutable
data class HeroDef(
    val id: String,
    val name: String,
    val roleTag: String,
    val imgUrl: String,
    val localAssetName: String? = null,
    val skillsSummary: String,
    val baseHp: Int,
    val atkPercent: Int,
    val spdPercent: Int,
    val speedMult: Float,
    val primarySkill: String,
    val unlockableSkills: List<String>,
    val passives: List<String>,
    val developerOnly: Boolean = false
)

@Immutable
data class SkillDef(
    val id: String,
    val name: String,
    val icon: String,
    val desc: String,
    val isPassive: Boolean = false,
    val baseDamage: Float = 24f,
    val baseCooldownSec: Float = 1.1f,
    val maxLevel: Int = 5,
    val accentHex: String = "#FACC15"
)

@Immutable
data class GachaPoolDef(
    val id: String,
    val label: String,
    val shortLabel: String,
    val chapterLabel: String,
    val category: String, // "starter" | "chapter"
    val unlockStage: String?,
    val pityKey: String,
    val pityLimit: Int,
    val fateTargetKey: String,
    val fatePointsKey: String,
    val defaultTargetId: String,
    val heroIds: List<String>,
    val bannerText: String = ""
)

@Immutable
data class GearDef(
    val id: String,
    val name: String,
    val rarity: String, // "R", "SR", "SSR"
    val slot: String,   // "head", "face", "back"
    val slotName: String,
    val icon: String,
    val desc: String,
    val statLabel: String,
    val hpBonus: Int,
    val atkBonus: Float,
    val spdBonus: Float,
    val pickupBonus: Int,
    val eventExclusive: Boolean = false
) {
    val maxLevel: Int get() = when (rarity) {
        "SSR" -> 10
        "SR" -> 8
        else -> 5
    }

    fun upgradeCost(currentLevel: Int): Int {
        val unit = when (rarity) {
            "SSR" -> 150
            "SR" -> 95
            else -> 100
        }
        return currentLevel.coerceAtLeast(1) * unit
    }

    fun fusionGoldCost(currentStar: Int): Int {
        val mult = when (rarity) {
            "SSR" -> 1.25
            "SR" -> 1.125
            else -> 1.0
        }
        return Math.round((40000 + currentStar.coerceAtLeast(0) * 20000) * mult).toInt()
    }

    fun fusionDupeCost(currentStar: Int): Int = if (currentStar >= 3) 3 else 2
}

@Immutable
data class DailyQuestDef(
    val id: String,
    val title: String,
    val desc: String,
    val type: String, // kills, crates, clears, survive, awakens, coinsEarned
    val target: Int,
    val rewardMice: Int,
    val rewardCoins: Int
)

@Immutable
data class DailyQuestProgress(
    val id: String,
    val progress: Int = 0,
    val claimed: Boolean = false,
    val target: Int = 1
)

@Immutable
data class XmasMilestoneDef(
    val target: Int,
    val id: String,
    val icon: String,
    val name: String,
    val shortName: String,
    val desc: String
)

@Immutable
data class PlayerProfileCosmetics(
    val bio: String = "",
    val avatarFrameId: String = "default",
    val callingCardId: String = "default",
    val titleId: String = "",
    val favoriteHeroId: String = "pudding"
)

@Immutable
data class XmasEventSave(
    val eventId: String = "xmas_2026_elsa_beiruta",
    val snowPoints: Int = 0,
    val totalEarnedSnow: Int = 0,
    val dailyDate: String = "",
    val dailyEarnedSnow: Int = 0,
    val dungeonClearsToday: Int = 0,
    val claimedMilestones: List<String> = emptyList(),
    val supplyBoxOpened: Int = 0,
    val questKills: Int = 0,
    val questClears: Int = 0,
    val questClaimedDate: String = "",
    val questClaimedIds: List<String> = emptyList()
)

@Immutable
data class PlayerSaveData(
    val profileId: String = "",
    val profileSecret: String = "",
    val nickname: String = "218 探險家",
    val coins: Int = 120,
    val milkMice: Int = 10,
    val starterPityCount: Int = 0,
    val pityCount: Int = 0,
    val bearPityCount: Int = 0,
    val sanctumPityCount: Int = 0,
    val moonPityCount: Int = 0,
    val sakuraPityCount: Int = 0,
    val graffitiPityCount: Int = 0,
    val starterFateTargetId: String = "pudding",
    val starterFatePoints: Int = 0,
    val fateTargetId: String = "aooni",
    val fatePoints: Int = 0,
    val featuredFateTargetId: String = "bear",
    val featuredFatePoints: Int = 0,
    val sanctumFateTargetId: String = "gloryGod",
    val sanctumFatePoints: Int = 0,
    val moonFateTargetId: String = "moonYue",
    val moonFatePoints: Int = 0,
    val sakuraFateTargetId: String = "sakuraClock",
    val sakuraFatePoints: Int = 0,
    val graffitiFateTargetId: String = "xiYuXu",
    val graffitiFatePoints: Int = 0,
    val selectedHeroId: String = "pudding",
    val unlockedHeroes: List<String> = emptyList(),
    val starterChoiceMade: Boolean = false,
    val heroConstellations: Map<String, Int> = emptyMap(),
    val clearedStages: List<String> = emptyList(),
    val clearedStageChallenges: List<String> = emptyList(),
    val towerHighestCleared: Int = 0,
    val ownedGears: Map<String, Int> = emptyMap(),
    val gearDuplicates: Map<String, Int> = emptyMap(),
    val gearFusion: Map<String, Int> = emptyMap(),
    val equippedHeadGear: String? = null,
    val equippedFaceGear: String? = null,
    val equippedBackGear: String? = null,
    val unlockedFrames: List<String> = listOf("default"),
    val unlockedCallingCards: List<String> = listOf("default"),
    val unlockedTitles: List<String> = emptyList(),
    val permanentCollectibles: List<String> = emptyList(),
    val dailyQuestDate: String = "",
    val dailyQuests: List<DailyQuestProgress> = emptyList(),
    val redeemedCodes: List<String> = emptyList(),
    val seenEnemies: List<String> = emptyList(),
    val bestTime: Int = 0,
    val totalKills: Int = 0,
    val developerMode: Boolean = false,
    val playerProfile: PlayerProfileCosmetics = PlayerProfileCosmetics(),
    val xmasEvent: XmasEventSave = XmasEventSave()
)

@Immutable
data class LeaderboardEntry(
    val id: String,
    val profileId: String,
    val nickname: String,
    val mode: String, // "timed" | "survival"
    val heroId: String,
    val heroName: String,
    val kills: Int,
    val survivalSec: Int,
    val score: Double,
    val updatedAt: Long,
    val isMine: Boolean = false
)

@Immutable
data class ChampionsInfo(
    val timedProfileId: String = "",
    val timedNickname: String = "",
    val survivalProfileId: String = "",
    val survivalNickname: String = "",
    val fetchedAt: Long = 0L
)

@Immutable
data class GitHubCommitInfo(
    val sha: String,
    val shortSha: String,
    val message: String,
    val author: String,
    val dateIso: String
)

@Immutable
data class GitHubSyncState(
    val repoSlug: String = "lcylcylcy-lcy/218FS",
    val currentSha: String = "753ccd2",
    val latestCommitMessage: String = "feat: optimize UI layout and responsive scaling",
    val latestCommitDate: String = "2026-12-06T14:52:34Z",
    val latestReleaseTag: String = "",
    val latestReleaseUrl: String = "https://github.com/lcylcylcy-lcy/218FS/releases",
    val syncedWebhookUrl: String = "",
    val syncedStageCount: Int = 40,
    val syncedHeroCount: Int = 15,
    val syncedGearCount: Int = 60,
    val lastSyncedAt: Long = 0L,
    val hasUpdateAvailable: Boolean = false,
    val commits: List<GitHubCommitInfo> = emptyList(),
    val statusMessage: String = "已同步本地離線資料庫"
)

@Immutable
data class GachaRollResult(
    val rarity: String, // "UR", "SSR", "SR", "R"
    val kind: String,   // "hero", "heroDup", "gear"
    val itemId: String,
    val name: String,
    val iconOrUrl: String,
    val tag: String,
    val subText: String
)

@Immutable
data class GearBonuses(
    val hpBonus: Int = 0,
    val atkMultiplierBonus: Float = 0f,
    val spdMultiplierBonus: Float = 0f,
    val pickupBonus: Int = 0
)

enum class BattleMode {
    CAMPAIGN,
    TOWER,
    ENDLESS_TIMED,
    ENDLESS_SURVIVAL,
    XMAS_DUNGEON
}

@Immutable
data class BattleLaunchConfig(
    val mode: BattleMode,
    val stageId: String = "1-1",
    val towerFloor: Int = 1,
    val heroId: String = "pudding"
)
