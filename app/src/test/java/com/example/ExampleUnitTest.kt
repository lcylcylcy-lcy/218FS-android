package com.example

import com.example.data.catalog.GameCatalogs
import com.example.data.catalog.GearsCatalog
import com.example.data.catalog.StagesCatalog
import com.example.data.local.SaveSerializer
import com.example.data.remote.Cloud218Client
import com.example.notifications.DailyEventTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {
    @Test
    fun catalogs_have_expected_218fs_data() {
        assertEquals(40, StagesCatalog.defaultStages.size)
        assertEquals(15, GameCatalogs.defaultHeroes.size)
        assertEquals(7, GameCatalogs.defaultGachaPools.size)
        assertTrue(GearsCatalog.defaultGears.size >= 60)
        assertEquals(6, GameCatalogs.xmasMilestones.size)
    }

    @Test
    fun tower_floor_generator_scales_cleanly() {
        val floor1 = StagesCatalog.getTowerFloorConfig(1)
        val floor41 = StagesCatalog.getTowerFloorConfig(41)
        assertEquals("tower_1", floor1.id)
        assertEquals("tower_41", floor41.id)
        assertTrue(floor41.bossHp > floor1.bossHp)
        assertTrue(floor41.firstClearCoins > floor1.firstClearCoins)
    }

    @Test
    fun gear_upgrade_and_fusion_costs_follow_rarity_rules() {
        val ssr = GearsCatalog.defaultGears.first { it.rarity == "SSR" }
        val r = GearsCatalog.defaultGears.first { it.rarity == "R" }
        assertEquals(10, ssr.maxLevel)
        assertEquals(5, r.maxLevel)
        assertEquals(150, ssr.upgradeCost(1))
        assertEquals(2, ssr.fusionDupeCost(0))
        assertEquals(3, ssr.fusionDupeCost(3))
    }

    @Test
    fun cloud_secret_sha256_hashing_is_deterministic() {
        val client = Cloud218Client()
        val h1 = client.hashSecret("my_secret_218")
        val h2 = client.hashSecret("  my_secret_218  ")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
    }

    @Test
    fun daily_event_tracker_evaluates_taipei_reset_and_xmas_event() {
        val save = com.example.data.model.PlayerSaveData(
            profileId = "p_test_1",
            nickname = "大鋼門玩家",
            coins = 950,
            milkMice = 25,
            dailyQuestDate = "2026-12-06",
            dailyQuests = listOf(
                com.example.data.model.DailyQuestProgress(id = "q1", progress = 100, claimed = false, target = 100),
                com.example.data.model.DailyQuestProgress(id = "q2", progress = 1, claimed = true, target = 1)
            ),
            xmasEvent = com.example.data.model.XmasEventSave(
                snowPoints = 140,
                totalEarnedSnow = 180,
                dailyDate = "2026-12-06",
                dailyEarnedSnow = 30,
                dungeonClearsToday = 1
            )
        )

        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Taipei")).apply {
            set(2026, Calendar.DECEMBER, 6, 21, 30, 0)
        }
        val status = DailyEventTracker.evaluate(save, cal.timeInMillis)
        assertTrue(status.xmasEventActive)
        assertEquals(21, status.taipeiHour)
        assertEquals(2, status.dailyTotalCount)
        assertEquals(1, status.dailyClaimedCount)
        assertEquals(1, status.dailyReadyToClaimCount)
        assertEquals(2, status.xmasRemainingDungeonRuns)
        assertTrue(status.hasPendingDailyOrEventWork)
    }
}
