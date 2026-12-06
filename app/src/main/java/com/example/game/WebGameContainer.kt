package com.example.game

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.RetroSynthAudio
import com.example.web.WebBundleManager
import org.json.JSONObject

private const val GAME_ENTRY_URL = "https://appassets.androidplatform.net/index.html"
private const val GAME_ASSET_HOST = "appassets.androidplatform.net"

@Stable
class WebGameController {
    internal var webView: WebView? by mutableStateOf(null)
    private var lastTopCss: Int = 0
    private var lastBottomCss: Int = 0
    private var lastImmersive: Boolean = false

    fun reload() {
        webView?.loadUrl(GAME_ENTRY_URL)
    }

    fun updateInsets(topCss: Int, bottomCss: Int) {
        lastTopCss = topCss
        lastBottomCss = bottomCss
        webView?.evaluateJavascript(
            "window.__setAndroidInsets && window.__setAndroidInsets($topCss, $bottomCss);",
            null
        )
    }

    fun updateImmersiveState(active: Boolean) {
        lastImmersive = active
        webView?.evaluateJavascript(
            "window.__onAndroidImmersiveChanged && window.__onAndroidImmersiveChanged(${if (active) "true" else "false"});",
            null
        )
    }

    internal fun syncLatestBridgeState() {
        updateInsets(lastTopCss, lastBottomCss)
        updateImmersiveState(lastImmersive)
    }

    fun handleBack(onAtMenu: () -> Unit) {
        val wv = webView
        if (wv == null) {
            onAtMenu()
            return
        }
        wv.evaluateJavascript(
            "(window.__androidHandleBack ? window.__androidHandleBack() : 'AT_MENU')"
        ) { rawResult ->
            val cleaned = rawResult?.trim('"') ?: "AT_MENU"
            if (cleaned != "HANDLED") {
                onAtMenu()
            }
        }
    }

    fun exportSaveJson(onResult: (String) -> Unit) {
        val wv = webView
        if (wv == null) {
            onResult("")
            return
        }
        wv.evaluateJavascript("(window.__androidExportSave ? window.__androidExportSave() : '')") { raw ->
            val unescaped = runCatching {
                if (raw == null || raw == "null") "" else JSONObject("{\"v\":$raw}").optString("v", "")
            }.getOrDefault("")
            onResult(unescaped)
        }
    }

    fun importSaveJson(jsonStr: String, onResult: (Boolean) -> Unit) {
        val wv = webView
        if (wv == null) {
            onResult(false)
            return
        }
        val quoted = JSONObject.quote(jsonStr)
        wv.evaluateJavascript("(window.__androidImportSave ? window.__androidImportSave($quoted) : false)") { res ->
            onResult(res?.trim() == "true")
        }
    }
}

private class Android218JsBridge(
    private val context: Context,
    private val audio: RetroSynthAudio,
    private val onToggleImmersive: () -> Unit,
    private val onSetBattleActive: (Boolean) -> Unit,
    private val onSaveUpdated: (String) -> Unit,
    private val onOpenConsole: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun haptic(style: String?) {
        audio.hapticPulse(style ?: "light")
    }

    @JavascriptInterface
    fun toggleImmersive() {
        mainHandler.post { onToggleImmersive() }
    }

    @JavascriptInterface
    fun setBattleActive(active: Boolean) {
        mainHandler.post { onSetBattleActive(active) }
    }

    @JavascriptInterface
    fun onSaveUpdated(rawJson: String?) {
        val raw = rawJson ?: return
        mainHandler.post { onSaveUpdated(raw) }
    }

    @JavascriptInterface
    fun shareText(title: String?, text: String?) {
        mainHandler.post {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title ?: "218 家族倖存者")
                putExtra(Intent.EXTRA_TEXT, text ?: "來玩 218FS — 218 家族倖存者！")
            }
            val chooser = Intent.createChooser(sendIntent, title ?: "分享 218FS 戰績").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }
        }
    }

    @JavascriptInterface
    fun openNativeConsole() {
        mainHandler.post { onOpenConsole() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebGameContainer(
    controller: WebGameController,
    webBundleManager: WebBundleManager,
    audio: RetroSynthAudio,
    immersiveFullscreen: Boolean,
    onToggleImmersive: () -> Unit,
    onSetBattleActive: (Boolean) -> Unit,
    onSaveUpdated: (String) -> Unit,
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val insets = WindowInsets.safeDrawing
    val topCss = remember(insets, density) {
        (insets.getTop(density) / density.density).toInt().coerceAtLeast(0)
    }
    val bottomCss = remember(insets, density) {
        (insets.getBottom(density) / density.density).toInt().coerceAtLeast(0)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller.webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> controller.webView?.onResume()
                Lifecycle.Event.ON_PAUSE -> controller.webView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(topCss, bottomCss) {
        controller.updateInsets(topCss, bottomCss)
    }

    LaunchedEffect(immersiveFullscreen) {
        controller.updateImmersiveState(immersiveFullscreen)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(0xFF08112B.toInt())
                    overScrollMode = View.OVER_SCROLL_NEVER
                    isHapticFeedbackEnabled = false
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mediaPlaybackRequiresUserGesture = false
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    }

                    addJavascriptInterface(
                        Android218JsBridge(
                            context = ctx,
                            audio = audio,
                            onToggleImmersive = onToggleImmersive,
                            onSetBattleActive = onSetBattleActive,
                            onSaveUpdated = onSaveUpdated,
                            onOpenConsole = onOpenConsole
                        ),
                        "Android218"
                    )

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val uri = request?.url ?: return null
                            if (uri.host == GAME_ASSET_HOST) {
                                return webBundleManager.openWebResource(uri.path ?: "/index.html")
                            }
                            return null
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri: Uri = request?.url ?: return false
                            if (uri.host == GAME_ASSET_HOST) return false
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                ctx.startActivity(intent)
                            }
                            return true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            controller.syncLatestBridgeState()
                        }
                    }

                    controller.webView = this
                    loadUrl(GAME_ENTRY_URL)
                }
            },
            onRelease = { wv ->
                if (controller.webView === wv) {
                    controller.webView = null
                }
                wv.stopLoading()
                wv.removeJavascriptInterface("Android218")
                wv.destroy()
            }
        )
    }
}
