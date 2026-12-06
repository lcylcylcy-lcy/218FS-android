package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings_218fs")

data class AppPreferences(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val keepScreenOnInBattle: Boolean = true,
    val immersiveFullscreen: Boolean = false,
    val notifyGitHubUpdates: Boolean = true,
    val notifyDailyEvents: Boolean = true,
    val notifyLeaderboard: Boolean = true,
    val dailyReminderHour: Int = 21,
    val lastDailyReminderDate: String = "",
    val lastNotifiedEventId: String = "",
    val autoSyncIntervalMinutes: Int = 60,
    val lastNotifiedSha: String = "",
    val lastChampTimed: String = "",
    val lastChampSurvival: String = "",
    val webhookUrlOverride: String = ""
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val IMMERSIVE_FULLSCREEN = booleanPreferencesKey("immersive_fullscreen")
        val NOTIFY_GITHUB = booleanPreferencesKey("notify_github")
        val NOTIFY_EVENTS = booleanPreferencesKey("notify_events")
        val NOTIFY_LEADERBOARD = booleanPreferencesKey("notify_leaderboard")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val SYNC_INTERVAL_MIN = intPreferencesKey("sync_interval_min")
        val LAST_NOTIFIED_SHA = stringPreferencesKey("last_notified_sha")
        val LAST_CHAMP_TIMED = stringPreferencesKey("last_champ_timed")
        val LAST_CHAMP_SURVIVAL = stringPreferencesKey("last_champ_survival")
        val WEBHOOK_URL = stringPreferencesKey("webhook_url_override")
        val LAST_DAILY_REMINDER_DAY = stringPreferencesKey("last_daily_reminder_day")
        val LAST_NOTIFIED_EVENT_ID = stringPreferencesKey("last_notified_event_id")
        val INSTALL_TS = longPreferencesKey("install_ts")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            keepScreenOnInBattle = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            immersiveFullscreen = prefs[Keys.IMMERSIVE_FULLSCREEN] ?: false,
            notifyGitHubUpdates = prefs[Keys.NOTIFY_GITHUB] ?: true,
            notifyDailyEvents = prefs[Keys.NOTIFY_EVENTS] ?: true,
            notifyLeaderboard = prefs[Keys.NOTIFY_LEADERBOARD] ?: true,
            dailyReminderHour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 21,
            lastDailyReminderDate = prefs[Keys.LAST_DAILY_REMINDER_DAY] ?: "",
            lastNotifiedEventId = prefs[Keys.LAST_NOTIFIED_EVENT_ID] ?: "",
            autoSyncIntervalMinutes = prefs[Keys.SYNC_INTERVAL_MIN] ?: 60,
            lastNotifiedSha = prefs[Keys.LAST_NOTIFIED_SHA] ?: "",
            lastChampTimed = prefs[Keys.LAST_CHAMP_TIMED] ?: "",
            lastChampSurvival = prefs[Keys.LAST_CHAMP_SURVIVAL] ?: "",
            webhookUrlOverride = prefs[Keys.WEBHOOK_URL] ?: ""
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setKeepScreenOnInBattle(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setImmersiveFullscreen(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IMMERSIVE_FULLSCREEN] = enabled }
    }

    suspend fun setNotifyGitHubUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_GITHUB] = enabled }
    }

    suspend fun setNotifyDailyEvents(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_EVENTS] = enabled }
    }

    suspend fun setNotifyLeaderboard(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_LEADERBOARD] = enabled }
    }

    suspend fun setDailyReminderHour(hour: Int) {
        context.dataStore.edit { it[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setLastDailyReminderDate(dateStr: String) {
        context.dataStore.edit { it[Keys.LAST_DAILY_REMINDER_DAY] = dateStr }
    }

    suspend fun setLastNotifiedEventId(eventId: String) {
        context.dataStore.edit { it[Keys.LAST_NOTIFIED_EVENT_ID] = eventId }
    }

    suspend fun setAutoSyncIntervalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SYNC_INTERVAL_MIN] = minutes }
    }

    suspend fun setLastNotifiedSha(sha: String) {
        context.dataStore.edit { it[Keys.LAST_NOTIFIED_SHA] = sha }
    }

    suspend fun setLastChampions(timed: String, survival: String) {
        context.dataStore.edit {
            it[Keys.LAST_CHAMP_TIMED] = timed
            it[Keys.LAST_CHAMP_SURVIVAL] = survival
        }
    }

    suspend fun setWebhookUrlOverride(url: String) {
        context.dataStore.edit { it[Keys.WEBHOOK_URL] = url }
    }
}
