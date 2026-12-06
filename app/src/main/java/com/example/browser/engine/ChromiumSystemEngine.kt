package com.example.browser.engine

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ProfileStore
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.browser.adblock.AdBlockEngine
import com.example.browser.adblock.ResourceType
import com.example.browser.extensions.MonoAddonRegistry
import com.example.browser.extensions.TocHeading
import com.example.browser.filger.FilgerMediaSniffer
import com.example.browser.privacy.PrivacyUrlSanitizer
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.PermissionState
import com.example.browser.storage.SitePermissionDao
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.ceil

/**
 * Chromium-backed Android System WebView engine adapter.
 *
 * Architecture Note:
 * Compiling upstream Chromium/Cromite from C++ source (depot_tools/gn/ninja) is not supported inside
 * a standalone Gradle-only Android build environment, and Google's WebLayer artifact is deprecated.
 * Mono isolates all engine interactions behind [EngineSession] so this Chromium-backed WebView +
 * AndroidX WebKit adapter powers real Blink/V8 rendering, network interception, and sandboxed
 * Mono Plugins/Extensions today while remaining cleanly replaceable.
 */
class ChromiumWebViewPool(
    private val context: Context,
    private val adBlockEngine: AdBlockEngine,
    private val sitePermissionDao: SitePermissionDao,
    private val scope: CoroutineScope,
    private val getPrefs: () -> BrowserPreferencesState,
    private val onStateUpdate: (tabId: String, (EngineTabRuntimeState) -> EngineTabRuntimeState) -> Unit,
    private val onPageCommitted: (tabId: String, url: String, title: String, isPrivate: Boolean) -> Unit,
    private val onDownloadRequested: (EngineDownloadRequest) -> Unit,
    private val onPermissionPrompt: (PendingSitePermission) -> Unit,
    private val onExternalRedirectPrompt: (PendingExternalRedirect) -> Unit,
    private val onPopupBlocked: (url: String?) -> Unit,
    private val onFileChooserRequested: (ValueCallback<Array<Uri>>?, Array<String>) -> Unit,
    private val onOpenInNewTab: (url: String, isPrivate: Boolean) -> Unit,
    private val onPageFinishedForTranslate: (tabId: String, url: String) -> Unit = { _, _ -> },
    private val onScrollDirectionChanged: (tabId: String, hideChrome: Boolean) -> Unit = { _, _ -> },
    private val onMainPageNavigationStarted: (tabId: String, url: String) -> Unit = { _, _ -> },
    private val onNetworkRequestObserved: (tabId: String, url: String, headers: Map<String, String>?, pageUrl: String, pageTitle: String, cookieHeader: String) -> Unit = { _, _, _, _, _, _ -> },
    private val onDomMediaObserved: (tabId: String, url: String, category: String?, lang: String?, label: String?, pageUrl: String, pageTitle: String, userAgent: String, cookieHeader: String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
) {
    private val sessions = ConcurrentHashMap<String, ChromiumWebViewSession>()
    private val siteJsCache = ConcurrentHashMap<String, Boolean>()
    private val siteCookiesCache = ConcurrentHashMap<String, Boolean>()

    fun updateSitePolicySnapshots(
        jsMap: Map<String, Boolean>,
        thirdPartyCookiesMap: Map<String, Boolean>,
    ) {
        siteJsCache.clear()
        siteJsCache.putAll(jsMap)
        siteCookiesCache.clear()
        siteCookiesCache.putAll(thirdPartyCookiesMap)
    }

    fun isJavaScriptAllowedForHost(host: String): Boolean {
        if (!getPrefs().javaScriptEnabled) return false
        if (host.isBlank()) return true
        return siteJsCache[host.lowercase()] ?: true
    }

    fun areThirdPartyCookiesAllowedForHost(host: String): Boolean {
        if (!getPrefs().blockThirdPartyCookies) return true
        if (host.isBlank()) return false
        val lower = host.lowercase()
        siteCookiesCache[lower]?.let { return it }
        return isAuthIdentityHost(lower)
    }

    private fun isAuthIdentityHost(host: String): Boolean =
        host == "accounts.google.com" ||
            host.endsWith(".accounts.google.com") ||
            host == "accounts.youtube.com" ||
            host == "myaccount.google.com" ||
            host == "ogs.google.com" ||
            host == "login.microsoftonline.com" ||
            host == "login.live.com" ||
            host == "appleid.apple.com" ||
            host.endsWith(".auth0.com") ||
            host.endsWith(".okta.com")

    fun getOrCreateSession(
        tabId: String,
        profileId: String,
        isPrivate: Boolean,
        initialDesktopMode: Boolean,
    ): ChromiumWebViewSession {
        return sessions.getOrPut(tabId) {
            ChromiumWebViewSession(
                context = context,
                pool = this,
                tabId = tabId,
                profileId = profileId,
                isPrivate = isPrivate,
                initialDesktopMode = initialDesktopMode,
                adBlockEngine = adBlockEngine,
                sitePermissionDao = sitePermissionDao,
                scope = scope,
                getPrefs = getPrefs,
                onStateUpdate = { updater -> onStateUpdate(tabId, updater) },
                onPageCommitted = { url, title -> onPageCommitted(tabId, url, title, isPrivate) },
                onDownloadRequested = onDownloadRequested,
                onPermissionPrompt = onPermissionPrompt,
                onExternalRedirectPrompt = onExternalRedirectPrompt,
                onPopupBlocked = onPopupBlocked,
                onFileChooserRequested = onFileChooserRequested,
                onOpenInNewTab = { url -> onOpenInNewTab(url, isPrivate) },
                onPageFinishedForTranslate = { url -> onPageFinishedForTranslate(tabId, url) },
                onScrollDirectionChanged = { hide -> onScrollDirectionChanged(tabId, hide) },
                onMainPageNavigationStarted = { url -> onMainPageNavigationStarted(tabId, url) },
                onNetworkRequestObserved = { url, headers, pageUrl, pageTitle, cookie ->
                    onNetworkRequestObserved(tabId, url, headers, pageUrl, pageTitle, cookie)
                },
                onDomMediaObserved = { url, category, lang, label, pageUrl, pageTitle, ua, cookie ->
                    onDomMediaObserved(tabId, url, category, lang, label, pageUrl, pageTitle, ua, cookie)
                },
            )
        }
    }

    fun getSession(tabId: String): ChromiumWebViewSession? = sessions[tabId]

    fun applySettingsToAll(prefs: BrowserPreferencesState) {
        sessions.values.forEach { it.applySettings(prefs) }
    }

    fun destroySession(tabId: String) {
        sessions.remove(tabId)?.destroy()
    }

    fun clearAllBrowsingData(profileId: String, clearCookies: Boolean, clearCache: Boolean) {
        if (clearCookies) {
            val multiProfileSupported = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
            if (multiProfileSupported) {
                runCatching {
                    val webProfile = ProfileStore.getInstance().getProfile("mono_prof_$profileId")
                    webProfile?.cookieManager?.removeAllCookies(null)
                    webProfile?.cookieManager?.flush()
                    webProfile?.webStorage?.deleteAllData()
                }
            }
            if (!multiProfileSupported || profileId == "default") {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
            }
        }
        if (clearCache) {
            sessions.values.filter { it.profileId == profileId }.forEach { it.webView.clearCache(true) }
        }
    }

    fun deleteWebViewProfile(profileId: String) {
        if (profileId == "default") return
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            runCatching {
                ProfileStore.getInstance().deleteProfile("mono_prof_$profileId")
            }
        }
    }

    fun destroyAll() {
        sessions.values.forEach { it.destroy() }
        sessions.clear()
    }
}

