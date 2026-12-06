package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.SaveSerializer
import com.example.data.model.PlayerSaveData
import com.example.notifications.DailyEventTracker
import com.example.web.WebBundleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class Widget218FSProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, Widget218FSProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, mgr, ids)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

        fun requestUpdate(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, Widget218FSProvider::class.java))
                if (ids.isNotEmpty()) {
                    updateWidgets(context, mgr, ids)
                }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val db = AppDatabase.getInstance(context)
            val slot = db.saveSlotDao().getActiveSave()
            val save = if (slot != null) {
                SaveSerializer.fromJson(slot.saveJson, slot.profileId)
            } else {
                PlayerSaveData()
            }
            val gh = db.gitHubSyncDao().getSyncState()
            val otaSha = WebBundleManager(context).getActiveOtaSha()
            val versionTag = if (otaSha.isNotBlank()) "OTA $otaSha" else "內建 ${gh?.currentSha ?: "753ccd2"}"
            val status = DailyEventTracker.evaluate(save)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPending = PendingIntent.getActivity(
                context,
                21810,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, Widget218FSProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                21811,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val footer = buildString {
                append("委託 ${status.dailyClaimedCount}/${status.dailyTotalCount}")
                if (status.xmasEventActive) {
                    append(" · 🎄雪特 ${status.xmasDailySnow}/${status.xmasDailyCap}")
                }
                append(" · 重置剩 ${status.resetCountdownText}")
            }

            appWidgetIds.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_218fs).apply {
                    setTextViewText(R.id.widget_title, "218FS · ${save.nickname.ifBlank { "218 探險家" }}")
                    setTextViewText(R.id.widget_version, "GitHub $versionTag · 最高存活 ${save.bestTime}s")
                    setTextViewText(R.id.widget_coins, save.coins.toString())
                    setTextViewText(R.id.widget_mice, save.milkMice.toString())
                    setTextViewText(R.id.widget_kills, save.totalKills.toString())
                    setTextViewText(R.id.widget_daily_event, footer)
                    setOnClickPendingIntent(R.id.widget_root, launchPending)
                    setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
