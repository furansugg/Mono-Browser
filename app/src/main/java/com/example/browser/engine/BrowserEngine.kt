package com.example.browser.engine

import android.graphics.Bitmap
import android.net.Uri
import android.util.Patterns
import com.example.browser.extensions.TocHeading
import com.example.browser.privacy.PrivacyUrlSanitizer
import com.example.browser.storage.BrowserPreferencesState

data class EngineTabRuntimeState(
    val url: String = "",
    val title: String = "New Tab",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecureHttps: Boolean = false,
    val favicon: Bitmap? = null,
    val desktopMode: Boolean = false,
    val findActiveMatchIndex: Int = 0,
    val findTotalMatches: Int = 0,
    val errorDescription: String? = null,
    val loadDurationMs: Long = 0L,
    val requestCount: Int = 0,
    val articleDetected: Boolean = false,
    val isTranslated: Boolean = false,
    val isTranslating: Boolean = false,
    val translatedLanguage: String? = null,
)

data class EngineDownloadRequest(
    val url: String,
    val userAgent: String,
    val contentDisposition: String?,
    val mimeType: String?,
    val contentLength: Long,
    val pageUrl: String = "",
    val pageTitle: String = "",
    val cookieHeader: String = "",
)

data class PendingSitePermission(
    val host: String,
    val permissions: List<SiteCapability>,
    val onResult: (Boolean) -> Unit,
)

data class PendingExternalRedirect(
    val url: String,
    val scheme: String,
    val onAllow: () -> Unit,
)

enum class SiteCapability {
    CAMERA,
    MICROPHONE,
    LOCATION,
}

data class ReaderArticle(
    val title: String,
    val byline: String,
    val siteName: String,
    val paragraphs: List<String>,
    val estimatedMinutes: Int,
)

interface EngineSession {
    val tabId: String
    val isPrivate: Boolean
    fun loadUrl(url: String)
    fun reload()
    fun stopLoading()
    fun goBack()
    fun goForward()
    fun setDesktopMode(enabled: Boolean)
    fun findInPage(query: String)
    fun findNext(forward: Boolean)
    fun clearFindInPage()
    fun extractReaderArticle(onResult: (ReaderArticle?) -> Unit)
    fun extractTableOfContents(onResult: (List<TocHeading>) -> Unit)
    fun scrollToTocIndex(index: Int)
    fun saveWebArchive(filePath: String, onSaved: (String?) -> Unit)
    fun runJavaScript(script: String, onResult: (String?) -> Unit)
    fun applySettings(prefs: BrowserPreferencesState)
    fun destroy()
}

object BrowserUrlUtils {
    private val IP_PATTERN = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")

    fun resolveInput(input: String, prefs: BrowserPreferencesState): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("mono://") || trimmed.startsWith("file://")) return trimmed

        val lower = trimmed.lowercase()
        var resolved = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            if (prefs.httpsFirstEnabled && lower.startsWith("http://") && !isLocalHost(lower)) {
                "https://" + trimmed.substring(7)
            } else {
                trimmed
            }
        } else if (!trimmed.contains(' ') &&
            (Patterns.WEB_URL.matcher(trimmed).matches() || IP_PATTERN.matches(trimmed) || trimmed.startsWith("localhost"))
        ) {
            val scheme = if (prefs.httpsFirstEnabled && !isLocalHost(lower)) "https://" else "http://"
            "$scheme$trimmed"
        } else {
            prefs.buildSearchUrl(trimmed)
        }

        if ("plugin_amp_declutter" in prefs.enabledPluginIds) {
            resolved = PrivacyUrlSanitizer.unwrapRedirectAndAmp(resolved)
        }
        if (prefs.stripTrackingParams) {
            resolved = PrivacyUrlSanitizer.stripTrackingParameters(resolved).cleanedUrl
        }
        return resolved
    }

    fun extractHost(url: String): String {
        if (url.isBlank()) return ""
        return runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
    }

    fun formatDisplayUrl(url: String): String {
        if (url.isBlank()) return ""
        if (url.startsWith("file://")) return url.substringAfterLast("/")
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return url
        val host = uri.host?.removePrefix("www.") ?: return url
        val path = uri.encodedPath?.takeIf { it != "/" }.orEmpty()
        return "$host$path"
    }

    private fun isLocalHost(urlOrHost: String): Boolean {
        val clean = urlOrHost.removePrefix("http://").removePrefix("https://").substringBefore("/")
        return clean.startsWith("localhost") || clean.startsWith("127.0.0.1") || clean.startsWith("10.") || clean.startsWith("192.168.")
    }
}
