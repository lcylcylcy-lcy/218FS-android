package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_GITHUB_UPDATES = "github_updates"
    const val CHANNEL_EVENTS = "daily_events"
    const val CHANNEL_LEADERBOARD = "leaderboard_alerts"
    const val EXTRA_OPEN_TAB = "open_tab"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val githubChannel = NotificationChannel(
                CHANNEL_GITHUB_UPDATES,
                context.getString(R.string.notif_channel_github_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_github_desc)
                enableVibration(true)
            }
            val eventChannel = NotificationChannel(
                CHANNEL_EVENTS,
                context.getString(R.string.notif_channel_events_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_events_desc)
            }
            val leaderboardChannel = NotificationChannel(
                CHANNEL_LEADERBOARD,
                context.getString(R.string.notif_channel_leaderboard_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_leaderboard_desc)
            }
            manager.createNotificationChannels(listOf(githubChannel, eventChannel, leaderboardChannel))
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showGitHubUpdateNotification(context: Context, shortSha: String, commitMessage: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_GITHUB_UPDATES,
            notificationId = 21801,
            title = "218FS 已同步 GitHub 新版本 ($shortSha)",
            body = commitMessage.ifBlank { "來自 lcylcylcy-lcy/218FS 的最新更新已套用到本地！" },
            openTab = "profile"
        )
    }

    fun showEventNotification(context: Context, title: String, body: String, openTab: String = "hub") {
        postNotification(
            context = context,
            channelId = CHANNEL_EVENTS,
            notificationId = 21802,
            title = title,
            body = body,
            openTab = openTab
        )
    }

    fun showLeaderboardNotification(context: Context, title: String, body: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_LEADERBOARD,
            notificationId = 21803,
            title = title,
            body = body,
            openTab = "hub"
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        openTab: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, openTab)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
