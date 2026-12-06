package com.example.notifications

import com.example.data.model.PlayerSaveData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DailyEventStatus(
    val taipeiDate: String,
    val taipeiHour: Int,
    val minutesUntilReset: Int,
    val resetCountdownText: String,
    val dailyTotalCount: Int,
    val dailyClaimedCount: Int,
    val dailyReadyToClaimCount: Int,
    val xmasEventActive: Boolean,
    val xmasDailySnow: Int,
    val xmasDailyCap: Int,
    val xmasRemainingDungeonRuns: Int,
    val xmasTotalSnow: Int,
    val xmasAvailableSnow: Int,
    val hasPendingDailyOrEventWork: Boolean
)

object DailyEventTracker {
    private val taipeiTz: TimeZone = TimeZone.getTimeZone("Asia/Taipei")
    private val milestoneTargets = listOf(40, 120, 220, 320, 400, 500)

    fun evaluate(save: PlayerSaveData, nowMillis: Long = System.currentTimeMillis()): DailyEventStatus {
        val cal = Calendar.getInstance(taipeiTz).apply { timeInMillis = nowMillis }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = taipeiTz }
        val today = sdf.format(Date(nowMillis))
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val minsPassed = hour * 60 + minute
        val minsRemain = (24 * 60 - minsPassed).coerceIn(1, 24 * 60)
        val remH = minsRemain / 60
        val remM = minsRemain % 60
        val countdown = "${remH} 小時 ${remM.toString().padStart(2, '0')} 分"

        val isTodayQuests = save.dailyQuestDate == today && save.dailyQuests.isNotEmpty()
        val totalQ = if (isTodayQuests) save.dailyQuests.size else 4
        val claimedQ = if (isTodayQuests) save.dailyQuests.count { it.claimed } else 0
        val readyQ = if (isTodayQuests) {
            save.dailyQuests.count { !it.claimed && it.progress >= it.target }
        } else 0

        val xmasActive = today in "2026-12-03".."2026-12-31"
        val isTodayXmas = save.xmasEvent.dailyDate == today
        val xmasSnowToday = if (isTodayXmas) save.xmasEvent.dailyEarnedSnow.coerceIn(0, 80) else 0
        val xmasClearsToday = if (isTodayXmas) save.xmasEvent.dungeonClearsToday.coerceIn(0, 3) else 0
        val xmasRemainRuns = (3 - xmasClearsToday).coerceIn(0, 3)

        val uncompletedQuests = (totalQ - claimedQ).coerceAtLeast(0)
        val hasPendingEvent = xmasActive && (xmasRemainRuns > 0 || xmasSnowToday < 80)
        val hasPending = uncompletedQuests > 0 || readyQ > 0 || hasPendingEvent

        return DailyEventStatus(
            taipeiDate = today,
            taipeiHour = hour,
            minutesUntilReset = minsRemain,
            resetCountdownText = countdown,
            dailyTotalCount = totalQ,
            dailyClaimedCount = claimedQ,
            dailyReadyToClaimCount = readyQ,
            xmasEventActive = xmasActive,
            xmasDailySnow = xmasSnowToday,
            xmasDailyCap = 80,
            xmasRemainingDungeonRuns = xmasRemainRuns,
            xmasTotalSnow = save.xmasEvent.totalEarnedSnow,
            xmasAvailableSnow = save.xmasEvent.snowPoints,
            hasPendingDailyOrEventWork = hasPending
        )
    }

    fun buildReminderContent(status: DailyEventStatus): Pair<String, String> {
        val title = "距離每日重置剩 ${status.resetCountdownText}！"
        val parts = mutableListOf<String>()
        val unClaimedTotal = (status.dailyTotalCount - status.dailyClaimedCount).coerceAtLeast(0)
        if (status.dailyReadyToClaimCount > 0) {
            parts += "有 ${status.dailyReadyToClaimCount} 項每日委託已完成可領取奶鼠／金幣"
        } else if (unClaimedTotal > 0) {
            parts += "今日委託尚餘 $unClaimedTotal/${status.dailyTotalCount} 項未完成"
        }
        if (status.xmasEventActive) {
            if (status.xmasRemainingDungeonRuns > 0) {
                parts += "🎄聖誕「冰雪失控」副本還可領 ${status.xmasRemainingDungeonRuns} 次獎勵（今日雪特 ${status.xmasDailySnow}/80）"
            } else if (status.xmasDailySnow < status.xmasDailyCap) {
                parts += "🎄聖誕活動今日雪特尚餘 ${status.xmasDailyCap - status.xmasDailySnow} 點額度"
            }
        }
        val body = if (parts.isEmpty()) {
            "快上線巡禮 218FS，別錯過今日限時資源與活動里程碑！"
        } else {
            parts.joinToString("；") + "。"
        }
        return title to body
    }

    fun nextXmasMilestoneTarget(totalSnow: Int): Int? =
        milestoneTargets.firstOrNull { it > totalSnow }
}
