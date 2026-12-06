package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPreferences
import com.example.data.model.GitHubSyncState
import com.example.data.model.PlayerSaveData
import com.example.notifications.NotificationHelper
import com.example.ui.theme.BerryRose
import com.example.ui.theme.EmeraldVital
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarSeaCard
import com.example.ui.theme.StarSeaOutline
import com.example.ui.theme.StarSeaSurface
import com.example.ui.theme.StarSeaSurfaceElevated
import com.example.ui.theme.StarSeaVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletMythic
import kotlin.math.roundToInt

@Composable
fun DraggableConsolePill(
    inBattle: Boolean,
    hasPendingUpdate: Boolean,
    isSyncing: Boolean,
    containerWidthPx: Int,
    containerHeightPx: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pillSizePx = with(density) { 48.dp.toPx() }
    val marginPx = with(density) { 10.dp.toPx() }

    var offsetX by remember(containerWidthPx) {
        mutableFloatStateOf((containerWidthPx - pillSizePx - marginPx).coerceAtLeast(marginPx))
    }
    var offsetY by remember(containerHeightPx) {
        mutableFloatStateOf((containerHeightPx * 0.42f).coerceAtLeast(marginPx * 6))
    }

    val targetAlpha by animateFloatAsState(
        targetValue = if (inBattle) 0.42f else 0.92f,
        label = "pill_alpha"
    )

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .alpha(targetAlpha)
            .size(48.dp)
            .pointerInput(containerWidthPx, containerHeightPx) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val maxX = (containerWidthPx - pillSizePx - marginPx).coerceAtLeast(marginPx)
                    val maxY = (containerHeightPx - pillSizePx - marginPx).coerceAtLeast(marginPx)
                    offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxX)
                    offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxY)
                }
            }
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("floating_console_pill"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = StarSeaSurface.copy(alpha = 0.92f),
            border = BorderStroke(
                1.5.dp,
                if (hasPendingUpdate) StarGold else NeonCyan.copy(alpha = 0.65f)
            ),
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = StarGold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "開啟 218FS 原生控制台",
                        tint = if (hasPendingUpdate) StarGold else NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (hasPendingUpdate && !isSyncing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(BerryRose)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppConsoleSheet(
    initialTab: Int,
    prefs: AppPreferences,
    gitHubSync: GitHubSyncState,
    isOnline: Boolean,
    isSyncingGitHub: Boolean,
    isUsingOta: Boolean,
    otaActiveSha: String,
    pendingWebReloadSha: String?,
    currentSaveSummary: PlayerSaveData,
    onDismiss: () -> Unit,
    onCheckGitHubNow: () -> Unit,
    onApplyPendingReload: () -> Unit,
    onReloadWebView: () -> Unit,
    onResetToBundled: () -> Unit,
    onSetSyncInterval: (Int) -> Unit,
    onSetDailyReminderHour: (Int) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onSendDailyEventReminderTest: () -> Unit,
    onSetNotifyGitHub: (Boolean) -> Unit,
    onSetNotifyEvents: (Boolean) -> Unit,
    onSetNotifyLeaderboard: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetImmersive: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onPreviewHapticScene: (String) -> Unit,
    onExportSaveJson: ((String) -> Unit) -> Unit,
    onImportSaveJson: (String, (Boolean) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val hasNotifPerm = NotificationHelper.hasNotificationPermission(context)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StarSeaSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "218FS 原生手遊控制台",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = StarGold
                    )
                    Text(
                        text = if (isOnline) "已連線 GitHub · 雲端與推送服務待命中" else "目前無網路連線",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOnline) EmeraldVital else BerryRose
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StarSeaCard,
                    border = BorderStroke(1.dp, StarSeaOutline)
                ) {
                    Text(
                        text = if (isUsingOta && otaActiveSha.isNotBlank()) "OTA $otaActiveSha" else "內建 ${gitHubSync.currentSha}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = StarSeaSurfaceElevated,
                contentColor = StarGold
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("GitHub 自動追更", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Filled.Update, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_console_github")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("專屬體驗 & 通知", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_console_features")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                GitHubSyncTabContent(
                    gitHubSync = gitHubSync,
                    isSyncingGitHub = isSyncingGitHub,
                    isUsingOta = isUsingOta,
                    otaActiveSha = otaActiveSha,
                    pendingWebReloadSha = pendingWebReloadSha,
                    onCheckGitHubNow = onCheckGitHubNow,
                    onApplyPendingReload = {
                        onApplyPendingReload()
                        onDismiss()
                    },
                    onReloadWebView = {
                        onReloadWebView()
                        onDismiss()
                    },
                    onResetToBundled = {
                        onResetToBundled()
                        onDismiss()
                    }
                )
            } else {
                AppFeaturesAndNotifyTabContent(
                    context = context,
                    prefs = prefs,
                    hasNotifPerm = hasNotifPerm,
                    currentSaveSummary = currentSaveSummary,
                    onSetSyncInterval = onSetSyncInterval,
                    onSetDailyReminderHour = onSetDailyReminderHour,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onSendTestNotification = onSendTestNotification,
                    onSendDailyEventReminderTest = onSendDailyEventReminderTest,
                    onSetNotifyGitHub = onSetNotifyGitHub,
                    onSetNotifyEvents = onSetNotifyEvents,
                    onSetNotifyLeaderboard = onSetNotifyLeaderboard,
                    onSetKeepScreenOn = onSetKeepScreenOn,
                    onSetImmersive = onSetImmersive,
                    onSetHaptics = onSetHaptics,
                    onPreviewHapticScene = onPreviewHapticScene,
                    onExportSaveJson = onExportSaveJson,
                    onImportSaveJson = onImportSaveJson,
                    onShowMessage = onShowMessage,
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun GitHubSyncTabContent(
    gitHubSync: GitHubSyncState,
    isSyncingGitHub: Boolean,
    isUsingOta: Boolean,
    otaActiveSha: String,
    pendingWebReloadSha: String?,
    onCheckGitHubNow: () -> Unit,
    onApplyPendingReload: () -> Unit,
    onReloadWebView: () -> Unit,
    onResetToBundled: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AnimatedVisibility(visible = pendingWebReloadSha != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StarGold.copy(alpha = 0.16f)),
                    border = BorderStroke(1.dp, StarGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GitHub 新版 (${pendingWebReloadSha.orEmpty()}) 已就緒",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = StarGold
                            )
                            Text(
                                text = "點擊立即重新載入即可套用最新關卡、角色與平衡更新",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onApplyPendingReload,
                            colors = ButtonDefaults.buttonColors(containerColor = StarGold, contentColor = StarSeaVoid),
                            modifier = Modifier.testTag("btn_apply_ota_reload")
                        ) {
                            Text("立即套用", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StarSeaSurfaceElevated),
                border = BorderStroke(1.dp, StarSeaOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "追蹤倉庫：lcylcylcy-lcy/218FS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                        Text(
                            text = if (isUsingOta) "GitHub 熱更新版" else "內建基準版",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUsingOta) EmeraldVital else TextSecondary
                        )
                    }

                    Text(
                        text = gitHubSync.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    if (gitHubSync.latestCommitMessage.isNotBlank()) {
                        Text(
                            text = "最新提交 (${gitHubSync.currentSha})：${gitHubSync.latestCommitMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (otaActiveSha.isNotBlank()) {
                        Text(
                            text = "目前遊戲執行版本：$otaActiveSha",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVital
                        )
                    }

                    Button(
                        onClick = onCheckGitHubNow,
                        enabled = !isSyncingGitHub,
                        colors = ButtonDefaults.buttonColors(containerColor = StarGold, contentColor = StarSeaVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_sync_github_now")
                    ) {
                        if (isSyncingGitHub) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = StarSeaVoid)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在從 GitHub 檢查並同步...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("檢查並同步 GitHub 最新遊戲內容", fontWeight = FontWeight.Black)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReloadWebView,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_reload_webview")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("重載畫面")
                        }
                        if (isUsingOta) {
                            OutlinedButton(
                                onClick = onResetToBundled,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_reset_bundled")
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("還原內建版")
                            }
                        }
                    }
                }
            }
        }

        if (gitHubSync.commits.isNotEmpty()) {
            item {
                Text(
                    text = "最近 GitHub 提交紀錄",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(gitHubSync.commits.take(8)) { commit ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = StarSeaCard),
                    border = BorderStroke(1.dp, StarSeaOutline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = commit.shortSha,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = StarGold
                            )
                            Text(
                                text = commit.dateIso.take(10),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = commit.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppFeaturesAndNotifyTabContent(
    context: Context,
    prefs: AppPreferences,
    hasNotifPerm: Boolean,
    currentSaveSummary: PlayerSaveData,
    onSetSyncInterval: (Int) -> Unit,
    onSetDailyReminderHour: (Int) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onSendDailyEventReminderTest: () -> Unit,
    onSetNotifyGitHub: (Boolean) -> Unit,
    onSetNotifyEvents: (Boolean) -> Unit,
    onSetNotifyLeaderboard: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetImmersive: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onPreviewHapticScene: (String) -> Unit,
    onExportSaveJson: ((String) -> Unit) -> Unit,
    onImportSaveJson: (String, (Boolean) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dailyEventStatus = remember(currentSaveSummary) {
        com.example.notifications.DailyEventTracker.evaluate(currentSaveSummary)
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 0. Live Daily Quests & Seasonal Event Tracker
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StarSeaSurfaceElevated),
                border = BorderStroke(1.dp, StarGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "今日委託與活動進度",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = StarGold
                        )
                        Text(
                            text = "重置倒數 ${dailyEventStatus.resetCountdownText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                    Text(
                        text = "每日委託：已完成領取 ${dailyEventStatus.dailyClaimedCount}/${dailyEventStatus.dailyTotalCount}" +
                            if (dailyEventStatus.dailyReadyToClaimCount > 0) "（有 ${dailyEventStatus.dailyReadyToClaimCount} 項待領獎！）" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    if (dailyEventStatus.xmasEventActive) {
                        Text(
                            text = "🎄 聖誕活動「你有大冰」：今日雪特 ${dailyEventStatus.xmasDailySnow}/${dailyEventStatus.xmasDailyCap} · 副本剩餘 ${dailyEventStatus.xmasRemainingDungeonRuns} 次 · 累計 ${dailyEventStatus.xmasTotalSnow}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldVital
                        )
                    }
                    Text(
                        text = "💡 桌面長按主畫面「小工具」可新增《218FS》資源與倒數卡片！",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 1. System-level Push Notifications
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StarSeaSurfaceElevated),
                border = BorderStroke(1.dp, StarSeaOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = StarGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("系統級推送通知", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                        }
                        Text(
                            text = if (hasNotifPerm) "已授權" else "未授權",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hasNotifPerm) EmeraldVital else BerryRose
                        )
                    }

                    if (!hasNotifPerm) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = BerryRose, contentColor = StarSeaVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_grant_notif")
                        ) {
                            Text("點此開啟系統推送通知權限", fontWeight = FontWeight.Black)
                        }
                    }

                    SettingSwitchRow(
                        icon = Icons.Filled.Sync,
                        title = "GitHub 新版本即時推送",
                        subtitle = "偵測到 lcylcylcy-lcy/218FS 更新時自動同步並通知",
                        checked = prefs.notifyGitHubUpdates,
                        onCheckedChange = onSetNotifyGitHub,
                        tag = "switch_notify_github"
                    )
                    SettingSwitchRow(
                        icon = Icons.Filled.Update,
                        title = "無盡榜首異動通知",
                        subtitle = "全服計時/生存賽第一名易主時推播提醒",
                        checked = prefs.notifyLeaderboard,
                        onCheckedChange = onSetNotifyLeaderboard,
                        tag = "switch_notify_lb"
                    )
                    SettingSwitchRow(
                        icon = Icons.Filled.NotificationsActive,
                        title = "每日任務重置前＆活動提醒",
                        subtitle = "台灣時間 00:00 重置前提醒未領委託、聖誕雪特與限定活動",
                        checked = prefs.notifyDailyEvents,
                        onCheckedChange = onSetNotifyEvents,
                        tag = "switch_notify_events"
                    )

                    Text("每日重置前提醒時間（台灣時間）", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(20 to "20:00", 21 to "21:00", 22 to "22:00", 23 to "23:00").forEach { (hr, label) ->
                            FilterChip(
                                selected = prefs.dailyReminderHour == hr,
                                onClick = { onSetDailyReminderHour(hr) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                ),
                                modifier = Modifier.testTag("chip_reminder_hour_$hr")
                            )
                        }
                    }

                    Text("背景自動追更週期", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15 to "15 分", 60 to "1 小時", 360 to "6 小時").forEach { (mins, label) ->
                            FilterChip(
                                selected = prefs.autoSyncIntervalMinutes == mins,
                                onClick = { onSetSyncInterval(mins) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StarGold.copy(alpha = 0.22f),
                                    selectedLabelColor = StarGold
                                ),
                                modifier = Modifier.testTag("chip_interval_$mins")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSendTestNotification,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_send_test_notif")
                        ) {
                            Text("測試更新推送", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onSendDailyEventReminderTest,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_send_daily_event_notif")
                        ) {
                            Text("測試每日／活動提醒", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. App-Exclusive Native Enhancements & Scene Haptics
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StarSeaSurfaceElevated),
                border = BorderStroke(1.dp, StarSeaOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "手遊專屬原生增強",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan
                    )
                    SettingSwitchRow(
                        icon = Icons.Filled.Visibility,
                        title = "戰鬥中螢幕恆亮",
                        subtitle = "進行關卡或無盡模式時防止手機自動休眠",
                        checked = prefs.keepScreenOnInBattle,
                        onCheckedChange = onSetKeepScreenOn,
                        tag = "switch_keep_screen_on"
                    )
                    SettingSwitchRow(
                        icon = Icons.Filled.Fullscreen,
                        title = "沉浸式全螢幕",
                        subtitle = "隱藏 Android 狀態列與導覽列，獲得滿版視角",
                        checked = prefs.immersiveFullscreen,
                        onCheckedChange = onSetImmersive,
                        tag = "switch_immersive"
                    )
                    SettingSwitchRow(
                        icon = Icons.Filled.Vibration,
                        title = "進階場景觸覺震動回饋",
                        subtitle = "針對 UR 抽卡、Boss 警報、升級三選一與角色受傷提供專屬震動節奏",
                        checked = prefs.hapticsEnabled,
                        onCheckedChange = onSetHaptics,
                        tag = "switch_haptics"
                    )
                    if (prefs.hapticsEnabled) {
                        Text("試震場景節奏", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "gacha_ur" to "UR金光",
                                "boss_warning" to "Boss警報",
                                "level_up" to "升級",
                                "hurt" to "受傷"
                            ).forEach { (scene, label) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onPreviewHapticScene(scene) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("chip_haptic_$scene")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Share Stats & Save JSON Backup / Restore
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StarSeaSurfaceElevated),
                border = BorderStroke(1.dp, StarSeaOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "玩家戰績分享 & 存檔備份",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = VioletMythic
                    )
                    Text(
                        text = "目前角色名片：${currentSaveSummary.nickname.ifBlank { "218 探險家" }} · 金幣 ${currentSaveSummary.coins} · 奶鼠 ${currentSaveSummary.milkMice} · 總擊殺 ${currentSaveSummary.totalKills}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    HorizontalDivider(color = StarSeaOutline.copy(alpha = 0.5f))

                    Button(
                        onClick = {
                            val msg = buildString {
                                append("我在 218FS（218 家族倖存者）")
                                if (currentSaveSummary.nickname.isNotBlank()) {
                                    append("以【${currentSaveSummary.nickname}】")
                                }
                                append("累計擊殺 ${currentSaveSummary.totalKills} 隻敵人，最長存活 ${currentSaveSummary.bestTime} 秒！")
                                append("\n一起來挑戰：https://lcylcylcy-lcy.github.io/218FS/")
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "218FS 戰績分享")
                                putExtra(Intent.EXTRA_TEXT, msg)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "分享 218FS 戰績"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StarSeaVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_share_stats")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("分享我的 218FS 戰績", fontWeight = FontWeight.Black)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onExportSaveJson { json ->
                                    if (json.isBlank()) {
                                        onShowMessage("尚未產生遊戲存檔，請先進入遊戲一下再匯出")
                                    } else {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("218fs_save_json", json))
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "218FS 本地存檔備份")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(send, "備份 218FS 存檔 JSON"))
                                        }
                                        onShowMessage("已複製存檔 JSON 並開啟分享備份！")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_export_save")
                        ) {
                            Text("匯出存檔", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (!text.trim().startsWith("{")) {
                                    onShowMessage("剪貼簿中沒有有效的 218FS 存檔 JSON")
                                } else {
                                    onImportSaveJson(text) { ok ->
                                        if (ok) {
                                            onShowMessage("存檔還原成功！正在重新載入遊戲")
                                            onDismiss()
                                        } else {
                                            onShowMessage("存檔 JSON 格式無效，無法還原")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_import_save")
                        ) {
                            Icon(Icons.Filled.ContentPasteGo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("貼上還原", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
