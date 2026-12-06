package com.example.web

import android.content.Context
import android.webkit.WebResourceResponse
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.StandardCharsets

data class OtaSyncResult(
    val updated: Boolean,
    val activeSha: String,
    val fileCount: Int,
    val error: String? = null
)

class WebBundleManager(private val context: Context) {

    private val otaRoot = File(context.filesDir, "web_ota")
    private val activeDir = File(otaRoot, "active")
    private val stagingDir = File(otaRoot, "staging")

    fun getActiveOtaSha(): String {
        val shaFile = File(activeDir, "ota_sha.txt")
        return if (shaFile.exists()) shaFile.readText(StandardCharsets.UTF_8).trim() else ""
    }

    fun isUsingOtaBundle(): Boolean {
        return File(activeDir, "index.html").exists() && File(activeDir, "game.js").exists()
    }

    fun getActiveOtaFileCount(): Int {
        if (!activeDir.exists()) return 0
        return activeDir.walkTopDown().count { it.isFile && it.name != "ota_sha.txt" }
    }

    fun clearOtaBundle() {
        otaRoot.deleteRecursively()
    }

    fun syncWebBundleFromGitHub(http: OkHttpClient, targetSha: String): OtaSyncResult {
        return runCatching {
            val branchOrSha = targetSha.ifBlank { "main" }
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            val baseFiles = listOf(
                "index.html" to "index.html",
                "public/game.js" to "game.js",
                "public/style.css" to "style.css",
                "public/xmas-event-2026.js" to "xmas-event-2026.js",
                "public/xmas-event-2026.css" to "xmas-event-2026.css",
                "public/cloud-config.js" to "cloud-config.js"
            )

            var downloaded = 0
            val discoveredAssets = linkedSetOf(
                "assets/donggua.png",
                "assets/xiyuxu.png"
            )

            for ((remotePath, localRelPath) in baseFiles) {
                val url = "https://raw.githubusercontent.com/lcylcylcy-lcy/218FS/$branchOrSha/$remotePath"
                val bytes = downloadBytes(http, url)
                    ?: error("下載 $remotePath 失敗")
                val dest = File(stagingDir, localRelPath)
                dest.parentFile?.mkdirs()
                dest.writeBytes(bytes)
                downloaded++

                if (localRelPath.endsWith(".js") || localRelPath.endsWith(".html")) {
                    val text = String(bytes, StandardCharsets.UTF_8)
                    Regex("""(?:\./|public/)(assets/[A-Za-z0-9_./-]+\.(?:png|jpg|jpeg|webp|svg|gif))""")
                        .findAll(text)
                        .forEach { m -> discoveredAssets.add(m.groupValues[1]) }
                }
            }

            for (assetRel in discoveredAssets) {
                val url = "https://raw.githubusercontent.com/lcylcylcy-lcy/218FS/$branchOrSha/public/$assetRel"
                val bytes = downloadBytes(http, url)
                if (bytes != null && bytes.isNotEmpty()) {
                    val dest = File(stagingDir, assetRel)
                    dest.parentFile?.mkdirs()
                    dest.writeBytes(bytes)
                    downloaded++
                }
            }

            val indexFile = File(stagingDir, "index.html")
            val gameFile = File(stagingDir, "game.js")
            if (!indexFile.exists() || indexFile.length() < 1000 || !gameFile.exists() || gameFile.length() < 10_000) {
                error("同步檔案完整性驗證失敗")
            }

            File(stagingDir, "ota_sha.txt").writeText(targetSha.take(7), StandardCharsets.UTF_8)

            val backupDir = File(otaRoot, "backup")
            if (backupDir.exists()) backupDir.deleteRecursively()
            if (activeDir.exists()) {
                activeDir.renameTo(backupDir)
            }
            if (!stagingDir.renameTo(activeDir)) {
                if (backupDir.exists()) backupDir.renameTo(activeDir)
                error("套用新版本檔案失敗")
            }
            if (backupDir.exists()) backupDir.deleteRecursively()

            OtaSyncResult(
                updated = true,
                activeSha = targetSha.take(7),
                fileCount = downloaded
            )
        }.getOrElse { err ->
            runCatching { stagingDir.deleteRecursively() }
            OtaSyncResult(
                updated = false,
                activeSha = getActiveOtaSha(),
                fileCount = getActiveOtaFileCount(),
                error = err.message
            )
        }
    }

