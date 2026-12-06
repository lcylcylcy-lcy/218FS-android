package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroSynthAudio
import com.example.data.local.AppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.local.SaveSerializer
import com.example.data.model.GitHubSyncState
import com.example.data.model.PlayerSaveData
import com.example.data.repository.GameRepository
import com.example.notifications.GitHubSyncWorker
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val appContext: Context,
    val repository: GameRepository,
    val prefs: PreferencesManager,
    val audio: RetroSynthAudio
) : ViewModel() {

    val saveState: StateFlow<PlayerSaveData> = repository.activeSaveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerSaveData())

    val appPrefs: StateFlow<AppPreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val isOnline: StateFlow<Boolean> = repository.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val gitHubSyncState: StateFlow<GitHubSyncState> = repository.gitHubSyncFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GitHubSyncState())

    private val _isSyncingGitHub = MutableStateFlow(false)
    val isSyncingGitHub: StateFlow<Boolean> = _isSyncingGitHub.asStateFlow()

    private val _inBattle = MutableStateFlow(false)
    val inBattle: StateFlow<Boolean> = _inBattle.asStateFlow()

    private val _isUsingOta = MutableStateFlow(repository.webBundleManager.isUsingOtaBundle())
    val isUsingOta: StateFlow<Boolean> = _isUsingOta.asStateFlow()

    private val _otaActiveSha = MutableStateFlow(repository.webBundleManager.getActiveOtaSha())
    val otaActiveSha: StateFlow<String> = _otaActiveSha.asStateFlow()

    private val _pendingWebReloadSha = MutableStateFlow<String?>(null)
    val pendingWebReloadSha: StateFlow<String?> = _pendingWebReloadSha.asStateFlow()

    private val _latestWebSaveRaw = MutableStateFlow("")
    val latestWebSaveRaw: StateFlow<String> = _latestWebSaveRaw.asStateFlow()

    private val _reloadWebEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val reloadWebEvents = _reloadWebEvents.asSharedFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            prefs.preferencesFlow.collect { p ->
                audio.soundEnabled = p.soundEnabled
                audio.hapticsEnabled = p.hapticsEnabled
            }
        }
        checkGitHubNow(silent = true, forceWebSync = false, autoReloadIfUpdated = false)
    }

    fun setBattleActive(active: Boolean) {
        _inBattle.value = active
    }

    fun onWebSaveUpdated(rawJson: String) {
        if (rawJson.isBlank()) return
        _latestWebSaveRaw.value = rawJson
        viewModelScope.launch {
            repository.syncWebSaveSnapshot(rawJson)
        }
    }

    fun parseCurrentWebSaveSummary(): PlayerSaveData? {
        val raw = _latestWebSaveRaw.value
        if (raw.isBlank()) return null
        return runCatching { SaveSerializer.fromJson(raw, "") }.getOrNull()
    }

    fun checkGitHubNow(
        silent: Boolean = false,
        forceWebSync: Boolean = true,
        autoReloadIfUpdated: Boolean = !silent
    ) = viewModelScope.launch {
        if (_isSyncingGitHub.value) return@launch
        _isSyncingGitHub.value = true
        val outcome = repository.checkGitHubUpdates(
            triggerNotificationIfNew = !silent,
            forceWebSync = forceWebSync
        )
        _isSyncingGitHub.value = false
        _isUsingOta.value = repository.webBundleManager.isUsingOtaBundle()
        _otaActiveSha.value = repository.webBundleManager.getActiveOtaSha()

        if (outcome.otaBundleUpdated) {
            if (autoReloadIfUpdated && !_inBattle.value) {
                _pendingWebReloadSha.value = null
                _reloadWebEvents.tryEmit(Unit)
                if (!silent) {
                    _snackbarEvents.tryEmit("已套用 GitHub 最新版本 (${outcome.newCommitSha}) 並重新載入！")
                }
            } else {
                _pendingWebReloadSha.value = outcome.newCommitSha
                if (!silent) {
                    _snackbarEvents.tryEmit("新版本 (${outcome.newCommitSha}) 已下載完成，點擊控制台即可套用！")
                }
            }
        } else if (!silent) {
            if (outcome.success) {
                audio.buy()
                _snackbarEvents.tryEmit(outcome.entity.statusMessage)
            } else {
                audio.hurt()
                _snackbarEvents.tryEmit("無法連線 GitHub，目前維持版本 (${outcome.newCommitSha})")
            }
        }
    }

    fun applyPendingReload() {
        _pendingWebReloadSha.value = null
        _reloadWebEvents.tryEmit(Unit)
    }

    fun requestWebReload() {
        _pendingWebReloadSha.value = null
        _reloadWebEvents.tryEmit(Unit)
    }

    fun resetToBundledWeb() = viewModelScope.launch {
        repository.webBundleManager.clearOtaBundle()
        _isUsingOta.value = false
        _otaActiveSha.value = ""
        _pendingWebReloadSha.value = null
        _reloadWebEvents.tryEmit(Unit)
        _snackbarEvents.tryEmit("已還原至 App 內建版本並重新載入")
    }

    fun sendTestNotification() {
        audio.click()
        if (!NotificationHelper.hasNotificationPermission(appContext)) {
            _snackbarEvents.tryEmit("請先授予系統通知權限！")
            return
        }
        val sha = _otaActiveSha.value.ifBlank { gitHubSyncState.value.currentSha }
        NotificationHelper.showGitHubUpdateNotification(
            appContext,
            sha,
            "218FS 系統推送測試成功！已連線至 lcylcylcy-lcy/218FS ($sha)"
        )
        _snackbarEvents.tryEmit("已發送系統級推送通知，請查看狀態列通知欄！")
    }

    fun sendDailyEventReminderTest(save: PlayerSaveData) {
        audio.click()
        if (!NotificationHelper.hasNotificationPermission(appContext)) {
            _snackbarEvents.tryEmit("請先授予系統通知權限！")
            return
        }
        val status = com.example.notifications.DailyEventTracker.evaluate(save)
        val (title, body) = com.example.notifications.DailyEventTracker.buildReminderContent(status)
        NotificationHelper.showEventNotification(appContext, title, body, openTab = "hub")
        _snackbarEvents.tryEmit("已發送每日重置＆活動進度提醒通知！")
    }

    fun previewHapticScene(scene: String) {
        audio.hapticPulse(scene)
    }

    fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSoundEnabled(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    fun setKeepScreenOnInBattle(enabled: Boolean) = viewModelScope.launch { prefs.setKeepScreenOnInBattle(enabled) }
    fun setImmersiveFullscreen(enabled: Boolean) = viewModelScope.launch { prefs.setImmersiveFullscreen(enabled) }
    fun toggleImmersiveFullscreen() = viewModelScope.launch {
        val current = prefs.getSnapshot().immersiveFullscreen
        prefs.setImmersiveFullscreen(!current)
    }
    fun setNotifyGitHub(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyGitHubUpdates(enabled) }
    fun setNotifyEvents(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyDailyEvents(enabled) }
    fun setNotifyLeaderboard(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyLeaderboard(enabled) }
    fun setDailyReminderHour(hour: Int) = viewModelScope.launch {
        prefs.setDailyReminderHour(hour)
        _snackbarEvents.tryEmit("已設定每日重置前於 ${hour.toString().padStart(2, '0')}:00 提醒")
    }
    fun setSyncInterval(minutes: Int) = viewModelScope.launch {
        prefs.setAutoSyncIntervalMinutes(minutes)
        GitHubSyncWorker.schedule(appContext, minutes)
        _snackbarEvents.tryEmit("已將 GitHub 背景追更週期設為每 $minutes 分鐘")
    }
}