class ChromiumWebViewSession(
    private val context: Context,
    private val pool: ChromiumWebViewPool,
    override val tabId: String,
    val profileId: String,
    override val isPrivate: Boolean,
    initialDesktopMode: Boolean,
    private val adBlockEngine: AdBlockEngine,
    private val sitePermissionDao: SitePermissionDao,
    private val scope: CoroutineScope,
    private val getPrefs: () -> BrowserPreferencesState,
    private val onStateUpdate: ((EngineTabRuntimeState) -> EngineTabRuntimeState) -> Unit,
    private val onPageCommitted: (url: String, title: String) -> Unit,
    private val onDownloadRequested: (EngineDownloadRequest) -> Unit,
    private val onPermissionPrompt: (PendingSitePermission) -> Unit,
    private val onExternalRedirectPrompt: (PendingExternalRedirect) -> Unit,
    private val onPopupBlocked: (url: String?) -> Unit,
    private val onFileChooserRequested: (ValueCallback<Array<Uri>>?, Array<String>) -> Unit,
    private val onOpenInNewTab: (url: String) -> Unit,
    private val onPageFinishedForTranslate: (url: String) -> Unit,
    private val onScrollDirectionChanged: (Boolean) -> Unit,
    private val onMainPageNavigationStarted: (url: String) -> Unit = {},
    private val onNetworkRequestObserved: (url: String, headers: Map<String, String>?, pageUrl: String, pageTitle: String, cookieHeader: String) -> Unit = { _, _, _, _, _ -> },
    private val onDomMediaObserved: (url: String, category: String?, lang: String?, label: String?, pageUrl: String, pageTitle: String, userAgent: String, cookieHeader: String) -> Unit = { _, _, _, _, _, _, _, _ -> },
) : EngineSession {

    val webView: WebView = WebView(context)
    private var desktopMode: Boolean = initialDesktopMode
    private val defaultUserAgent: String = sanitizeMobileUserAgent(WebSettings.getDefaultUserAgent(context))
    private val desktopUserAgent: String = buildDesktopUserAgent(defaultUserAgent)

    private val httpsFallbackTried = ConcurrentHashMap<String, Boolean>()
    @Volatile
    private var currentMainHost: String = ""
    @Volatile
    private var currentMainUrl: String = ""
    @Volatile
    private var currentMainTitle: String = ""
    @Volatile
    private var currentUserAgent: String = defaultUserAgent
    @Volatile
    private var pageLoadStartMs: Long = 0L
    private val pageRequestCounter = AtomicInteger(0)

    init {
        configureWebView()
        applySettings(getPrefs())
    }

    private fun activeCookieManager(): CookieManager {
        if (!isPrivate && WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            runCatching {
                return ProfileStore.getInstance().getOrCreateProfile("mono_prof_$profileId").cookieManager
            }
        }
        return CookieManager.getInstance()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        if (!isPrivate && WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            runCatching {
                val webProfileName = "mono_prof_$profileId"
                ProfileStore.getInstance().getOrCreateProfile(webProfileName)
                WebViewCompat.setProfile(webView, webProfileName)
            }
        }
        webView.apply {
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(0xFF101010.toInt())
            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                if (scrollY <= 16) {
                    onScrollDirectionChanged(false)
                } else {
                    val delta = scrollY - oldScrollY
                    if (delta > 18 && scrollY > 72) {
                        onScrollDirectionChanged(true)
                    } else if (delta < -14) {
                        onScrollDirectionChanged(false)
                    }
                }
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = !isPrivate
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mediaPlaybackRequiresUserGesture = true
                allowFileAccess = true // Needed to view locally archived .mhtml files via file://
                allowContentAccess = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = false
                if (isPrivate) {
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = false
                }
            }

            if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
                runCatching {
                    WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
                }
            }

            setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
                if (isDoneCounting) {
                    onStateUpdate {
                        it.copy(
                            findActiveMatchIndex = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0,
                            findTotalMatches = numberOfMatches,
                        )
                    }
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
                if (!url.isNullOrBlank()) {
                    val cookie = runCatching { activeCookieManager().getCookie(url).orEmpty() }.getOrDefault("")
                    onDownloadRequested(
                        EngineDownloadRequest(
                            url = url,
                            userAgent = userAgent ?: currentUserAgent,
                            contentDisposition = contentDisposition,
                            mimeType = mimetype,
                            contentLength = contentLength,
                            pageUrl = currentMainUrl,
                            pageTitle = currentMainTitle,
                            cookieHeader = cookie,
                        )
                    )
                }
            }

            webViewClient = object : WebViewClient() {

                @SuppressLint("SetJavaScriptEnabled")
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    val prefs = getPrefs()

                    if (scheme == "http" || scheme == "https" || scheme == "file") {
                        var targetUrl = uri.toString()
                        val host = uri.host.orEmpty()

                        if (request.isForMainFrame) {
                            // Apply per-site JS & Cookie policies before navigation
                            view?.settings?.javaScriptEnabled = pool.isJavaScriptAllowedForHost(host)
                            activeCookieManager().setAcceptThirdPartyCookies(
                                webView,
                                !isPrivate && pool.areThirdPartyCookiesAllowedForHost(host),
                            )

                            if ("plugin_amp_declutter" in prefs.enabledPluginIds) {
                                val unwrapped = PrivacyUrlSanitizer.unwrapRedirectAndAmp(targetUrl)
                                if (unwrapped != targetUrl) {
                                    view?.loadUrl(unwrapped)
                                    return true
                                }
                            }

                            if (prefs.stripTrackingParams && !isAuthUrl(targetUrl)) {
                                val sanitized = PrivacyUrlSanitizer.stripTrackingParameters(targetUrl)
                                if (sanitized.strippedCount > 0) {
                                    targetUrl = sanitized.cleanedUrl
                                    view?.loadUrl(targetUrl)
                                    return true
                                }
                            }

                            if (prefs.httpsFirstEnabled && scheme == "http" && host.isNotBlank() &&
                                !isLocalHost(host) && httpsFallbackTried[targetUrl] != true
                            ) {
                                val upgraded = uri.buildUpon().scheme("https").build().toString()
                                view?.loadUrl(upgraded)
                                return true
                            }
                        }
                        return false
                    }

                    // External scheme handling: Strict plugin blocks silently, Redirect Guard asks user
                    if ("plugin_external_app_block" in prefs.enabledPluginIds) {
                        return true
                    }

                    val launchAction = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                        Unit
                    }

                    if (prefs.redirectGuardEnabled) {
                        onExternalRedirectPrompt(
                            PendingExternalRedirect(
                                url = uri.toString(),
                                scheme = scheme,
                                onAllow = launchAction,
                            )
                        )
                    } else {
                        launchAction()
                    }
                    return true
                }

                @SuppressLint("SetJavaScriptEnabled")
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    val safeUrl = url.orEmpty()
                    val previousUrl = currentMainUrl
                    currentMainUrl = safeUrl
                    currentMainHost = BrowserUrlUtils.extractHost(safeUrl)
                    if (safeUrl.isNotBlank() && safeUrl.substringBefore('#') != previousUrl.substringBefore('#')) {
                        onMainPageNavigationStarted(safeUrl)
                    }
                    pageLoadStartMs = System.currentTimeMillis()
                    pageRequestCounter.set(1)
                    adBlockEngine.resetTabStats(tabId)

                    // Ensure per-site JS & cookie isolation is enforced even on redirects
                    view?.settings?.javaScriptEnabled = pool.isJavaScriptAllowedForHost(currentMainHost)
                    activeCookieManager().setAcceptThirdPartyCookies(
                        webView,
                        !isPrivate && pool.areThirdPartyCookiesAllowedForHost(currentMainHost),
                    )

                    onStateUpdate {
                        it.copy(
                            url = safeUrl,
                            isLoading = true,
                            progress = 10,
                            isSecureHttps = safeUrl.startsWith("https://", ignoreCase = true),
                            canGoBack = view?.canGoBack() ?: false,
                            canGoForward = view?.canGoForward() ?: false,
                            errorDescription = null,
                            articleDetected = false,
                            isTranslated = false,
                            isTranslating = false,
                            translatedLanguage = null,
                        )
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val safeUrl = url.orEmpty()
                    currentMainUrl = safeUrl
                    currentMainHost = BrowserUrlUtils.extractHost(safeUrl)
                    val title = view?.title?.takeIf { it.isNotBlank() } ?: BrowserUrlUtils.formatDisplayUrl(safeUrl)
                    currentMainTitle = title
                    val prefs = getPrefs()
                    val elapsedMs = if (pageLoadStartMs > 0L) (System.currentTimeMillis() - pageLoadStartMs).coerceAtLeast(1L) else 0L
                    val reqCount = pageRequestCounter.get()

                    if (view != null && view.settings.javaScriptEnabled) {
                        if (prefs.antiFingerprintingEnabled || prefs.sendDoNotTrack) {
                            view.evaluateJavascript(buildPrivacyShimScript(prefs), null)
                        }
                        if (prefs.adBlockMasterEnabled && prefs.cosmeticFilteringEnabled) {
                            adBlockEngine.buildCosmeticInjectionScript(currentMainHost)?.let { script ->
                                view.evaluateJavascript(script, null)
                            }
                        }
                        // Inject enabled Mono Plugins & Extensions
                        MonoAddonRegistry.buildPageInjectionScript(prefs)?.let { addonScript ->
                            view.evaluateJavascript(addonScript, null)
                        }
                        // Auto-Reader Hint Plugin
                        if ("plugin_auto_reader_hint" in prefs.enabledPluginIds) {
                            view.evaluateJavascript(MonoAddonRegistry.SCRIPT_DETECT_ARTICLE) { res ->
                                val isArticle = res?.trim() == "true"
                                onStateUpdate { it.copy(articleDetected = isArticle) }
                            }
                        }
                    }

                    onStateUpdate {
                        it.copy(
                            url = safeUrl,
                            title = title,
                            isLoading = false,
                            progress = 100,
                            isSecureHttps = safeUrl.startsWith("https://", ignoreCase = true),
                            canGoBack = view?.canGoBack() ?: false,
                            canGoForward = view?.canGoForward() ?: false,
                            loadDurationMs = elapsedMs,
                            requestCount = reqCount,
                        )
                    }

                    if (safeUrl.startsWith("http://") || safeUrl.startsWith("https://")) {
                        onPageCommitted(safeUrl, title)
                        onPageFinishedForTranslate(safeUrl)
                        scanDomMedia()
                    }
                    if ((view?.scrollY ?: 0) <= 16) {
                        onScrollDirectionChanged(false)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    if (request?.isForMainFrame != true) return
                    val failedUrl = request.url?.toString().orEmpty()
                    val prefs = getPrefs()
                    if (prefs.httpsFirstEnabled && failedUrl.startsWith("https://")) {
                        val httpUrl = "http://" + failedUrl.removePrefix("https://")
                        if (httpsFallbackTried.putIfAbsent(httpUrl, true) == null) {
                            view?.loadUrl(httpUrl)
                            return
                        }
                    }
                    onStateUpdate {
                        it.copy(
                            isLoading = false,
                            errorDescription = error?.description?.toString() ?: "Unable to load page",
                        )
                    }
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    val req = request ?: return null
                    val reqUrl = req.url?.toString() ?: return null
                    pageRequestCounter.incrementAndGet()
                    if (req.isForMainFrame) {
                        val cookie = runCatching { activeCookieManager().getCookie(reqUrl).orEmpty() }.getOrDefault("")
                        onNetworkRequestObserved(reqUrl, req.requestHeaders, currentMainUrl.ifBlank { reqUrl }, currentMainTitle, cookie)
                        return null
                    }
                    val prefs = getPrefs()
                    val resourceType = inferResourceType(reqUrl, req.requestHeaders)
                    val decision = adBlockEngine.shouldBlockRequest(
                        tabId = tabId,
                        requestUrl = reqUrl,
                        pageHost = currentMainHost,
                        resourceType = resourceType,
                        masterEnabled = prefs.adBlockMasterEnabled,
                        trackerProtectionEnabled = prefs.trackerProtectionEnabled,
                    )
                    if (decision.blocked) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    val cookie = runCatching { activeCookieManager().getCookie(reqUrl).orEmpty() }.getOrDefault("")
                    onNetworkRequestObserved(reqUrl, req.requestHeaders, currentMainUrl, currentMainTitle, cookie)
                    return null
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onStateUpdate {
                        it.copy(
                            progress = newProgress,
                            isLoading = newProgress in 1..99,
                            canGoBack = view?.canGoBack() ?: it.canGoBack,
                            canGoForward = view?.canGoForward() ?: it.canGoForward,
                        )
                    }
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        currentMainTitle = title
                        onStateUpdate { it.copy(title = title) }
                    }
                }

                override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                    if (icon != null) {
                        onStateUpdate { it.copy(favicon = icon) }
                    }
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?,
                ) {
                    if (origin == null || callback == null) return
                    val host = BrowserUrlUtils.extractHost(origin).ifBlank { origin }
                    scope.launch(Dispatchers.IO) {
                        val saved = sitePermissionDao.getByHost(profileId, host)
                        if (saved?.location == PermissionState.BLOCK.name) {
                            launch(Dispatchers.Main) { callback.invoke(origin, false, false) }
                        } else {
                            onPermissionPrompt(
                                PendingSitePermission(host, listOf(SiteCapability.LOCATION)) { granted ->
                                    callback.invoke(origin, granted, false)
                                }
                            )
                        }
                    }
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    val req = request ?: return
                    val host = req.origin?.host?.lowercase().orEmpty()
                    val needed = mutableListOf<SiteCapability>()
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in req.resources) needed.add(SiteCapability.CAMERA)
                    if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in req.resources) needed.add(SiteCapability.MICROPHONE)
                    if (needed.isEmpty()) {
                        req.deny()
                        return
                    }
                    onPermissionPrompt(
                        PendingSitePermission(host, needed) { granted ->
                            if (granted) req.grant(req.resources) else req.deny()
                        }
                    )
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                ): Boolean {
                    val mimeTypes = fileChooserParams?.acceptTypes?.filter { it.isNotBlank() }?.toTypedArray()
                        ?: arrayOf("*/*")
                    onFileChooserRequested(filePathCallback, mimeTypes)
                    return true
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?,
                ): Boolean {
                    val hitTestResult = view?.hitTestResult
                    val extra = hitTestResult?.extra
                    if (getPrefs().popupGuardEnabled && !isUserGesture) {
                        onPopupBlocked(extra)
                        return false
                    }
                    if (!extra.isNullOrBlank()) {
                        onOpenInNewTab(extra)
                        return false
                    }
                    val transport = resultMsg?.obj as? WebView.WebViewTransport
                    if (transport != null) {
                        val dispatched = java.util.concurrent.atomic.AtomicBoolean(false)
                        val tempWebView = WebView(context)
                        tempWebView.webViewClient = object : WebViewClient() {
                            private fun forwardOnce(targetUrl: String?) {
                                if (!targetUrl.isNullOrBlank() && dispatched.compareAndSet(false, true)) {
                                    onOpenInNewTab(targetUrl)
                                    tempWebView.post {
                                        tempWebView.stopLoading()
                                        tempWebView.destroy()
                                    }
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                v: WebView?,
                                req: WebResourceRequest?,
                            ): Boolean {
                                forwardOnce(req?.url?.toString())
                                return true
                            }

                            override fun onPageStarted(
                                v: WebView?,
                                url: String?,
                                favicon: Bitmap?,
                            ) {
                                forwardOnce(url)
                            }
                        }
                        transport.webView = tempWebView
                        resultMsg.sendToTarget()
                        return true
                    }
                    return false
                }
            }
        }
    }

    override fun loadUrl(url: String) {
        if (url.isBlank()) return
        val prefs = getPrefs()
        val host = BrowserUrlUtils.extractHost(url)
        webView.settings.javaScriptEnabled = pool.isJavaScriptAllowedForHost(host)
        val headers = mutableMapOf<String, String>()
        if (prefs.sendDoNotTrack) {
            headers["DNT"] = "1"
            headers["Sec-GPC"] = "1"
        }
        if ("plugin_referrer_stripper" in prefs.enabledPluginIds) {
            headers["Referrer-Policy"] = "no-referrer"
        }
        webView.loadUrl(url, headers)
    }

    override fun reload() = webView.reload()
    override fun stopLoading() = webView.stopLoading()
    override fun goBack() { if (webView.canGoBack()) webView.goBack() }
    override fun goForward() { if (webView.canGoForward()) webView.goForward() }

    override fun setDesktopMode(enabled: Boolean) {
        desktopMode = enabled
        webView.settings.apply {
            userAgentString = if (enabled) desktopUserAgent else defaultUserAgent
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        applyClientHintsMetadata(enabled)
        onStateUpdate { it.copy(desktopMode = enabled) }
        if (!webView.url.isNullOrBlank()) webView.reload()
    }

    override fun findInPage(query: String) {
        if (query.isBlank()) clearFindInPage() else webView.findAllAsync(query)
    }

    override fun findNext(forward: Boolean) = webView.findNext(forward)

    override fun clearFindInPage() {
        webView.clearMatches()
        onStateUpdate { it.copy(findActiveMatchIndex = 0, findTotalMatches = 0) }
    }

    override fun extractReaderArticle(onResult: (ReaderArticle?) -> Unit) {
        val js = """
            (function() {
                try {
                    var title = document.title || '';
                    var h1 = document.querySelector('h1');
                    if (h1 && h1.innerText && h1.innerText.trim().length > 4) {
                        title = h1.innerText.trim();
                    }
                    var bylineEl = document.querySelector('[rel="author"], .byline, .author, [itemprop="author"]');
                    var byline = bylineEl ? bylineEl.innerText.trim() : '';
                    var root = document.querySelector('article') || document.querySelector('main') || document.body;
                    var blocks = root.querySelectorAll('p, h2, h3, blockquote, li');
                    var paras = [];
                    for (var i = 0; i < blocks.length; i++) {
                        var el = blocks[i];
                        var txt = (el.innerText || '').replace(/\s+/g, ' ').trim();
                        if (txt.length > 28 && !el.closest('nav, header, footer, aside, .ad, .advertisement')) {
                            paras.push(txt);
                        }
                    }
                    if (paras.length === 0 && root.innerText) {
                        paras = root.innerText.split('\n').map(function(s){return s.trim();}).filter(function(s){return s.length > 35;});
                    }
                    return JSON.stringify({
                        title: title,
                        byline: byline,
                        siteName: location.hostname,
                        paragraphs: paras.slice(0, 120)
                    });
                } catch(e) { return null; }
            })();
        """.trimIndent()

        webView.evaluateJavascript(js) { raw ->
            if (raw == null || raw == "null") {
                onResult(null)
                return@evaluateJavascript
            }
            val article = runCatching {
                val unquoted = JSONObject("{\"v\":$raw}").getString("v")
                val obj = JSONObject(unquoted)
                val parasJson = obj.getJSONArray("paragraphs")
                val paragraphs = buildList {
                    for (i in 0 until parasJson.length()) add(parasJson.getString(i))
                }
                if (paragraphs.isEmpty()) return@runCatching null
                val words = paragraphs.sumOf { it.split(' ').size }
                val minutes = ceil(words / 220.0).toInt().coerceAtLeast(1)
                ReaderArticle(
                    title = obj.optString("title", "Article"),
                    byline = obj.optString("byline", ""),
                    siteName = obj.optString("siteName", ""),
                    paragraphs = paragraphs,
                    estimatedMinutes = minutes,
                )
            }.getOrNull()
            onResult(article)
        }
    }

    override fun extractTableOfContents(onResult: (List<TocHeading>) -> Unit) {
        webView.evaluateJavascript(MonoAddonRegistry.SCRIPT_EXTRACT_TOC) { raw ->
            val headings = runCatching {
                val unquoted = JSONObject("{\"v\":$raw}").getString("v")
                val arr = JSONArray(unquoted)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            TocHeading(
                                level = obj.optInt("level", 2),
                                text = obj.optString("text", ""),
                                index = obj.optInt("index", i),
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
            onResult(headings)
        }
    }

    override fun scrollToTocIndex(index: Int) {
        webView.evaluateJavascript(MonoAddonRegistry.scriptScrollToTocIndex(index), null)
    }

    override fun saveWebArchive(filePath: String, onSaved: (String?) -> Unit) {
        webView.saveWebArchive(filePath, false) { savedPath ->
            onSaved(savedPath)
        }
    }

    override fun runJavaScript(script: String, onResult: (String?) -> Unit) {
        webView.evaluateJavascript(script, onResult)
    }

    fun scanDomMedia() {
        webView.post {
            val pageUrl = currentMainUrl
            val pageTitle = currentMainTitle
            val ua = currentUserAgent
            if (!pageUrl.startsWith("http://", ignoreCase = true) && !pageUrl.startsWith("https://", ignoreCase = true)) {
                return@post
            }
            if (!webView.settings.javaScriptEnabled) return@post
            webView.evaluateJavascript(FilgerMediaSniffer.DOM_MEDIA_SCAN_SCRIPT) { raw ->
                if (raw.isNullOrBlank() || raw == "null") return@evaluateJavascript
                runCatching {
                    val unquoted = JSONObject("{\"v\":$raw}").getString("v")
                    val arr = JSONArray(unquoted)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val itemUrl = obj.optString("url", "")
                        if (itemUrl.isBlank()) continue
                        val cookie = runCatching { activeCookieManager().getCookie(itemUrl).orEmpty() }.getOrDefault("")
                        onDomMediaObserved(
                            itemUrl,
                            obj.optString("category", ""),
                            obj.optString("lang", ""),
                            obj.optString("label", ""),
                            pageUrl,
                            pageTitle,
                            ua,
                            cookie,
                        )
                    }
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun applySettings(prefs: BrowserPreferencesState) {
        val host = currentMainHost.ifBlank { BrowserUrlUtils.extractHost(webView.url.orEmpty()) }
        webView.settings.javaScriptEnabled = pool.isJavaScriptAllowedForHost(host)
        val activeUa = if (desktopMode) desktopUserAgent else defaultUserAgent
        currentUserAgent = activeUa
        webView.settings.userAgentString = activeUa
        applyClientHintsMetadata(desktopMode)
        webView.settings.mediaPlaybackRequiresUserGesture =
            "plugin_autoplay_blocker" in prefs.enabledPluginIds || true
        webView.settings.mixedContentMode = if ("plugin_strict_mixed_content" in prefs.enabledPluginIds) {
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        } else {
            WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }

        val cookieManager = activeCookieManager()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(
            webView,
            !isPrivate && pool.areThirdPartyCookiesAllowedForHost(host),
        )

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            val allowDarkening = prefs.themeMode == ThemeMode.DARK
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, allowDarkening)
        }
    }

    private fun applyClientHintsMetadata(isDesktop: Boolean) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return
        runCatching {
            val fullVersion = extractChromeFullVersion(defaultUserAgent)
            val majorVersion = fullVersion.substringBefore('.').ifBlank { "131" }
            val brands = listOf(
                UserAgentMetadata.BrandVersion.Builder()
                    .setBrand("Google Chrome")
                    .setMajorVersion(majorVersion)
                    .setFullVersion(fullVersion)
                    .build(),
                UserAgentMetadata.BrandVersion.Builder()
                    .setBrand("Chromium")
                    .setMajorVersion(majorVersion)
                    .setFullVersion(fullVersion)
                    .build(),
                UserAgentMetadata.BrandVersion.Builder()
                    .setBrand("Not_A Brand")
                    .setMajorVersion("24")
                    .setFullVersion("24.0.0.0")
                    .build(),
            )
            val metadata = UserAgentMetadata.Builder()
                .setBrandVersionList(brands)
                .setFullVersion(fullVersion)
                .setPlatform(if (isDesktop) "Linux" else "Android")
                .setMobile(!isDesktop)
                .build()
            WebSettingsCompat.setUserAgentMetadata(webView.settings, metadata)
        }
    }

    override fun destroy() {
        if (isPrivate) {
            webView.clearHistory()
            webView.clearCache(true)
            webView.clearFormData()
        }
        webView.stopLoading()
        webView.destroy()
    }

    private fun inferResourceType(url: String, headers: Map<String, String>?): ResourceType {
        val lower = url.lowercase().substringBefore('?')
        val accept = headers?.entries?.firstOrNull { it.key.equals("Accept", ignoreCase = true) }?.value.orEmpty().lowercase()
        return when {
            lower.endsWith(".js") || accept.contains("javascript") -> ResourceType.SCRIPT
            lower.endsWith(".css") || accept.contains("text/css") -> ResourceType.STYLESHEET
            lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".svg") ||
                accept.startsWith("image/") -> ResourceType.IMAGE
            lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".m3u8") -> ResourceType.MEDIA
            headers?.containsKey("X-Requested-With") == true || accept.contains("application/json") -> ResourceType.XHR
            else -> ResourceType.OTHER
        }
    }

    private fun buildPrivacyShimScript(prefs: BrowserPreferencesState): String {
        val dntPart = if (prefs.sendDoNotTrack) {
            """
            try {
                Object.defineProperty(navigator, 'doNotTrack', { get: function(){ return '1'; }, configurable: true });
                Object.defineProperty(navigator, 'globalPrivacyControl', { get: function(){ return true; }, configurable: true });
            } catch(e) {}
            """.trimIndent()
        } else ""

        val fpPart = if (prefs.antiFingerprintingEnabled) {
            """
            try {
                if (navigator.getBattery) {
                    navigator.getBattery = function() { return Promise.reject(new Error('Disabled')); };
                }
                if (navigator.hardwareConcurrency && navigator.hardwareConcurrency > 4) {
                    Object.defineProperty(navigator, 'hardwareConcurrency', { get: function(){ return 4; }, configurable: true });
                }
                if (navigator.deviceMemory && navigator.deviceMemory > 4) {
                    Object.defineProperty(navigator, 'deviceMemory', { get: function(){ return 4; }, configurable: true });
                }
            } catch(e) {}
            """.trimIndent()
        } else ""

        return "(function(){$dntPart$fpPart})();"
    }

    private fun isLocalHost(host: String): Boolean {
        val clean = host.lowercase()
        return clean == "localhost" || clean.startsWith("127.0.0.1") || clean.startsWith("10.") || clean.startsWith("192.168.")
    }

    private fun isAuthUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("accounts.google.") ||
            lower.contains("/oauth") ||
            lower.contains("/signin") ||
            lower.contains("login.microsoftonline.") ||
            lower.contains("appleid.apple.com")
    }

    companion object {
        internal fun sanitizeMobileUserAgent(raw: String): String {
            val withoutWv = raw
                .replace(Regex(";\\s*wv\\b", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\bVersion/\\S+\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s{2,}"), " ")
                .trim()
            return if (withoutWv.contains("Chrome/", ignoreCase = true)) {
                withoutWv
            } else {
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            }
        }

        internal fun extractChromeFullVersion(userAgent: String): String {
            val match = Regex("Chrome/([0-9]+(?:\\.[0-9]+)*)").find(userAgent)
            return match?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "131.0.0.0"
        }

        internal fun buildDesktopUserAgent(mobileUa: String): String {
            val version = extractChromeFullVersion(mobileUa)
            return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$version Safari/537.36"
        }
    }
}