    private fun downloadBytes(http: OkHttpClient, url: String): ByteArray? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "218FS-Android")
            .build()
        return http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            resp.body?.bytes()
        }
    }

    fun openWebResource(rawPath: String): WebResourceResponse? {
        val normalized = rawPath.trimStart('/').removePrefix("public/").ifBlank { "index.html" }

        // Stub out Vite dev TypeScript import in favor of preloaded public/cloud-config.js Cloud218
        if (normalized == "src/cloudBridge.ts") {
            val stub = "/* Cloud218 provided by cloud-config.js */\n"
            return WebResourceResponse(
                "application/javascript",
                "UTF-8",
                ByteArrayInputStream(stub.toByteArray(StandardCharsets.UTF_8))
            )
        }

        // Always serve our bundled native Android bridge
        if (normalized == "android-native-bridge.js") {
            val stream = runCatching { context.assets.open("web/android-native-bridge.js") }.getOrNull()
                ?: return null
            return WebResourceResponse("application/javascript", "UTF-8", stream)
        }

        val mime = guessMimeType(normalized)
        val encoding = if (isTextMime(mime)) "UTF-8" else null

        if (normalized == "index.html") {
            val htmlBytes = readFileOrAssetBytes("index.html") ?: return null
            val html = injectNativeBridge(String(htmlBytes, StandardCharsets.UTF_8))
            return WebResourceResponse(
                "text/html",
                "UTF-8",
                ByteArrayInputStream(html.toByteArray(StandardCharsets.UTF_8))
            )
        }

        val stream = openOtaOrAssetStream(normalized) ?: return null
        return WebResourceResponse(mime, encoding, stream)
    }

    private fun readFileOrAssetBytes(relPath: String): ByteArray? {
        val otaFile = safeOtaFile(relPath)
        if (otaFile != null && otaFile.exists() && otaFile.isFile) {
            return runCatching { otaFile.readBytes() }.getOrNull()
        }
        return runCatching {
            context.assets.open("web/$relPath").use { it.readBytes() }
        }.getOrNull()
    }

    private fun openOtaOrAssetStream(relPath: String): InputStream? {
        val otaFile = safeOtaFile(relPath)
        if (otaFile != null && otaFile.exists() && otaFile.isFile) {
            return runCatching { otaFile.inputStream() }.getOrNull()
        }
        return runCatching { context.assets.open("web/$relPath") }.getOrNull()
    }

    private fun safeOtaFile(relPath: String): File? {
        if (relPath.contains("..")) return null
        val candidate = File(activeDir, relPath)
        val baseCanonical = runCatching { activeDir.canonicalPath }.getOrNull() ?: return null
        val targetCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        return if (targetCanonical.startsWith(baseCanonical)) candidate else null
    }

    private fun injectNativeBridge(html: String): String {
        val scriptTag = """<script src="/android-native-bridge.js"></script>"""
        if (html.contains("android-native-bridge.js")) return html
        val idx = html.lastIndexOf("</body>", ignoreCase = true)
        return if (idx >= 0) {
            html.substring(0, idx) + scriptTag + "\n" + html.substring(idx)
        } else {
            html + "\n" + scriptTag
        }
    }

    private fun guessMimeType(path: String): String {
        val lower = path.lowercase()
        return when {
            lower.endsWith(".html") || lower.endsWith(".htm") -> "text/html"
            lower.endsWith(".js") || lower.endsWith(".mjs") -> "application/javascript"
            lower.endsWith(".css") -> "text/css"
            lower.endsWith(".json") -> "application/json"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".svg") -> "image/svg+xml"
            lower.endsWith(".gif") -> "image/gif"
            lower.endsWith(".woff2") -> "font/woff2"
            lower.endsWith(".ttf") -> "font/ttf"
            else -> "application/octet-stream"
        }
    }

    private fun isTextMime(mime: String): Boolean =
        mime.startsWith("text/") || mime == "application/javascript" || mime == "application/json" || mime == "image/svg+xml"
}
