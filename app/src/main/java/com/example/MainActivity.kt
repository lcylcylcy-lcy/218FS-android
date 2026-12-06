package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.RetroSynthAudio
import com.example.game.WebGameContainer
import com.example.game.WebGameController
import com.example.notifications.NotificationHelper
import com.example.ui.MainViewModel
import com.example.ui.screens.AppConsoleSheet
import com.example.ui.screens.DraggableConsolePill
import com.example.ui.theme.Family218Theme
import com.example.ui.theme.StarSeaVoid
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var deepLinkTab by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkTab = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)

        val app = application as App218FS
        val audio = RetroSynthAudio(applicationContext)
        val mainViewModel = MainViewModel(
            appContext = applicationContext,
            repository = app.gameRepository,
            prefs = app.preferencesManager,
            audio = audio
        )

        setContent {
            Family218Theme {
                App218Root(
                    mainViewModel = mainViewModel,
                    initialDeepLinkTab = deepLinkTab,
                    onConsumeDeepLink = { deepLinkTab = null },
                    onExitApp = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deepLinkTab = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)
    }
}

@Composable
fun App218Root(
    mainViewModel: MainViewModel,
    initialDeepLinkTab: String?,
    onConsumeDeepLink: () -> Unit,
    onExitApp: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val save by mainViewModel.saveState.collectAsStateWithLifecycle()
    val prefs by mainViewModel.appPrefs.collectAsStateWithLifecycle()
    val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
    val gitHubSync by mainViewModel.gitHubSyncState.collectAsStateWithLifecycle()
    val isSyncingGitHub by mainViewModel.isSyncingGitHub.collectAsStateWithLifecycle()
    val inBattle by mainViewModel.inBattle.collectAsStateWithLifecycle()
    val isUsingOta by mainViewModel.isUsingOta.collectAsStateWithLifecycle()
    val otaActiveSha by mainViewModel.otaActiveSha.collectAsStateWithLifecycle()
    val pendingWebReloadSha by mainViewModel.pendingWebReloadSha.collectAsStateWithLifecycle()

    val webController = remember { WebGameController() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showConsoleSheet by remember { mutableStateOf(false) }
    var consoleInitialTab by remember { mutableIntStateOf(0) }
    var containerWidthPx by remember { mutableIntStateOf(1080) }
    var containerHeightPx by remember { mutableIntStateOf(1920) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mainViewModel.sendTestNotification()
        }
    }

    LaunchedEffect(initialDeepLinkTab) {
        when (initialDeepLinkTab) {
            "profile" -> {
                consoleInitialTab = 0
                showConsoleSheet = true
                onConsumeDeepLink()
            }
            "hub" -> {
                consoleInitialTab = 1
                showConsoleSheet = true
                onConsumeDeepLink()
            }
        }
    }

    LaunchedEffect(Unit) {
        mainViewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        mainViewModel.reloadWebEvents.collect {
            webController.reload()
        }
    }

    // Request notification permission once on Android 13+
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Native keep-screen-on during battle
    LaunchedEffect(prefs.keepScreenOnInBattle, inBattle) {
        view.keepScreenOn = prefs.keepScreenOnInBattle && inBattle
    }

    // Native immersive fullscreen control
    LaunchedEffect(prefs.immersiveFullscreen) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (prefs.immersiveFullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler {
        if (showConsoleSheet) {
            showConsoleSheet = false
            return@BackHandler
        }
        webController.handleBack {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs <= 2000L) {
                onExitApp()
            } else {
                lastBackPressMs = now
                scope.launch {
                    snackbarHostState.showSnackbar("再按一次返回鍵退出 218FS")
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StarSeaVoid)
            .onSizeChanged { size ->
                containerWidthPx = size.width
                containerHeightPx = size.height
            }
    ) {
        WebGameContainer(
            controller = webController,
            webBundleManager = mainViewModel.repository.webBundleManager,
            audio = mainViewModel.audio,
            immersiveFullscreen = prefs.immersiveFullscreen,
            onToggleImmersive = { mainViewModel.toggleImmersiveFullscreen() },
            onSetBattleActive = { mainViewModel.setBattleActive(it) },
            onSaveUpdated = { mainViewModel.onWebSaveUpdated(it) },
            onOpenConsole = {
                consoleInitialTab = 0
                showConsoleSheet = true
            },
            modifier = Modifier.fillMaxSize()
        )

        DraggableConsolePill(
            inBattle = inBattle,
            hasPendingUpdate = pendingWebReloadSha != null,
            isSyncing = isSyncingGitHub,
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            onClick = {
                mainViewModel.audio.click()
                consoleInitialTab = if (pendingWebReloadSha != null) 0 else 1
                showConsoleSheet = true
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }

    if (showConsoleSheet) {
        val currentSummary = remember(save) {
            mainViewModel.parseCurrentWebSaveSummary() ?: save
        }
        AppConsoleSheet(
            initialTab = consoleInitialTab,
            prefs = prefs,
            gitHubSync = gitHubSync,
            isOnline = isOnline,
            isSyncingGitHub = isSyncingGitHub,
            isUsingOta = isUsingOta,
            otaActiveSha = otaActiveSha,
            pendingWebReloadSha = pendingWebReloadSha,
            currentSaveSummary = currentSummary,
            onDismiss = { showConsoleSheet = false },
            onCheckGitHubNow = {
                mainViewModel.checkGitHubNow(
                    silent = false,
                    forceWebSync = true,
                    autoReloadIfUpdated = true
                )
            },
            onApplyPendingReload = { mainViewModel.applyPendingReload() },
            onReloadWebView = { mainViewModel.requestWebReload() },
            onResetToBundled = { mainViewModel.resetToBundledWeb() },
            onSetSyncInterval = { mainViewModel.setSyncInterval(it) },
            onSetDailyReminderHour = { mainViewModel.setDailyReminderHour(it) },
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onSendTestNotification = { mainViewModel.sendTestNotification() },
            onSendDailyEventReminderTest = { mainViewModel.sendDailyEventReminderTest(currentSummary) },
            onSetNotifyGitHub = { mainViewModel.setNotifyGitHub(it) },
            onSetNotifyEvents = { mainViewModel.setNotifyEvents(it) },
            onSetNotifyLeaderboard = { mainViewModel.setNotifyLeaderboard(it) },
            onSetKeepScreenOn = { mainViewModel.setKeepScreenOnInBattle(it) },
            onSetImmersive = { mainViewModel.setImmersiveFullscreen(it) },
            onSetHaptics = { mainViewModel.setHapticsEnabled(it) },
            onPreviewHapticScene = { mainViewModel.previewHapticScene(it) },
            onExportSaveJson = { cb -> webController.exportSaveJson(cb) },
            onImportSaveJson = { json, cb -> webController.importSaveJson(json, cb) },
            onShowMessage = { msg -> mainViewModel.emitSnackbar(msg) }
        )
    }
}
