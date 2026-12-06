package com.example.browser.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MonoBrowserApp
import com.example.browser.adblock.AdBlockStatsSnapshot
import com.example.browser.adblock.BlockedEvent
import com.example.browser.bookmarks.BookmarkHtmlCodec
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.engine.ChromiumWebViewPool
import com.example.browser.engine.ChromiumWebViewSession
import com.example.browser.engine.EngineTabRuntimeState
import com.example.browser.engine.PendingExternalRedirect
import com.example.browser.engine.PendingSitePermission
import com.example.browser.engine.ReaderArticle
import com.example.browser.engine.SiteCapability
import com.example.browser.extensions.TocHeading
import com.example.browser.filger.CapturedMediaItem
import com.example.browser.filger.FilgerDirNode
import com.example.browser.filger.FilgerDownloadTask
import com.example.browser.filger.FilgerMediaCategory
import com.example.browser.filger.FilgerMediaSniffer
import com.example.browser.filger.FilgerMount
import com.example.browser.filger.FilgerProbeState
import com.example.browser.filger.FilgerQualityVariant
import com.example.browser.filger.FilgerQuickConnect
import com.example.browser.filger.FilgerServerStatus
import com.example.browser.filger.FilgerSettings
import com.example.browser.filger.FilgerSubtitleTarget
import com.example.browser.filger.FilgerUrlNormalizer
import com.example.browser.filger.PendingFilgerDownloadChoice
import com.example.browser.privacy.PrivacyUrlSanitizer
import com.example.browser.storage.AddressBarPosition
import com.example.browser.storage.BgImageScaleMode
import com.example.browser.storage.BookmarkEntity
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.BrowserProfileEntity
import com.example.browser.storage.CustomFilterRuleEntity
import com.example.browser.storage.DownloadEntity
import com.example.browser.storage.DownloadStatus
import com.example.browser.storage.FilterSubscriptionEntity
import com.example.browser.storage.HistoryEntity
import com.example.browser.storage.HomepageBgStyle
import com.example.browser.storage.PermissionState
import com.example.browser.storage.ReaderThemeMode
import com.example.browser.storage.SitePermissionEntity
import com.example.browser.storage.TabLayoutMode
import com.example.browser.storage.ToolbarActionItem
import com.example.browser.storage.WebAppEntity
import com.example.browser.storage.WorkspaceEntity
import com.example.browser.storage.WorkspaceRuleEntity
import com.example.browser.tabs.BrowserTab
import com.example.browser.tabs.ClosedTabRecord
import com.example.browser.tabs.DefaultWorkspaces
import com.example.browser.translate.PageTranslator
import com.example.browser.translate.TranslateLanguage
import com.example.browser.overlays.OverlayHostCallbacks
import com.example.browser.overlays.OverlayJsBridge
import com.example.browser.overlays.OverlayRuntimeState
import com.example.browser.overlays.OverlayStore
import com.example.browser.overlays.OverlayToolId
import com.example.browser.overlays.PageLinkCandidate
import com.example.browser.overlays.ShortcutActionType
import com.example.browser.webapps.WebAppInstaller
import com.example.ui.theme.BuiltInMonoThemes
import com.example.ui.theme.ButtonShapeStyle
import com.example.ui.theme.IconStyleMode
import com.example.ui.theme.MonoThemeDefinition
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ToolbarAppearance
import com.example.ui.theme.UiSpacingDensity
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed interface BrowserDestination {
    data object Browser : BrowserDestination
    data object TabOverview : BrowserDestination
    data object Bookmarks : BrowserDestination
    data object History : BrowserDestination
    data object Downloads : BrowserDestination
    data object Settings : BrowserDestination
    data object AdBlockSettings : BrowserDestination
    data object ReaderMode : BrowserDestination
    data object PluginsAndExtensions : BrowserDestination
    data object Profiles : BrowserDestination
    data object WebApps : BrowserDestination
    data object ThemeStudio : BrowserDestination
}

data class OmniboxSuggestion(
    val title: String,
    val url: String,
    val isBookmark: Boolean,
    val commandId: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MonoBrowserApp
    private val db = app.database
    val prefsStore = app.preferences
    val adBlockEngine = app.adBlockEngine
    val downloadManager = app.downloadManager
    val filgerSettingsStore = app.filgerSettingsStore
    val filgerApiClient = app.filgerApiClient
    private val pageTranslator = PageTranslator()

    private val _filgerSettings = MutableStateFlow(FilgerSettings())
    val filgerSettings: StateFlow<FilgerSettings> = _filgerSettings.asStateFlow()

    val filgerSniffer = FilgerMediaSniffer { _filgerSettings.value }
    val filgerMediaByTab: StateFlow<Map<String, List<CapturedMediaItem>>> = filgerSniffer.mediaByTab

    private val _filgerSheetOpen = MutableStateFlow(false)
    val filgerSheetOpen: StateFlow<Boolean> = _filgerSheetOpen.asStateFlow()

    private val _filgerSheetInitialTab = MutableStateFlow(0)
    val filgerSheetInitialTab: StateFlow<Int> = _filgerSheetInitialTab.asStateFlow()

    private val _filgerPrefillUrl = MutableStateFlow<String?>(null)
    val filgerPrefillUrl: StateFlow<String?> = _filgerPrefillUrl.asStateFlow()

    private val _filgerMounts = MutableStateFlow<List<FilgerMount>>(emptyList())
    val filgerMounts: StateFlow<List<FilgerMount>> = _filgerMounts.asStateFlow()

    private val _filgerServerStatus = MutableStateFlow<FilgerServerStatus?>(null)
    val filgerServerStatus: StateFlow<FilgerServerStatus?> = _filgerServerStatus.asStateFlow()

    private val _filgerQueue = MutableStateFlow<List<FilgerDownloadTask>>(emptyList())
    val filgerQueue: StateFlow<List<FilgerDownloadTask>> = _filgerQueue.asStateFlow()

    private val _filgerQueueLoading = MutableStateFlow(false)
    val filgerQueueLoading: StateFlow<Boolean> = _filgerQueueLoading.asStateFlow()

    private val _filgerBusy = MutableStateFlow(false)
    val filgerBusy: StateFlow<Boolean> = _filgerBusy.asStateFlow()

    private val _filgerConnectionError = MutableStateFlow<String?>(null)
    val filgerConnectionError: StateFlow<String?> = _filgerConnectionError.asStateFlow()

    private val _pendingFilgerDownload = MutableStateFlow<PendingFilgerDownloadChoice?>(null)
    val pendingFilgerDownload: StateFlow<PendingFilgerDownloadChoice?> = _pendingFilgerDownload.asStateFlow()

    private val _filgerProbeState = MutableStateFlow<FilgerProbeState?>(null)
    val filgerProbeState: StateFlow<FilgerProbeState?> = _filgerProbeState.asStateFlow()

    private val manifestEnrichInFlight = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private val _prefs = MutableStateFlow(BrowserPreferencesState())
    val prefs: StateFlow<BrowserPreferencesState> = _prefs.asStateFlow()

    private val activeProfileIdFlow = prefsStore.preferencesFlow
        .map { it.activeProfileId }
        .distinctUntilChanged()

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _splitScreenEnabled = MutableStateFlow(false)
    val splitScreenEnabled: StateFlow<Boolean> = _splitScreenEnabled.asStateFlow()

    private val _secondaryTabId = MutableStateFlow<String?>(null)
    val secondaryTabId: StateFlow<String?> = _secondaryTabId.asStateFlow()

    private val _activePaneIndex = MutableStateFlow(0)
    val activePaneIndex: StateFlow<Int> = _activePaneIndex.asStateFlow()

    private val _closedTabs = MutableStateFlow<List<ClosedTabRecord>>(emptyList())
    val closedTabs: StateFlow<List<ClosedTabRecord>> = _closedTabs.asStateFlow()

    private val _destination = MutableStateFlow<BrowserDestination>(BrowserDestination.Browser)
    val destination: StateFlow<BrowserDestination> = _destination.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _findBarVisible = MutableStateFlow(false)
    val findBarVisible: StateFlow<Boolean> = _findBarVisible.asStateFlow()

    private val _siteShieldOpen = MutableStateFlow(false)
    val siteShieldOpen: StateFlow<Boolean> = _siteShieldOpen.asStateFlow()

    private val _menuSheetOpen = MutableStateFlow(false)
    val menuSheetOpen: StateFlow<Boolean> = _menuSheetOpen.asStateFlow()

    private val _translateSheetOpen = MutableStateFlow(false)
    val translateSheetOpen: StateFlow<Boolean> = _translateSheetOpen.asStateFlow()

    private val _installWebAppDialogOpen = MutableStateFlow(false)
    val installWebAppDialogOpen: StateFlow<Boolean> = _installWebAppDialogOpen.asStateFlow()

    private val _standaloneWebApp = MutableStateFlow<WebAppEntity?>(null)
    val standaloneWebApp: StateFlow<WebAppEntity?> = _standaloneWebApp.asStateFlow()

    private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
    val readerArticle: StateFlow<ReaderArticle?> = _readerArticle.asStateFlow()

    private val _readerLoading = MutableStateFlow(false)
    val readerLoading: StateFlow<Boolean> = _readerLoading.asStateFlow()

    private val _tocHeadings = MutableStateFlow<List<TocHeading>?>(null)
    val tocHeadings: StateFlow<List<TocHeading>?> = _tocHeadings.asStateFlow()

    private val _pendingPermission = MutableStateFlow<PendingSitePermission?>(null)
    val pendingPermission: StateFlow<PendingSitePermission?> = _pendingPermission.asStateFlow()

    private val _pendingExternalRedirect = MutableStateFlow<PendingExternalRedirect?>(null)
    val pendingExternalRedirect: StateFlow<PendingExternalRedirect?> = _pendingExternalRedirect.asStateFlow()

    private val _qrCodeUrl = MutableStateFlow<String?>(null)
    val qrCodeUrl: StateFlow<String?> = _qrCodeUrl.asStateFlow()

    private val _omniboxSuggestions = MutableStateFlow<List<OmniboxSuggestion>>(emptyList())
    val omniboxSuggestions: StateFlow<List<OmniboxSuggestion>> = _omniboxSuggestions.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isUpdatingFilters = MutableStateFlow(false)
    val isUpdatingFilters: StateFlow<Boolean> = _isUpdatingFilters.asStateFlow()

    val overlayStore = OverlayStore(application, viewModelScope) { msg -> showToast(msg) }
    val overlayState: StateFlow<OverlayRuntimeState> = overlayStore.state

    private val _chromeHidden = MutableStateFlow(false)
    val chromeHidden: StateFlow<Boolean> = _chromeHidden.asStateFlow()

    private val _addressBarExpanded = MutableStateFlow(false)
    val addressBarExpanded: StateFlow<Boolean> = _addressBarExpanded.asStateFlow()

    private val _overlayTocHeadings = MutableStateFlow<List<TocHeading>>(emptyList())
    val overlayTocHeadings: StateFlow<List<TocHeading>> = _overlayTocHeadings.asStateFlow()

    private val _overlayPageLinks = MutableStateFlow<List<PageLinkCandidate>>(emptyList())
    val overlayPageLinks: StateFlow<List<PageLinkCandidate>> = _overlayPageLinks.asStateFlow()

    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private val _pendingFilePickerMimeTypes = MutableStateFlow<Array<String>?>(null)
    val pendingFilePickerMimeTypes: StateFlow<Array<String>?> = _pendingFilePickerMimeTypes.asStateFlow()

    val profiles: StateFlow<List<BrowserProfileEntity>> = db.browserProfileDao().observeAll()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            listOf(BrowserProfileEntity(id = "default", name = "Default Profile", avatarSymbol = "M", isDefault = true))
        )

    val activeProfile: StateFlow<BrowserProfileEntity?> = combine(profiles, _prefs) { list, p ->
        list.firstOrNull { it.id == p.activeProfileId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val workspaces: StateFlow<List<WorkspaceEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.workspaceDao().observeAll(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DefaultWorkspaces.list("default"))

    val workspaceRules: StateFlow<List<WorkspaceRuleEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.workspaceRuleDao().observeAll(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.bookmarkDao().observeAll(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<BookmarkEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.bookmarkDao().observeShortcuts(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.historyDao().observeAll(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<HistoryEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.historyDao().observeRecent(pid, 6) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sitePermissions: StateFlow<List<SitePermissionEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.sitePermissionDao().observeAll(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val webApps: StateFlow<List<WebAppEntity>> = activeProfileIdFlow
        .flatMapLatest { pid -> db.webAppDao().observeByProfile(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = downloadManager.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filterSubscriptions: StateFlow<List<FilterSubscriptionEntity>> = adBlockEngine.subscriptionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customFilterRules: StateFlow<List<CustomFilterRuleEntity>> = adBlockEngine.customRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adBlockStats: StateFlow<AdBlockStatsSnapshot> = adBlockEngine.statsFlow

    val activeTab: StateFlow<BrowserTab?> = combine(
        _tabs, _activeTabId, _secondaryTabId, _splitScreenEnabled, _activePaneIndex
    ) { list, primaryId, secId, split, paneIdx ->
        val targetId = if (split && paneIdx == 1 && secId != null) secId else primaryId
        list.firstOrNull { it.id == targetId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val primaryTab: StateFlow<BrowserTab?> = combine(_tabs, _activeTabId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val secondaryTab: StateFlow<BrowserTab?> = combine(_tabs, _secondaryTabId) { list, id ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val webViewPool = ChromiumWebViewPool(
        context = application,
        adBlockEngine = adBlockEngine,
        sitePermissionDao = db.sitePermissionDao(),
        scope = viewModelScope,
        getPrefs = { _prefs.value },
        onStateUpdate = { tabId, updater ->
            viewModelScope.launch(Dispatchers.Main) {
                _tabs.update { current ->
                    current.map { tab ->
                        if (tab.id != tabId) tab else {
                            val next = updater(
                                EngineTabRuntimeState(
                                    url = tab.url,
                                    title = tab.title,
                                    progress = tab.progress,
                                    isLoading = tab.isLoading,
                                    canGoBack = tab.canGoBack,
                                    canGoForward = tab.canGoForward,
                                    isSecureHttps = tab.isSecureHttps,
                                    favicon = tab.favicon,
                                    desktopMode = tab.desktopMode,
                                    findActiveMatchIndex = tab.findActiveMatchIndex,
                                    findTotalMatches = tab.findTotalMatches,
                                    errorDescription = tab.errorDescription,
                                    loadDurationMs = tab.loadDurationMs,
                                    requestCount = tab.requestCount,
                                    articleDetected = tab.articleDetected,
                                    isTranslated = tab.isTranslated,
                                    isTranslating = tab.isTranslating,
                                    translatedLanguage = tab.translatedLanguage,
                                )
                            )
                            tab.copy(
                                url = next.url,
                                title = next.title,
                                progress = next.progress,
                                isLoading = next.isLoading,
                                canGoBack = next.canGoBack,
                                canGoForward = next.canGoForward,
                                isSecureHttps = next.isSecureHttps,
                                favicon = next.favicon,
                                desktopMode = next.desktopMode,
                                findActiveMatchIndex = next.findActiveMatchIndex,
                                findTotalMatches = next.findTotalMatches,
                                errorDescription = next.errorDescription,
                                loadDurationMs = next.loadDurationMs,
                                requestCount = next.requestCount,
                                articleDetected = next.articleDetected,
                                isTranslated = next.isTranslated,
                                isTranslating = next.isTranslating,
                                translatedLanguage = next.translatedLanguage,
                            )
                        }
                    }
                }
            }
        },
        onPageCommitted = { tabId, url, title, isPrivate ->
            viewModelScope.launch(Dispatchers.Main) {
                overlayStore.recordPageVisited()
                if (tabId == activeTab.value?.id) {
                    overlayStore.setActiveTrackedHost(BrowserUrlUtils.extractHost(url))
                }
            }
            viewModelScope.launch(Dispatchers.IO) {
                val tab = _tabs.value.firstOrNull { it.id == tabId }
                if (tab != null && !isPrivate) {
                    db.savedTabDao().upsert(tab.toSavedEntity())
                    val existing = db.historyDao().findByUrl(tab.profileId, url)
                    db.historyDao().upsert(
                        HistoryEntity(
                            id = existing?.id ?: 0,
                            profileId = tab.profileId,
                            url = url,
                            title = title.ifBlank { BrowserUrlUtils.formatDisplayUrl(url) },
                            visitedAt = System.currentTimeMillis(),
                            visitCount = (existing?.visitCount ?: 0) + 1,
                        )
                    )
                }
            }
        },
        onDownloadRequested = { req ->
            val fSettings = _filgerSettings.value
            if (fSettings.isConfigured && fSettings.interceptDownloadsToServer) {
                viewModelScope.launch(Dispatchers.Main) {
                    _pendingFilgerDownload.value = PendingFilgerDownloadChoice(
                        request = req,
                        pageUrl = req.pageUrl.ifBlank { activeTab.value?.url.orEmpty() },
                        pageTitle = req.pageTitle.ifBlank { activeTab.value?.title.orEmpty() },
                        cookieHeader = req.cookieHeader,
                    )
                }
            } else {
                downloadManager.enqueueDownload(req)
                showToast("Downloading ${android.webkit.URLUtil.guessFileName(req.url, req.contentDisposition, req.mimeType)}")
            }
        },
        onPermissionPrompt = { req ->
            viewModelScope.launch(Dispatchers.Main) { _pendingPermission.value = req }
        },
        onExternalRedirectPrompt = { redirect ->
            viewModelScope.launch(Dispatchers.Main) { _pendingExternalRedirect.value = redirect }
        },
        onPopupBlocked = { _ ->
            showToast("Pop-up blocked")
        },
        onFileChooserRequested = { callback, mimeTypes ->
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = callback
            _pendingFilePickerMimeTypes.value = mimeTypes
        },
        onOpenInNewTab = { url, isPrivate ->
            viewModelScope.launch(Dispatchers.Main) {
                createNewTab(initialUrl = url, isPrivate = isPrivate, switchTo = true)
            }
        },
        onPageFinishedForTranslate = { tabId, url ->
            maybeAutoTranslateTab(tabId, url)
            reapplyOverlaysToPage(tabId, url)
        },
        onScrollDirectionChanged = { tabId, hideChrome ->
            if (tabId == activeTab.value?.id && _prefs.value.autoHideToolbars && !_addressBarExpanded.value && !_findBarVisible.value && !_splitScreenEnabled.value) {
                _chromeHidden.value = hideChrome
            }
        },
        onMainPageNavigationStarted = { tabId, _ ->
            filgerSniffer.clearTab(tabId)
        },
        onNetworkRequestObserved = { tabId, url, headers, pageUrl, pageTitle, cookie ->
            val captured = filgerSniffer.observeNetworkRequest(
                tabId = tabId,
                requestUrl = url,
                requestHeaders = headers,
                pageUrl = pageUrl,
                pageTitle = pageTitle,
                cookieHeader = cookie,
            )
            if (captured != null && captured.category == FilgerMediaCategory.STREAM && !captured.manifestParsed) {
                enrichStreamManifestInBackground(tabId, captured)
            }
        },
        onDomMediaObserved = { tabId, url, category, lang, label, pageUrl, pageTitle, ua, cookie ->
            filgerSniffer.observeDomDiscovered(
                tabId = tabId,
                url = url,
                categoryHint = category,
                langHint = lang,
                labelHint = label,
                pageUrl = pageUrl,
                pageTitle = pageTitle,
                userAgent = ua,
                cookieHeader = cookie,
            )
        },
    )

    init {
        viewModelScope.launch {
            launch {
                prefsStore.preferencesFlow.collect { latest ->
                    _prefs.value = latest
                    webViewPool.applySettingsToAll(latest)
                }
            }
            launch {
                var syncedConfigKey = ""
                filgerSettingsStore.settingsFlow.collect { latest ->
                    _filgerSettings.value = latest
                    val key = "${latest.serverUrl}|${latest.apiToken}"
                    if (latest.isConfigured && key != syncedConfigKey) {
                        syncedConfigKey = key
                        launch { refreshFilgerConnectionSilently(latest) }
                    } else if (!latest.isConfigured) {
                        syncedConfigKey = ""
                        _filgerMounts.value = emptyList()
                        _filgerServerStatus.value = null
                        _filgerQueue.value = emptyList()
                    }
                }
            }
            launch {
                activeProfileIdFlow
                    .flatMapLatest { pid -> db.sitePermissionDao().observeAll(pid) }
                    .collect { list ->
                        adBlockEngine.updateSiteAllowlistSnapshot(list.associate { it.host to it.adBlockEnabled })
                        webViewPool.updateSitePolicySnapshots(
                            jsMap = list.associate { it.host to it.allowJavaScript },
                            thirdPartyCookiesMap = list.associate { it.host to it.thirdPartyCookiesAllowed },
                        )
                    }
            }
            launch {
                activeTab.collect { tab ->
                    overlayStore.setActiveTrackedHost(BrowserUrlUtils.extractHost(tab?.url.orEmpty()))
                    if (tab == null || tab.isHomepage) {
                        _chromeHidden.value = false
                    }
                }
            }

            adBlockEngine.initialize()
            db.browserProfileDao().insertIgnore(
                BrowserProfileEntity(
                    id = "default",
                    name = "Default Profile",
                    avatarSymbol = "M",
                    isDefault = true,
                )
            )

            val initialPrefs = prefsStore.preferencesFlow.first()
            _prefs.value = initialPrefs
            val pid = initialPrefs.activeProfileId

            if (!initialPrefs.onboardingCompleted && db.bookmarkDao().observeShortcuts(pid).first().isEmpty()) {
                seedDefaultShortcuts(pid)
            }

            loadProfileTabsAndWorkspaces(pid, initialPrefs)
            _isInitialized.value = true
        }
    }

    private suspend fun loadProfileTabsAndWorkspaces(pid: String, profilePrefs: BrowserPreferencesState) {
        db.workspaceDao().insertAllIgnore(DefaultWorkspaces.list(pid))
        val wsId = profilePrefs.activeWorkspaceId.ifBlank { DefaultWorkspaces.personalIdFor(pid) }
        val savedTabs = db.savedTabDao().getAll(pid)
        if (savedTabs.isEmpty()) {
            val starter = BrowserTab(
                profileId = pid,
                workspaceId = wsId,
                url = "",
                title = "Mono Home",
                desktopMode = profilePrefs.desktopModeByDefault,
            )
            _tabs.value = listOf(starter)
            _activeTabId.value = starter.id
            db.savedTabDao().upsert(starter.toSavedEntity())
        } else {
            val restored = savedTabs.map { entity ->
                BrowserTab(
                    id = entity.id,
                    profileId = entity.profileId,
                    workspaceId = entity.workspaceId,
                    url = entity.url,
                    title = entity.title,
                    isPrivate = false,
                    isPinned = entity.isPinned,
                    groupId = entity.groupId,
                    groupName = entity.groupName,
                    desktopMode = entity.desktopMode,
                    lastAccessedAt = entity.lastAccessedAt,
                    sortOrder = entity.sortOrder,
                )
            }
            _tabs.value = restored
            val wsTabs = restored.filter { it.workspaceId == wsId }
            _activeTabId.value = (wsTabs.maxByOrNull { it.lastAccessedAt } ?: restored.first()).id
        }
    }

    private suspend fun seedDefaultShortcuts(profileId: String) {
        val defaults = listOf(
            BookmarkEntity(profileId = profileId, url = "https://duckduckgo.com", title = "DuckDuckGo", folder = "Shortcuts", isShortcut = true),
            BookmarkEntity(profileId = profileId, url = "https://www.wikipedia.org", title = "Wikipedia", folder = "Shortcuts", isShortcut = true),
            BookmarkEntity(profileId = profileId, url = "https://github.com", title = "GitHub", folder = "Shortcuts", isShortcut = true),
            BookmarkEntity(profileId = profileId, url = "https://news.ycombinator.com", title = "Hacker News", folder = "Shortcuts", isShortcut = true),
        )
        defaults.forEach { db.bookmarkDao().upsert(it) }
    }

    fun completeOnboarding(selectedSearchEngineId: String, includeStarterShortcuts: Boolean) {
        viewModelScope.launch {
            val pid = _prefs.value.activeProfileId
            prefsStore.setSearchEngine(selectedSearchEngineId)
            if (!includeStarterShortcuts) {
                val existing = db.bookmarkDao().observeShortcuts(pid).first()
                existing.forEach { db.bookmarkDao().deleteById(it.id) }
            }
            prefsStore.setOnboardingCompleted(true)
        }
    }

    // --- Browser Profiles ---

    fun switchProfile(profileId: String, navigateHome: Boolean = true) {
        viewModelScope.launch {
            if (profileId == _prefs.value.activeProfileId) {
                if (navigateHome) _destination.value = BrowserDestination.Browser
                return@launch
            }
            val target = db.browserProfileDao().getById(profileId) ?: return@launch
            webViewPool.destroyAll()
            _closedTabs.value = emptyList()
            _splitScreenEnabled.value = false
            _secondaryTabId.value = null
            _activePaneIndex.value = 0
            _findBarVisible.value = false

            prefsStore.setActiveProfileId(profileId)
            val updatedPrefs = prefsStore.preferencesFlow.first { it.activeProfileId == profileId }
            _prefs.value = updatedPrefs
            loadProfileTabsAndWorkspaces(profileId, updatedPrefs)
            if (navigateHome) {
                _destination.value = BrowserDestination.Browser
            }
            showToast("Switched to ${target.name}")
        }
    }

    fun createProfile(name: String, avatarSymbol: String, initialSearchEngineId: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            val pid = "prof_${UUID.randomUUID().toString().take(8)}"
            val entity = BrowserProfileEntity(
                id = pid,
                name = cleanName,
                avatarSymbol = avatarSymbol.ifBlank { cleanName.first().uppercase() },
                isDefault = false,
            )
            db.browserProfileDao().upsert(entity)
            db.workspaceDao().insertAllIgnore(DefaultWorkspaces.list(pid))
            seedDefaultShortcuts(pid)

            // Switch to the new profile and persist its independent defaults
            webViewPool.destroyAll()
            _closedTabs.value = emptyList()
            _splitScreenEnabled.value = false
            _secondaryTabId.value = null
            _activePaneIndex.value = 0
            prefsStore.setActiveProfileId(pid)
            prefsStore.setSearchEngine(initialSearchEngineId)
            prefsStore.setActiveWorkspaceId(DefaultWorkspaces.personalIdFor(pid))
            val newPrefs = prefsStore.preferencesFlow.first { it.activeProfileId == pid && it.searchEngineId == initialSearchEngineId }
            _prefs.value = newPrefs
            loadProfileTabsAndWorkspaces(pid, newPrefs)
            _destination.value = BrowserDestination.Browser
            showToast("Created & switched to $cleanName")
        }
    }

    fun updateProfile(profileId: String, name: String, avatarSymbol: String, clearAvatarImage: Boolean) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.browserProfileDao().getById(profileId) ?: return@launch
            if (clearAvatarImage && existing.avatarImagePath != null) {
                runCatching { File(existing.avatarImagePath).delete() }
            }
            db.browserProfileDao().upsert(
                existing.copy(
                    name = cleanName,
                    avatarSymbol = avatarSymbol.ifBlank { cleanName.first().uppercase() },
                    avatarImagePath = if (clearAvatarImage) null else existing.avatarImagePath,
                )
            )
            showToast("Updated $cleanName")
        }
    }

    fun saveProfileAvatarFromUri(profileId: String, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val existing = db.browserProfileDao().getById(profileId) ?: error("Profile missing")
                val dir = File(app.filesDir, "avatars").apply { mkdirs() }
                val destFile = File(dir, "avatar_${profileId}_${System.currentTimeMillis()}.jpg")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                } ?: error("Cannot read selected image")
                existing.avatarImagePath?.let { old -> runCatching { File(old).delete() } }
                db.browserProfileDao().upsert(existing.copy(avatarImagePath = destFile.absolutePath))
            }.onSuccess { showToast("Profile picture updated") }
                .onFailure { showToast("Failed to update picture: ${it.message}") }
        }
    }

    fun deleteProfile(profile: BrowserProfileEntity) {
        if (profile.isDefault) return
        viewModelScope.launch {
            if (_prefs.value.activeProfileId == profile.id) {
                webViewPool.destroyAll()
                _closedTabs.value = emptyList()
                _splitScreenEnabled.value = false
                _secondaryTabId.value = null
                _activePaneIndex.value = 0
                prefsStore.setActiveProfileId("default")
                val defaultPrefs = prefsStore.preferencesFlow.first { it.activeProfileId == "default" }
                _prefs.value = defaultPrefs
                loadProfileTabsAndWorkspaces("default", defaultPrefs)
            }
            withContext(Dispatchers.IO) {
                profile.avatarImagePath?.let { runCatching { File(it).delete() } }
                db.bookmarkDao().deleteByProfile(profile.id)
                db.historyDao().clearByProfile(profile.id)
                db.workspaceDao().deleteByProfile(profile.id)
                db.savedTabDao().deleteByProfile(profile.id)
                db.sitePermissionDao().clearByProfile(profile.id)
                db.workspaceRuleDao().deleteByProfile(profile.id)
                db.webAppDao().deleteByProfile(profile.id)
                prefsStore.clearProfilePreferences(profile.id)
                db.browserProfileDao().deleteById(profile.id)
            }
            webViewPool.deleteWebViewProfile(profile.id)
            showToast("Deleted ${profile.name}")
        }
    }

    // --- Web App Installer ---

    fun setInstallWebAppDialogOpen(open: Boolean) {
        _installWebAppDialogOpen.value = open
    }

    fun installWebApp(title: String, rawUrl: String) {
        val url = BrowserUrlUtils.resolveInput(rawUrl, _prefs.value)
        if (url.isBlank()) return
        val pid = _prefs.value.activeProfileId
        val activeFavicon = activeTab.value?.takeIf { it.url == url }?.favicon
        viewModelScope.launch(Dispatchers.IO) {
            val id = UUID.randomUUID().toString().take(12)
            val cleanTitle = title.trim().ifBlank { BrowserUrlUtils.formatDisplayUrl(url) }
            val iconPath = WebAppInstaller.saveIconToStorage(app, id, cleanTitle, activeFavicon)
            val draft = WebAppEntity(
                id = id,
                profileId = pid,
                url = url,
                title = cleanTitle,
                iconPath = iconPath,
                pinnedToHomeScreen = false,
            )
            val pinRequested = withContext(Dispatchers.Main) {
                WebAppInstaller.pinToHomeScreen(app, draft)
            }
            db.webAppDao().upsert(draft.copy(pinnedToHomeScreen = pinRequested))
            showToast(
                if (pinRequested) "Web App installed & home screen shortcut requested"
                else "Added to Web Apps library"
            )
        }
    }

    fun repinWebApp(webApp: WebAppEntity) {
        val pinned = WebAppInstaller.pinToHomeScreen(app, webApp)
        if (pinned) {
            viewModelScope.launch(Dispatchers.IO) {
                db.webAppDao().upsert(webApp.copy(pinnedToHomeScreen = true))
            }
            showToast("Requested home screen shortcut for ${webApp.title}")
        } else {
            showToast("Launcher does not support pinned shortcuts on this device")
        }
    }

    fun renameWebApp(webApp: WebAppEntity, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = webApp.copy(title = clean)
            db.webAppDao().upsert(updated)
            showToast("Renamed shortcut to $clean")
        }
    }

    fun removeWebApp(webApp: WebAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            WebAppInstaller.removeShortcut(app, webApp)
            db.webAppDao().deleteById(webApp.id)
            showToast("Removed ${webApp.title}")
        }
    }

    fun launchWebApp(webApp: WebAppEntity) {
        viewModelScope.launch {
            if (webApp.profileId != _prefs.value.activeProfileId && db.browserProfileDao().getById(webApp.profileId) != null) {
                switchProfile(webApp.profileId, navigateHome = false)
            }
            _standaloneWebApp.value = webApp
            createNewTab(initialUrl = webApp.url, isPrivate = false, switchTo = true)
            _destination.value = BrowserDestination.Browser
        }
    }

    fun exitStandaloneWebAppMode() {
        _standaloneWebApp.value = null
    }

    // --- Page Translator ---

    fun setTranslateSheetOpen(open: Boolean) {
        _translateSheetOpen.value = open
    }

    fun setTranslateTargetLang(code: String) = viewModelScope.launch {
        prefsStore.setTranslateTargetLang(code)
    }

    fun setAutoTranslateEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsStore.setAutoTranslateEnabled(enabled)
    }

    fun translateActiveTab(targetLangCode: String = _prefs.value.translateTargetLang) {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        translateTabInternal(tab.id, targetLangCode, silentAuto = false)
    }

    fun restoreOriginalPage() {
        val tab = activeTab.value ?: return
        val session = webViewPool.getSession(tab.id) ?: return
        session.runJavaScript(PageTranslator.SCRIPT_RESTORE_ORIGINAL) {
            viewModelScope.launch(Dispatchers.Main) {
                _tabs.update { list ->
                    list.map {
                        if (it.id == tab.id) it.copy(isTranslated = false, isTranslating = false, translatedLanguage = null) else it
                    }
                }
                showToast("Restored original page")
            }
        }
    }

    private fun maybeAutoTranslateTab(tabId: String, url: String) {
        val prefsSnapshot = _prefs.value
        if (!prefsSnapshot.autoTranslateEnabled) return
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isTranslated || tab.isTranslating) return

        val session = webViewPool.getSession(tabId) ?: return
        session.runJavaScript(PageTranslator.SCRIPT_EXTRACT_TEXT_NODES) { raw ->
            val extracted = pageTranslator.parseExtractedPayload(raw) ?: return@runJavaScript
            val pageLang = extracted.pageLang.lowercase()
            val targetPrefix = prefsSnapshot.translateTargetLang.substringBefore("-").lowercase()
            if (pageLang.isNotBlank() && pageLang.startsWith(targetPrefix)) {
                return@runJavaScript
            }
            if (extracted.segments.isEmpty()) return@runJavaScript
            translateTabInternal(tabId, prefsSnapshot.translateTargetLang, silentAuto = true, preExtracted = extracted.segments)
        }
    }

    private fun translateTabInternal(
        tabId: String,
        targetLangCode: String,
        silentAuto: Boolean,
        preExtracted: List<String>? = null,
    ) {
        val session = webViewPool.getSession(tabId) ?: return
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(isTranslating = true) else it }
        }

        val runTranslation: (List<String>) -> Unit = { segments ->
            viewModelScope.launch {
                val res = pageTranslator.translateSegments(segments, targetLangCode)
                res.onSuccess { translated ->
                    val script = PageTranslator.buildApplyTranslationsScript(translated)
                    withContext(Dispatchers.Main) {
                        session.runJavaScript(script) {
                            _tabs.update { list ->
                                list.map {
                                    if (it.id == tabId) {
                                        it.copy(
                                            isTranslating = false,
                                            isTranslated = true,
                                            translatedLanguage = targetLangCode,
                                        )
                                    } else it
                                }
                            }
                            if (!silentAuto) {
                                val langName = TranslateLanguage.findByCode(targetLangCode).name
                                showToast("Translated page to $langName")
                            }
                        }
                    }
                }.onFailure { err ->
                    _tabs.update { list ->
                        list.map { if (it.id == tabId) it.copy(isTranslating = false) else it }
                    }
                    if (!silentAuto) {
                        showToast("Translation failed: ${err.message}")
                    }
                }
            }
        }

        if (preExtracted != null) {
            runTranslation(preExtracted)
        } else {
            session.runJavaScript(PageTranslator.SCRIPT_EXTRACT_TEXT_NODES) { raw ->
                val extracted = pageTranslator.parseExtractedPayload(raw)
                if (extracted == null || extracted.segments.isEmpty()) {
                    _tabs.update { list ->
                        list.map { if (it.id == tabId) it.copy(isTranslating = false) else it }
                    }
                    if (!silentAuto) showToast("No translatable text found on this page")
                } else {
                    runTranslation(extracted.segments)
                }
            }
        }
    }

    // --- Custom Themes & Wallpapers ---

    fun selectThemeDefinition(theme: MonoThemeDefinition) {
        viewModelScope.launch {
            prefsStore.selectTheme(theme.id, theme.isDark)
        }
    }

    fun saveCustomTheme(theme: MonoThemeDefinition) {
        viewModelScope.launch {
            val currentCustom = _prefs.value.customThemes.toMutableList()
            val idx = currentCustom.indexOfFirst { it.id == theme.id }
            val clean = theme.copy(isBuiltIn = false)
            if (idx >= 0) currentCustom[idx] = clean else currentCustom.add(clean)
            prefsStore.saveCustomThemes(currentCustom)
            prefsStore.selectTheme(clean.id, clean.isDark)
            showToast("Saved theme \"${clean.name}\"")
        }
    }

    fun duplicateTheme(theme: MonoThemeDefinition) {
        viewModelScope.launch {
            val copy = theme.copy(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = "${theme.name} Copy",
                isBuiltIn = false,
            )
            val next = _prefs.value.customThemes + copy
            prefsStore.saveCustomThemes(next)
            prefsStore.selectTheme(copy.id, copy.isDark)
            showToast("Duplicated as \"${copy.name}\"")
        }
    }

    fun deleteCustomTheme(themeId: String) {
        viewModelScope.launch {
            val next = _prefs.value.customThemes.filterNot { it.id == themeId }
            prefsStore.saveCustomThemes(next)
            if (_prefs.value.selectedThemeId == themeId) {
                prefsStore.selectTheme(BuiltInMonoThemes.DEFAULT.id, BuiltInMonoThemes.DEFAULT.isDark)
            }
            showToast("Custom theme deleted")
        }
    }

    fun exportThemesToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val list = _prefs.value.customThemes.ifEmpty { listOf(_prefs.value.activeThemeDefinition) }
                val json = MonoThemeDefinition.listToJsonString(list)
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot write destination file")
                list.size
            }.onSuccess { count -> showToast("Exported $count theme(s)") }
                .onFailure { showToast("Theme export failed: ${it.message}") }
        }
    }

    fun importThemesFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read theme file")
                val imported = MonoThemeDefinition.listFromJsonString(raw).map {
                    it.copy(
                        id = "custom_${UUID.randomUUID().toString().take(8)}",
                        isBuiltIn = false,
                    )
                }
                if (imported.isEmpty()) error("No valid themes found in JSON")
                val merged = _prefs.value.customThemes + imported
                prefsStore.saveCustomThemes(merged)
                prefsStore.selectTheme(imported.last().id, imported.last().isDark)
                imported.size
            }.onSuccess { count -> showToast("Imported & applied $count theme(s)") }
                .onFailure { showToast("Theme import failed: ${it.message}") }
        }
    }

    fun saveWallpaperFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val pid = _prefs.value.activeProfileId
                val dir = File(app.filesDir, "wallpapers").apply { mkdirs() }
                val destFile = File(dir, "wp_${pid}_${System.currentTimeMillis()}.jpg")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                } ?: error("Cannot read image")
                _prefs.value.bgImagePath?.let { old -> runCatching { File(old).delete() } }
                prefsStore.setBgImagePath(destFile.absolutePath)
                prefsStore.setHomepageBgStyle(HomepageBgStyle.CUSTOM_IMAGE)
            }.onSuccess { showToast("Custom background applied") }
                .onFailure { showToast("Failed to set background: ${it.message}") }
        }
    }

    fun removeWallpaper() {
        viewModelScope.launch(Dispatchers.IO) {
            _prefs.value.bgImagePath?.let { old -> runCatching { File(old).delete() } }
            prefsStore.setBgImagePath(null)
            if (_prefs.value.homepageBgStyle == HomepageBgStyle.CUSTOM_IMAGE) {
                prefsStore.setHomepageBgStyle(HomepageBgStyle.MATTE_GRID)
            }
            showToast("Background reset")
        }
    }

    fun setBgScaleMode(mode: BgImageScaleMode) = viewModelScope.launch { prefsStore.setBgImageScaleMode(mode) }
    fun setBgOffsets(x: Float, y: Float) = viewModelScope.launch { prefsStore.setBgImageOffsets(x, y) }
    fun setBgBlurDp(blur: Float) = viewModelScope.launch { prefsStore.setBgBlurDp(blur) }
    fun setBgDimAlpha(dim: Float) = viewModelScope.launch { prefsStore.setBgDimAlpha(dim) }
    fun setBgOpacity(opacity: Float) = viewModelScope.launch { prefsStore.setBgOpacity(opacity) }
    fun setBgGradientColors(c1: Long, c2: Long, c3: Long) = viewModelScope.launch { prefsStore.setBgGradientColors(c1, c2, c3) }
    fun setToolbarAppearance(mode: ToolbarAppearance) = viewModelScope.launch { prefsStore.setToolbarAppearance(mode) }
    fun setIconStyle(mode: IconStyleMode) = viewModelScope.launch { prefsStore.setIconStyle(mode) }
    fun setUiFontScale(scale: Float) = viewModelScope.launch { prefsStore.setUiFontScale(scale) }
    fun setButtonShape(shape: ButtonShapeStyle) = viewModelScope.launch { prefsStore.setButtonShape(shape) }
    fun setUiSpacing(density: UiSpacingDensity) = viewModelScope.launch { prefsStore.setUiSpacing(density) }
    fun setTransparentPanels(enabled: Boolean) = viewModelScope.launch { prefsStore.setTransparentPanels(enabled) }
    fun resetAppearanceToDefault() = viewModelScope.launch {
        _prefs.value.bgImagePath?.let { old -> runCatching { File(old).delete() } }
        prefsStore.resetAppearanceToDefault()
        showToast("Appearance reset to Mono Default")
    }

    // --- Core Navigation & Tab Sessions ---

    fun getOrCreateSessionForTab(tab: BrowserTab): ChromiumWebViewSession {
        val session = webViewPool.getOrCreateSession(
            tabId = tab.id,
            profileId = tab.profileId,
            isPrivate = tab.isPrivate,
            initialDesktopMode = tab.desktopMode,
        )
        if (tab.url.isNotBlank() && session.webView.url.isNullOrBlank()) {
            session.loadUrl(tab.url)
        }
        return session
    }

    fun navigateToInput(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.startsWith(">")) {
            executeCommand(trimmed.removePrefix(">").trim())
            _omniboxSuggestions.value = emptyList()
            return
        }
        val resolved = BrowserUrlUtils.resolveInput(trimmed, _prefs.value)
        if (resolved.isBlank()) return
        _omniboxSuggestions.value = emptyList()

        val targetHost = BrowserUrlUtils.extractHost(resolved)
        val matchedRule = workspaceRules.value.firstOrNull { rule ->
            val pattern = rule.domainPattern.lowercase().trim()
            pattern.isNotEmpty() && (targetHost == pattern || targetHost.endsWith(".$pattern"))
        }
        if (matchedRule != null && matchedRule.workspaceId != _prefs.value.activeWorkspaceId && activeTab.value?.isPrivate != true) {
            val wsName = workspaces.value.firstOrNull { it.id == matchedRule.workspaceId }?.name ?: matchedRule.workspaceId
            viewModelScope.launch {
                prefsStore.setActiveWorkspaceId(matchedRule.workspaceId)
                createNewTab(initialUrl = resolved, workspaceId = matchedRule.workspaceId, switchTo = true)
                showToast("Routed to $wsName workspace")
            }
            return
        }

        val current = activeTab.value ?: return
        loadUrlInTab(current.id, resolved)
    }

    fun executeCommand(commandInput: String) {
        val cmd = commandInput.trim().lowercase()
        when {
            cmd == "new" || cmd == "tab" -> createNewTab()
            cmd == "private" || cmd == "incognito" -> createNewTab(isPrivate = true)
            cmd == "reader" -> openReaderMode()
            cmd == "translate" -> setTranslateSheetOpen(true)
            cmd == "profiles" -> navigateTo(BrowserDestination.Profiles)
            cmd == "themes" || cmd == "theme" -> navigateTo(BrowserDestination.ThemeStudio)
            cmd == "webapps" || cmd == "apps" -> navigateTo(BrowserDestination.WebApps)
            cmd == "desktop" -> toggleDesktopMode()
            cmd == "split" -> toggleSplitScreen()
            cmd == "burn" || cmd == "nuke" -> burnSession()
            cmd == "clear" -> clearBrowsingData(true, true, true, false)
            cmd == "bookmarks" -> navigateTo(BrowserDestination.Bookmarks)
            cmd == "history" -> navigateTo(BrowserDestination.History)
            cmd == "downloads" -> navigateTo(BrowserDestination.Downloads)
            cmd == "filger" || cmd == "server" -> openFilgerSheet()
            cmd == "settings" -> navigateTo(BrowserDestination.Settings)
            cmd == "adblock" || cmd == "shield" -> navigateTo(BrowserDestination.AdBlockSettings)
            cmd == "plugins" || cmd == "extensions" -> navigateTo(BrowserDestination.PluginsAndExtensions)
            cmd == "qr" -> openQrCodeForActiveTab()
            cmd == "save" || cmd == "offline" -> saveActivePageOffline()
            cmd == "toc" -> openTableOfContents()
            cmd == "overlays" || cmd == "tools" -> overlayStore.openHub()
            cmd == "notes" -> overlayStore.summonOverlay(OverlayToolId.STICKY_NOTE)
            cmd == "pomodoro" -> overlayStore.summonOverlay(OverlayToolId.POMODORO_TIMER)
            cmd == "calc" || cmd == "calculator" -> overlayStore.summonOverlay(OverlayToolId.FLOATING_CALCULATOR)
            cmd == "color" -> overlayStore.summonOverlay(OverlayToolId.COLOR_PICKER)
            cmd.startsWith("workspace ") -> {
                val targetName = cmd.removePrefix("workspace ").trim()
                val ws = workspaces.value.firstOrNull { it.name.equals(targetName, true) || it.id.equals(targetName, true) }
                if (ws != null) {
                    switchWorkspace(ws.id)
                    showToast("Switched to ${ws.name}")
                } else {
                    showToast("Workspace '$targetName' not found")
                }
            }
            else -> showToast("Unknown command: >$commandInput")
        }
    }

    fun loadUrlInTab(tabId: String, url: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val normalized = BrowserUrlUtils.resolveInput(url, _prefs.value)
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) {
                    it.copy(
                        url = normalized,
                        title = BrowserUrlUtils.formatDisplayUrl(normalized).ifBlank { normalized },
                        isLoading = true,
                        progress = 10,
                        isSecureHttps = normalized.startsWith("https://", true),
                        isTranslated = false,
                        isTranslating = false,
                        translatedLanguage = null,
                        lastAccessedAt = System.currentTimeMillis(),
                    )
                } else it
            }
        }
        _chromeHidden.value = false
        _addressBarExpanded.value = false
        _destination.value = BrowserDestination.Browser
        val session = webViewPool.getOrCreateSession(tab.id, tab.profileId, tab.isPrivate, tab.desktopMode)
        session.loadUrl(normalized)
        persistTabIfNormal(tabId)
    }

    fun goHome() {
        val tab = activeTab.value ?: return
        webViewPool.destroySession(tab.id)
        _standaloneWebApp.value = null
        _tabs.update { list ->
            list.map {
                if (it.id == tab.id) {
                    it.copy(
                        url = "",
                        title = "Mono Home",
                        isLoading = false,
                        progress = 0,
                        canGoBack = false,
                        canGoForward = false,
                        favicon = null,
                        errorDescription = null,
                        articleDetected = false,
                        isTranslated = false,
                        isTranslating = false,
                        translatedLanguage = null,
                    )
                } else it
            }
        }
        _findBarVisible.value = false
        _chromeHidden.value = false
        _addressBarExpanded.value = false
        _destination.value = BrowserDestination.Browser
        persistTabIfNormal(tab.id)
    }

    fun goBack() {
        val tab = activeTab.value ?: return
        val session = webViewPool.getSession(tab.id)
        if (session != null && session.webView.canGoBack()) {
            session.goBack()
        } else if (!tab.isHomepage) {
            goHome()
        }
    }

    fun goForward() {
        val tab = activeTab.value ?: return
        webViewPool.getSession(tab.id)?.goForward()
    }

    fun reloadOrStop() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        val session = getOrCreateSessionForTab(tab)
        if (tab.isLoading) session.stopLoading() else session.reload()
    }

    fun switchAdjacentTab(delta: Int) {
        val wsTabs = _tabs.value.filter { it.workspaceId == _prefs.value.activeWorkspaceId }
        if (wsTabs.size < 2) return
        val currentIdx = wsTabs.indexOfFirst { it.id == _activeTabId.value }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).coerceIn(0, wsTabs.lastIndex)
        if (nextIdx != currentIdx) {
            switchToTab(wsTabs[nextIdx].id)
        }
    }

    fun toggleSplitScreen() {
        val next = !_splitScreenEnabled.value
        _splitScreenEnabled.value = next
        _activePaneIndex.value = 0
        if (next) {
            val currentId = _activeTabId.value
            val candidate = _tabs.value.firstOrNull { it.id != currentId && it.workspaceId == _prefs.value.activeWorkspaceId }
                ?: createNewTab(switchTo = false)
            _secondaryTabId.value = candidate.id
            showToast("Split-screen dual view enabled")
        } else {
            showToast("Single view")
        }
    }

    fun focusPane(paneIndex: Int) {
        _activePaneIndex.value = paneIndex.coerceIn(0, 1)
    }

    fun setSecondaryTab(tabId: String) {
        _secondaryTabId.value = tabId
        _activePaneIndex.value = 1
    }

    fun createNewTab(
        initialUrl: String = "",
        isPrivate: Boolean = false,
        workspaceId: String = _prefs.value.activeWorkspaceId,
        switchTo: Boolean = true,
        groupId: String? = null,
        groupName: String? = null,
    ): BrowserTab {
        val pid = _prefs.value.activeProfileId
        val resolvedUrl = if (initialUrl.isNotBlank()) BrowserUrlUtils.resolveInput(initialUrl, _prefs.value) else ""
        val tab = BrowserTab(
            profileId = pid,
            workspaceId = workspaceId,
            url = resolvedUrl,
            title = if (resolvedUrl.isBlank()) (if (isPrivate) "Private Tab" else "Mono Home") else BrowserUrlUtils.formatDisplayUrl(resolvedUrl),
            isPrivate = isPrivate,
            groupId = groupId,
            groupName = groupName,
            desktopMode = _prefs.value.desktopModeByDefault,
            sortOrder = _tabs.value.size,
        )
        _tabs.update { it + tab }
        overlayStore.recordTabOpened()
        if (switchTo) {
            if (_splitScreenEnabled.value && _activePaneIndex.value == 1) {
                _secondaryTabId.value = tab.id
            } else {
                _activeTabId.value = tab.id
            }
            _chromeHidden.value = false
            _addressBarExpanded.value = false
            _destination.value = BrowserDestination.Browser
        }
        if (resolvedUrl.isNotBlank()) {
            val session = webViewPool.getOrCreateSession(tab.id, tab.profileId, tab.isPrivate, tab.desktopMode)
            session.loadUrl(resolvedUrl)
        }
        if (!isPrivate) {
            viewModelScope.launch(Dispatchers.IO) { db.savedTabDao().upsert(tab.toSavedEntity()) }
        }
        return tab
    }

    fun switchToTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (target.workspaceId != _prefs.value.activeWorkspaceId) {
            viewModelScope.launch { prefsStore.setActiveWorkspaceId(target.workspaceId) }
        }
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(lastAccessedAt = System.currentTimeMillis()) else it }
        }
        if (_splitScreenEnabled.value && _activePaneIndex.value == 1) {
            _secondaryTabId.value = tabId
        } else {
            _activeTabId.value = tabId
        }
        _findBarVisible.value = false
        _chromeHidden.value = false
        _addressBarExpanded.value = false
        _destination.value = BrowserDestination.Browser
        persistTabIfNormal(tabId)
    }

    fun closeTab(tabId: String) {
        val closing = _tabs.value.firstOrNull { it.id == tabId } ?: return
        webViewPool.destroySession(tabId)
        adBlockEngine.resetTabStats(tabId)
        filgerSniffer.clearTab(tabId)

        if (!closing.isPrivate && closing.url.isNotBlank()) {
            _closedTabs.update { list ->
                (listOf(ClosedTabRecord(closing.profileId, closing.workspaceId, closing.url, closing.title, closing.groupId, closing.groupName)) + list).take(15)
            }
        }

        val pid = _prefs.value.activeProfileId
        val remaining = _tabs.value.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val replacement = BrowserTab(
                profileId = pid,
                workspaceId = _prefs.value.activeWorkspaceId,
                url = "",
                title = "Mono Home",
                desktopMode = _prefs.value.desktopModeByDefault,
            )
            _tabs.value = listOf(replacement)
            _activeTabId.value = replacement.id
            _secondaryTabId.value = null
            _splitScreenEnabled.value = false
            viewModelScope.launch(Dispatchers.IO) {
                db.savedTabDao().deleteById(tabId)
                db.savedTabDao().upsert(replacement.toSavedEntity())
            }
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                val sameWs = remaining.filter { it.workspaceId == _prefs.value.activeWorkspaceId }
                _activeTabId.value = (sameWs.maxByOrNull { it.lastAccessedAt } ?: remaining.last()).id
            }
            if (_secondaryTabId.value == tabId) {
                _secondaryTabId.value = remaining.firstOrNull { it.id != _activeTabId.value }?.id
                if (_secondaryTabId.value == null) _splitScreenEnabled.value = false
            }
            viewModelScope.launch(Dispatchers.IO) { db.savedTabDao().deleteById(tabId) }
        }
    }

    fun closeAllTabsInWorkspace(workspaceId: String, privateOnly: Boolean? = null) {
        val pid = _prefs.value.activeProfileId
        val toClose = _tabs.value.filter {
            it.workspaceId == workspaceId && (privateOnly == null || it.isPrivate == privateOnly)
        }
        toClose.forEach { tab ->
            webViewPool.destroySession(tab.id)
            if (!tab.isPrivate && tab.url.isNotBlank()) {
                _closedTabs.update { (listOf(ClosedTabRecord(tab.profileId, tab.workspaceId, tab.url, tab.title, tab.groupId, tab.groupName)) + it).take(15) }
            }
        }
        val remaining = _tabs.value.filterNot { it in toClose }
        if (remaining.none { it.workspaceId == workspaceId && !it.isPrivate }) {
            val fresh = BrowserTab(
                profileId = pid,
                workspaceId = workspaceId,
                url = "",
                title = "Mono Home",
                desktopMode = _prefs.value.desktopModeByDefault,
            )
            _tabs.value = remaining + fresh
            _activeTabId.value = fresh.id
            viewModelScope.launch(Dispatchers.IO) {
                toClose.forEach { db.savedTabDao().deleteById(it.id) }
                db.savedTabDao().upsert(fresh.toSavedEntity())
            }
        } else {
            _tabs.value = remaining
            if (_activeTabId.value in toClose.map { it.id }) {
                _activeTabId.value = remaining.firstOrNull { it.workspaceId == workspaceId }?.id ?: remaining.first().id
            }
            viewModelScope.launch(Dispatchers.IO) {
                toClose.forEach { db.savedTabDao().deleteById(it.id) }
            }
        }
    }

    fun burnSession() {
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch {
            webViewPool.destroyAll()
            filgerSniffer.clearAll()
            webViewPool.clearAllBrowsingData(profileId = pid, clearCookies = true, clearCache = true)
            withContext(Dispatchers.IO) {
                db.savedTabDao().deleteByProfile(pid)
                db.historyDao().clearByProfile(pid)
            }
            _closedTabs.value = emptyList()
            _splitScreenEnabled.value = false
            _secondaryTabId.value = null
            _activePaneIndex.value = 0
            _standaloneWebApp.value = null
            val cleanTab = BrowserTab(
                profileId = pid,
                workspaceId = _prefs.value.activeWorkspaceId,
                url = "",
                title = "Mono Home",
                desktopMode = _prefs.value.desktopModeByDefault,
            )
            _tabs.value = listOf(cleanTab)
            _activeTabId.value = cleanTab.id
            _destination.value = BrowserDestination.Browser
            withContext(Dispatchers.IO) { db.savedTabDao().upsert(cleanTab.toSavedEntity()) }
            showToast("Session burned · Profile cookies, cache, tabs & history wiped")
        }
    }

    fun handleAutoWipeOnExit() {
        val p = _prefs.value
        if (!p.autoWipeOnExit) return
        webViewPool.clearAllBrowsingData(profileId = p.activeProfileId, clearCookies = true, clearCache = true)
        viewModelScope.launch(Dispatchers.IO) {
            db.historyDao().clearByProfile(p.activeProfileId)
        }
    }

    fun restoreRecentlyClosedTab() {
        val record = _closedTabs.value.firstOrNull() ?: return
        _closedTabs.update { it.drop(1) }
        createNewTab(
            initialUrl = record.url,
            isPrivate = false,
            workspaceId = record.workspaceId,
            switchTo = true,
            groupId = record.groupId,
            groupName = record.groupName,
        )
    }

    fun togglePinTab(tabId: String) {
        _tabs.update { list -> list.map { if (it.id == tabId) it.copy(isPinned = !it.isPinned) else it } }
        persistTabIfNormal(tabId)
    }

    fun assignTabToGroup(tabId: String, groupName: String?) {
        val clean = groupName?.trim()?.takeIf { it.isNotEmpty() }
        val groupId = clean?.lowercase()?.replace(" ", "_")
        _tabs.update { list -> list.map { if (it.id == tabId) it.copy(groupId = groupId, groupName = clean) else it } }
        persistTabIfNormal(tabId)
    }

    fun switchWorkspace(workspaceId: String) {
        viewModelScope.launch {
            prefsStore.setActiveWorkspaceId(workspaceId)
            val wsTabs = _tabs.value.filter { it.workspaceId == workspaceId }
            if (wsTabs.isEmpty()) {
                createNewTab(workspaceId = workspaceId, switchTo = true)
            } else {
                val latest = wsTabs.maxByOrNull { it.lastAccessedAt } ?: wsTabs.first()
                _activeTabId.value = latest.id
            }
        }
    }

    fun createWorkspace(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            val id = "ws_${UUID.randomUUID().toString().take(8)}"
            val count = db.workspaceDao().getAll(pid).size
            db.workspaceDao().upsert(
                WorkspaceEntity(id = id, profileId = pid, name = clean, iconName = "folder", sortOrder = count, isDefault = false)
            )
            withContext(Dispatchers.Main) { switchWorkspace(id) }
        }
    }

    fun deleteWorkspace(workspace: WorkspaceEntity) {
        if (workspace.isDefault) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch {
            val tabsToRemove = _tabs.value.filter { it.workspaceId == workspace.id }
            tabsToRemove.forEach { webViewPool.destroySession(it.id) }
            _tabs.update { it.filterNot { tab -> tab.workspaceId == workspace.id } }
            db.savedTabDao().deleteByWorkspace(workspace.id)
            db.workspaceDao().deleteCustom(workspace.id)
            if (_prefs.value.activeWorkspaceId == workspace.id) {
                switchWorkspace(DefaultWorkspaces.personalIdFor(pid))
            }
        }
    }

    fun addWorkspaceRule(domainPattern: String, workspaceId: String) {
        val clean = domainPattern.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/")
        if (clean.isBlank()) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            db.workspaceRuleDao().upsert(WorkspaceRuleEntity(profileId = pid, domainPattern = clean, workspaceId = workspaceId))
        }
    }

    fun deleteWorkspaceRule(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.workspaceRuleDao().deleteById(id) }
    }

    fun toggleDesktopMode() {
        val tab = activeTab.value ?: return
        val next = !tab.desktopMode
        _tabs.update { list -> list.map { if (it.id == tab.id) it.copy(desktopMode = next) else it } }
        webViewPool.getSession(tab.id)?.setDesktopMode(next)
        persistTabIfNormal(tab.id)
        showToast(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun toggleBookmarkForActiveTab() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        val pid = tab.profileId
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.bookmarkDao().findByUrl(pid, tab.url)
            if (existing != null) {
                db.bookmarkDao().deleteByUrl(pid, tab.url)
                showToast("Bookmark removed")
            } else {
                db.bookmarkDao().upsert(
                    BookmarkEntity(
                        profileId = pid,
                        url = tab.url,
                        title = tab.title.ifBlank { BrowserUrlUtils.formatDisplayUrl(tab.url) },
                    )
                )
                showToast("Bookmarked")
            }
        }
    }

    fun exportBookmarksToUri(uri: Uri) {
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val all = db.bookmarkDao().observeAll(pid).first()
                val html = BookmarkHtmlCodec.exportToHtml(all)
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot write destination file")
                all.size
            }.onSuccess { count -> showToast("Exported $count bookmarks") }
                .onFailure { showToast("Export failed: ${it.message}") }
        }
    }

    fun importBookmarksFromUri(uri: Uri) {
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val html = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read file")
                val imported = BookmarkHtmlCodec.importFromHtml(html)
                imported.forEach { db.bookmarkDao().upsert(it.copy(profileId = pid)) }
                imported.size
            }.onSuccess { count -> showToast("Imported $count bookmarks") }
                .onFailure { showToast("Import failed: ${it.message}") }
        }
    }

    fun saveActivePageOffline() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) return
        val session = webViewPool.getSession(tab.id) ?: return
        val dir = File(app.filesDir, "downloads").apply { mkdirs() }
        val safeName = tab.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40).ifBlank { "saved_page" }
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.mhtml")

        session.saveWebArchive(outFile.absolutePath) { savedPath ->
            if (savedPath != null && File(savedPath).exists()) {
                val f = File(savedPath)
                viewModelScope.launch(Dispatchers.IO) {
                    db.downloadDao().upsert(
                        DownloadEntity(
                            id = UUID.randomUUID().toString(),
                            url = tab.url,
                            fileName = f.name,
                            mimeType = "multipart/related",
                            localPath = f.absolutePath,
                            totalBytes = f.length(),
                            downloadedBytes = f.length(),
                            status = DownloadStatus.COMPLETED.name,
                        )
                    )
                }
                showToast("Saved offline archive (${f.name})")
            } else {
                showToast("Unable to save offline archive")
            }
        }
    }

    fun addShortcut(title: String, rawUrl: String) {
        val url = BrowserUrlUtils.resolveInput(rawUrl, _prefs.value)
        if (url.isBlank()) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.bookmarkDao().findByUrl(pid, url)
            db.bookmarkDao().upsert(
                BookmarkEntity(
                    id = existing?.id ?: 0,
                    profileId = pid,
                    url = url,
                    title = title.trim().ifBlank { BrowserUrlUtils.formatDisplayUrl(url) },
                    folder = existing?.folder ?: "Shortcuts",
                    isShortcut = true,
                )
            )
        }
    }

    fun toggleShortcut(bookmark: BookmarkEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().upsert(bookmark.copy(isShortcut = !bookmark.isShortcut))
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.bookmarkDao().deleteById(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.historyDao().deleteById(id) }
    }

    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookiesAndSiteData: Boolean,
        clearCache: Boolean,
        clearPermissions: Boolean,
    ) {
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            if (clearHistory) db.historyDao().clearByProfile(pid)
            if (clearPermissions) db.sitePermissionDao().clearByProfile(pid)
            withContext(Dispatchers.Main) {
                webViewPool.clearAllBrowsingData(profileId = pid, clearCookies = clearCookiesAndSiteData, clearCache = clearCache)
            }
            showToast("Selected browsing data cleared")
        }
    }

    fun toggleSiteAdBlock(host: String) {
        if (host.isBlank()) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.sitePermissionDao().getByHost(pid, host)
            val nextEnabled = !(existing?.adBlockEnabled ?: true)
            db.sitePermissionDao().upsert(
                (existing ?: SitePermissionEntity(profileId = pid, host = host)).copy(
                    adBlockEnabled = nextEnabled,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            adBlockEngine.setSiteAdBlockEnabled(host, nextEnabled)
            withContext(Dispatchers.Main) {
                activeTab.value?.let { webViewPool.getSession(it.id)?.reload() }
            }
        }
    }

    fun toggleSiteThirdPartyCookies(host: String) {
        if (host.isBlank()) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.sitePermissionDao().getByHost(pid, host)
            val next = !(existing?.thirdPartyCookiesAllowed ?: false)
            db.sitePermissionDao().upsert(
                (existing ?: SitePermissionEntity(profileId = pid, host = host)).copy(
                    thirdPartyCookiesAllowed = next,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun toggleSiteJavaScript(host: String) {
        if (host.isBlank()) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.sitePermissionDao().getByHost(pid, host)
            val next = !(existing?.allowJavaScript ?: true)
            db.sitePermissionDao().upsert(
                (existing ?: SitePermissionEntity(profileId = pid, host = host)).copy(
                    allowJavaScript = next,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            withContext(Dispatchers.Main) {
                activeTab.value?.let {
                    webViewPool.getSession(it.id)?.applySettings(_prefs.value)
                    webViewPool.getSession(it.id)?.reload()
                }
            }
        }
    }

    fun updateSitePermission(
        host: String,
        camera: PermissionState? = null,
        microphone: PermissionState? = null,
        location: PermissionState? = null,
    ) {
        if (host.isBlank()) return
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.sitePermissionDao().getByHost(pid, host)
                ?: SitePermissionEntity(profileId = pid, host = host)
            db.sitePermissionDao().upsert(
                existing.copy(
                    camera = camera?.name ?: existing.camera,
                    microphone = microphone?.name ?: existing.microphone,
                    location = location?.name ?: existing.location,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun deleteSitePermission(host: String) {
        val pid = _prefs.value.activeProfileId
        viewModelScope.launch(Dispatchers.IO) { db.sitePermissionDao().deleteByHost(pid, host) }
    }

    fun resolvePendingSitePermission(allow: Boolean, rememberChoice: Boolean) {
        val pending = _pendingPermission.value ?: return
        _pendingPermission.value = null
        pending.onResult(allow)
        if (rememberChoice && pending.host.isNotBlank()) {
            val state = if (allow) PermissionState.ALLOW else PermissionState.BLOCK
            updateSitePermission(
                host = pending.host,
                camera = if (SiteCapability.CAMERA in pending.permissions) state else null,
                microphone = if (SiteCapability.MICROPHONE in pending.permissions) state else null,
                location = if (SiteCapability.LOCATION in pending.permissions) state else null,
            )
        }
    }

    fun resolveExternalRedirect(allow: Boolean) {
        val pending = _pendingExternalRedirect.value ?: return
        _pendingExternalRedirect.value = null
        if (allow) pending.onAllow()
    }

    fun onFilePickerResult(uris: Array<Uri>?) {
        pendingFileCallback?.onReceiveValue(uris)
        pendingFileCallback = null
        _pendingFilePickerMimeTypes.value = null
    }

    fun updateOmniboxQuery(query: String) {
        val clean = query.trim()
        val pid = _prefs.value.activeProfileId
        if (clean.startsWith(">")) {
            val needle = clean.removePrefix(">").trim().lowercase()
            val commands = listOf(
                OmniboxSuggestion("New Tab", ">new", false, "new"),
                OmniboxSuggestion("New Private Tab", ">private", false, "private"),
                OmniboxSuggestion("Switch Profiles", ">profiles", false, "profiles"),
                OmniboxSuggestion("Open Theme Studio", ">themes", false, "themes"),
                OmniboxSuggestion("Translate Page", ">translate", false, "translate"),
                OmniboxSuggestion("Open Web Apps", ">webapps", false, "webapps"),
                OmniboxSuggestion("Open Reader Mode", ">reader", false, "reader"),
                OmniboxSuggestion("Toggle Split-Screen View", ">split", false, "split"),
                OmniboxSuggestion("Toggle Desktop Site", ">desktop", false, "desktop"),
                OmniboxSuggestion("Burn Session (Wipe Everything)", ">burn", false, "burn"),
                OmniboxSuggestion("Open Plugins & Extensions (20)", ">plugins", false, "plugins"),
                OmniboxSuggestion("Open 30 Browser Overlays", ">overlays", false, "overlays"),
                OmniboxSuggestion("Quick Sticky Note Overlay", ">notes", false, "notes"),
                OmniboxSuggestion("Pomodoro Timer Overlay", ">pomodoro", false, "pomodoro"),
                OmniboxSuggestion("Floating Calculator Overlay", ">calc", false, "calc"),
                OmniboxSuggestion("Color Picker Overlay", ">color", false, "color"),
                OmniboxSuggestion("Generate Offline QR Code", ">qr", false, "qr"),
                OmniboxSuggestion("Save Page Offline (MHTML)", ">save", false, "save"),
                OmniboxSuggestion("Extract Table of Contents", ">toc", false, "toc"),
                OmniboxSuggestion("Open Bookmarks", ">bookmarks", false, "bookmarks"),
                OmniboxSuggestion("Open History", ">history", false, "history"),
                OmniboxSuggestion("Open Downloads", ">downloads", false, "downloads"),
                OmniboxSuggestion("Open Filger Server Client", ">filger", false, "filger"),
                OmniboxSuggestion("Open Ad Blocker", ">adblock", false, "adblock"),
                OmniboxSuggestion("Open Settings", ">settings", false, "settings"),
            ) + workspaces.value.map { ws ->
                OmniboxSuggestion("Switch to Workspace: ${ws.name}", ">workspace ${ws.name}", false, "workspace ${ws.name}")
            }
            _omniboxSuggestions.value = commands.filter {
                needle.isEmpty() || it.title.lowercase().contains(needle) || it.url.lowercase().contains(needle)
            }.take(8)
            return
        }

        if (clean.length < 2) {
            _omniboxSuggestions.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val bms = db.bookmarkDao().search(pid, clean).map {
                OmniboxSuggestion(it.title, it.url, isBookmark = true)
            }
            val hist = db.historyDao().search(pid, clean)
                .filter { h -> bms.none { it.url == h.url } }
                .map { OmniboxSuggestion(it.title, it.url, isBookmark = false) }
            _omniboxSuggestions.value = (bms + hist).take(7)
        }
    }

    fun openReaderMode() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        val session = webViewPool.getSession(tab.id) ?: return
        _readerLoading.value = true
        _readerArticle.value = null
        _destination.value = BrowserDestination.ReaderMode
        session.extractReaderArticle { article ->
            _readerLoading.value = false
            _readerArticle.value = article
        }
    }

    fun openTableOfContents() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        val session = webViewPool.getSession(tab.id) ?: return
        session.extractTableOfContents { headings ->
            if (headings.isEmpty()) {
                showToast("No headings found on this page")
            } else {
                _tocHeadings.value = headings
            }
        }
    }

    fun jumpToTocHeading(index: Int) {
        val tab = activeTab.value ?: return
        webViewPool.getSession(tab.id)?.scrollToTocIndex(index)
        _tocHeadings.value = null
    }

    fun dismissToc() {
        _tocHeadings.value = null
    }

    fun openFindInPage() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        _chromeHidden.value = false
        _findBarVisible.value = true
    }

    fun closeFindInPage() {
        _findBarVisible.value = false
        activeTab.value?.let { webViewPool.getSession(it.id)?.clearFindInPage() }
    }

    fun updateFindQuery(query: String) {
        activeTab.value?.let { webViewPool.getSession(it.id)?.findInPage(query) }
    }

    fun findNext(forward: Boolean) {
        activeTab.value?.let { webViewPool.getSession(it.id)?.findNext(forward) }
    }

    fun copyActiveUrl() {
        val rawUrl = activeTab.value?.url?.takeIf { it.isNotBlank() } ?: return
        val clean = if (_prefs.value.stripTrackingParams) {
            PrivacyUrlSanitizer.stripTrackingParameters(rawUrl)
        } else {
            com.example.browser.privacy.CleanUrlResult(rawUrl, 0)
        }
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("URL", clean.cleanedUrl))
        showToast(if (clean.strippedCount > 0) "Clean URL copied (${clean.strippedCount} trackers stripped)" else "URL copied")
    }

    fun shareActiveUrl() {
        val tab = activeTab.value ?: return
        if (tab.url.isBlank()) return
        val cleanUrl = if (_prefs.value.stripTrackingParams) {
            PrivacyUrlSanitizer.stripTrackingParameters(tab.url).cleanedUrl
        } else {
            tab.url
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, tab.title)
            putExtra(Intent.EXTRA_TEXT, cleanUrl)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(Intent.createChooser(intent, "Share clean link").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun openQrCodeForActiveTab() {
        val url = activeTab.value?.url?.takeIf { it.isNotBlank() } ?: return
        _qrCodeUrl.value = PrivacyUrlSanitizer.stripTrackingParameters(url).cleanedUrl
    }

    fun dismissQrCode() {
        _qrCodeUrl.value = null
    }

    fun openActiveUrlExternally() {
        val tab = activeTab.value ?: return
        if (tab.url.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tab.url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        }.onFailure { showToast("No external app found for this link") }
    }

    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val isWebAppMode = intent.getBooleanExtra(WebAppInstaller.EXTRA_WEB_APP_MODE, false)
        val webAppId = intent.getStringExtra(WebAppInstaller.EXTRA_WEB_APP_ID)
        val webAppUrl = intent.getStringExtra(WebAppInstaller.EXTRA_WEB_APP_URL) ?: intent.dataString
        val webAppTitle = intent.getStringExtra(WebAppInstaller.EXTRA_WEB_APP_TITLE) ?: "Web App"
        val webAppProfileId = intent.getStringExtra(WebAppInstaller.EXTRA_WEB_APP_PROFILE_ID)

        if (isWebAppMode && !webAppUrl.isNullOrBlank()) {
            viewModelScope.launch {
                if (!_isInitialized.value) _isInitialized.first { it }
                val stored = webAppId?.let { db.webAppDao().getById(it) }
                    ?: WebAppEntity(
                        id = webAppId ?: "shortcut",
                        profileId = webAppProfileId ?: _prefs.value.activeProfileId,
                        url = webAppUrl,
                        title = webAppTitle,
                    )
                launchWebApp(stored)
            }
            return
        }

        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            val sharedUrl = FilgerUrlNormalizer.extractUrlFromSharedText(sharedText)
            if (!sharedUrl.isNullOrBlank()) {
                _standaloneWebApp.value = null
                viewModelScope.launch {
                    if (!_isInitialized.value) _isInitialized.first { it }
                    _destination.value = BrowserDestination.Browser
                    openFilgerSheet(initialTab = 0, prefillUrl = sharedUrl)
                }
            }
            return
        }

        if (intent.action == Intent.ACTION_VIEW) {
            val data = intent.dataString
            if (!data.isNullOrBlank() && (data.startsWith("http://") || data.startsWith("https://"))) {
                _standaloneWebApp.value = null
                viewModelScope.launch {
                    if (!_isInitialized.value) _isInitialized.first { it }
                    createNewTab(initialUrl = data, isPrivate = false, switchTo = true)
                }
            }
        }
    }

    fun updateFilterSubscriptionsNow() {
        if (_isUpdatingFilters.value) return
        viewModelScope.launch {
            _isUpdatingFilters.value = true
            val res = adBlockEngine.updateAllSubscriptions()
            _isUpdatingFilters.value = false
            res.onSuccess { count -> showToast("Updated $count filter list(s)") }
                .onFailure { showToast("Filter update failed: ${it.message}") }
        }
    }

    fun addCustomSubscription(name: String, url: String) {
        viewModelScope.launch {
            _isUpdatingFilters.value = true
            val res = adBlockEngine.addCustomSubscription(name, url)
            _isUpdatingFilters.value = false
            res.onSuccess { showToast("Added filter list: ${it.name}") }
                .onFailure { showToast("Failed to add list: ${it.message}") }
        }
    }

    fun restoreDefaultFilters() {
        viewModelScope.launch {
            adBlockEngine.restoreDefaultFilters()
            showToast("Default filters restored")
        }
    }

    fun getTabBlockedEvents(tabId: String): List<BlockedEvent> = adBlockEngine.getTabBlockedEvents(tabId)
    fun getTabBlockedCount(tabId: String): Long = adBlockEngine.getTabBlockedCount(tabId)

    fun navigateTo(dest: BrowserDestination) {
        _menuSheetOpen.value = false
        _siteShieldOpen.value = false
        _translateSheetOpen.value = false
        _destination.value = dest
    }

    fun setSiteShieldOpen(open: Boolean) { _siteShieldOpen.value = open }
    fun setMenuSheetOpen(open: Boolean) { _menuSheetOpen.value = open }
    fun setChromeHidden(hidden: Boolean) { _chromeHidden.value = hidden }
    fun setAddressBarExpanded(expanded: Boolean) {
        _addressBarExpanded.value = expanded
        if (expanded) _chromeHidden.value = false
    }
    fun showToast(msg: String) { _toastMessage.value = msg }
    fun consumeToast() { _toastMessage.value = null }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsStore.setThemeMode(mode) }
    fun setAddressBarPosition(pos: AddressBarPosition) = viewModelScope.launch { prefsStore.setAddressBarPosition(pos) }
    fun setTabLayoutMode(mode: TabLayoutMode) = viewModelScope.launch { prefsStore.setTabLayoutMode(mode) }
    fun setCompactMode(enabled: Boolean) = viewModelScope.launch { prefsStore.setCompactMode(enabled) }
    fun setAutoHideToolbars(enabled: Boolean) = viewModelScope.launch {
        prefsStore.setAutoHideToolbars(enabled)
        if (!enabled) _chromeHidden.value = false
    }
    fun setShowRecentlyVisited(show: Boolean) = viewModelScope.launch { prefsStore.setShowRecentlyVisited(show) }
    fun setHomepageBgStyle(style: HomepageBgStyle) = viewModelScope.launch { prefsStore.setHomepageBgStyle(style) }
    fun setSearchEngine(id: String) = viewModelScope.launch { prefsStore.setSearchEngine(id) }
    fun setCustomSearchTemplate(template: String) = viewModelScope.launch { prefsStore.setCustomSearchTemplate(template) }
    fun setAdBlockMaster(enabled: Boolean) = viewModelScope.launch { prefsStore.setAdBlockMaster(enabled) }
    fun setTrackerProtection(enabled: Boolean) = viewModelScope.launch { prefsStore.setTrackerProtection(enabled) }
    fun setCosmeticFiltering(enabled: Boolean) = viewModelScope.launch { prefsStore.setCosmeticFiltering(enabled) }
    fun setHttpsFirst(enabled: Boolean) = viewModelScope.launch { prefsStore.setHttpsFirst(enabled) }
    fun setBlockThirdPartyCookies(enabled: Boolean) = viewModelScope.launch { prefsStore.setBlockThirdPartyCookies(enabled) }
    fun setAntiFingerprinting(enabled: Boolean) = viewModelScope.launch { prefsStore.setAntiFingerprinting(enabled) }
    fun setSendDoNotTrack(enabled: Boolean) = viewModelScope.launch { prefsStore.setSendDoNotTrack(enabled) }
    fun setStripTrackingParams(enabled: Boolean) = viewModelScope.launch { prefsStore.setStripTrackingParams(enabled) }
    fun setPopupGuard(enabled: Boolean) = viewModelScope.launch { prefsStore.setPopupGuard(enabled) }
    fun setRedirectGuard(enabled: Boolean) = viewModelScope.launch { prefsStore.setRedirectGuard(enabled) }
    fun setAutoWipeOnExit(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoWipeOnExit(enabled) }
    fun setJavaScriptEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setJavaScriptEnabled(enabled) }
    fun setDesktopModeDefault(enabled: Boolean) = viewModelScope.launch { prefsStore.setDesktopModeDefault(enabled) }
    fun setOpenExternalLinks(enabled: Boolean) = viewModelScope.launch { prefsStore.setOpenExternalLinks(enabled) }
    fun setReaderFontSize(sizeSp: Int) = viewModelScope.launch { prefsStore.setReaderFontSize(sizeSp) }
    fun setReaderTheme(theme: ReaderThemeMode) = viewModelScope.launch { prefsStore.setReaderTheme(theme) }
    fun setToolbarOrder(order: List<ToolbarActionItem>) = viewModelScope.launch { prefsStore.setToolbarOrder(order) }

    // --- 30 Browser Overlays Helpers & Host Callbacks ---

    fun summonOverlay(tool: OverlayToolId) {
        overlayStore.summonOverlay(tool)
        val tab = activeTab.value
        if (tab != null && !tab.isHomepage) {
            when (tool) {
                OverlayToolId.PAGE_OUTLINE -> overlayCallbacks.onRefreshPageOutline()
                OverlayToolId.WORD_COUNTER -> overlayCallbacks.onRefreshWordCount()
                OverlayToolId.LINK_BIN -> overlayCallbacks.onScanPageLinks()
                OverlayToolId.COLOR_PICKER -> overlayCallbacks.onPollColorPicker()
                else -> Unit
            }
        }
    }

    private fun runJsOnActiveTab(script: String, onResult: (String?) -> Unit = {}) {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        webViewPool.getSession(tab.id)?.runJavaScript(script, onResult)
    }

    private fun reapplyOverlaysToPage(tabId: String, url: String) {
        val session = webViewPool.getSession(tabId) ?: return
        val st = overlayState.value
        if (st.fontScalePercent != 100) {
            session.runJavaScript(OverlayJsBridge.buildFontResizeScript(st.fontScalePercent)) {}
        }
        if (st.pageZoomPercent != 100) {
            session.runJavaScript(OverlayJsBridge.buildPageZoomScript(st.pageZoomPercent)) {}
        }
        if (st.pageDarkActive) {
            session.runJavaScript(OverlayJsBridge.buildPageDarkToggleScript(true)) {}
        }
        if (st.readingRulerActive) {
            session.runJavaScript(
                OverlayJsBridge.buildReadingRulerScript(true, st.readingRulerTopPercent, st.readingRulerHeightPx)
            ) {}
        }
        if (st.externalLinkWarningActive) {
            session.runJavaScript(OverlayJsBridge.buildExternalLinkWarningScript(true)) {}
        }
        val pageHighlights = st.highlights.filter { it.urlKey == url }.map { it.text }
        if (pageHighlights.isNotEmpty()) {
            session.runJavaScript(OverlayJsBridge.buildApplyHighlightsScript(pageHighlights)) {}
        }
    }

    private fun decodeJsString(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        return runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
    }

    fun copyTextToClipboard(text: String, toastLabel: String = "Copied to clipboard") {
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Mono", text))
        showToast(toastLabel)
    }

    val overlayCallbacks: OverlayHostCallbacks by lazy {
        OverlayHostCallbacks(
            onHighlightPageSelection = {
                val url = activeTab.value?.url.orEmpty()
                if (url.isBlank()) {
                    showToast("Open a webpage to highlight text")
                } else {
                    runJsOnActiveTab(OverlayJsBridge.SCRIPT_GET_SELECTION_ONLY) { raw ->
                        val selected = decodeJsString(raw).trim()
                        if (selected.length < 2) {
                            showToast("Select text on the page first")
                        } else {
                            overlayStore.addHighlight(url, selected)
                            val pageTexts = overlayState.value.highlights.filter { it.urlKey == url }.map { it.text }
                            runJsOnActiveTab(OverlayJsBridge.buildApplyHighlightsScript(pageTexts))
                            showToast("Highlighted on page")
                        }
                    }
                }
            },
            onAddAndPaintHighlight = { urlKey, text ->
                overlayStore.addHighlight(urlKey, text)
                val pageTexts = overlayState.value.highlights.filter { it.urlKey == urlKey }.map { it.text }
                runJsOnActiveTab(OverlayJsBridge.buildApplyHighlightsScript(pageTexts))
            },
            onDeleteAndRepaintHighlight = { id, urlKey ->
                overlayStore.deleteHighlight(id)
                val pageTexts = overlayState.value.highlights.filter { it.urlKey == urlKey }.map { it.text }
                runJsOnActiveTab(OverlayJsBridge.buildApplyHighlightsScript(pageTexts))
            },
            onScrollToHighlight = { text ->
                runJsOnActiveTab(OverlayJsBridge.buildScrollToHighlightScript(text))
            },
            onToggleBookmark = { toggleBookmarkForActiveTab() },
            onOpenBookmarksPage = {
                overlayStore.closeActiveOverlay()
                navigateTo(BrowserDestination.Bookmarks)
            },
            onScanPageLinks = {
                val tab = activeTab.value
                if (tab == null || tab.isHomepage) {
                    _overlayPageLinks.value = emptyList()
                } else {
                    runJsOnActiveTab(OverlayJsBridge.SCRIPT_EXTRACT_PAGE_LINKS) { raw ->
                        _overlayPageLinks.value = OverlayJsBridge.parseExtractedLinks(raw)
                    }
                }
            },
            onOpenUrlInNewTab = { url ->
                createNewTab(initialUrl = url, isPrivate = activeTab.value?.isPrivate ?: false, switchTo = true)
            },
            onRefreshPageOutline = {
                val tab = activeTab.value
                if (tab == null || tab.isHomepage) {
                    _overlayTocHeadings.value = emptyList()
                } else {
                    webViewPool.getSession(tab.id)?.extractTableOfContents { list ->
                        _overlayTocHeadings.value = list
                    }
                }
            },
            onJumpToOutlineHeading = { index ->
                activeTab.value?.let { webViewPool.getSession(it.id)?.scrollToTocIndex(index) }
            },
            onSetFontScalePercent = { pct ->
                overlayStore.setFontScalePercent(pct)
                runJsOnActiveTab(OverlayJsBridge.buildFontResizeScript(pct))
            },
            onTogglePageDark = { enabled ->
                overlayStore.setPageDarkActive(enabled)
                runJsOnActiveTab(OverlayJsBridge.buildPageDarkToggleScript(enabled))
            },
            onUpdateReadingRuler = { active, topPct, heightPx ->
                overlayStore.setReadingRuler(active, topPct, heightPx)
                runJsOnActiveTab(OverlayJsBridge.buildReadingRulerScript(active, topPct, heightPx))
            },
            onRefreshWordCount = {
                runJsOnActiveTab(OverlayJsBridge.SCRIPT_WORD_COUNT) { raw ->
                    overlayStore.setWordCount(OverlayJsBridge.parseWordCount(raw))
                }
            },
            onPinPageSelectionOrSummary = { title, url ->
                runJsOnActiveTab(OverlayJsBridge.SCRIPT_GET_SELECTION_OR_SUMMARY) { raw ->
                    val text = decodeJsString(raw).trim()
                    if (text.isNotBlank()) {
                        overlayStore.addPinnedSnippet(title, url, text)
                        showToast("Snippet pinned")
                    } else {
                        showToast("No page text found to pin")
                    }
                }
            },
            onCreateNewTab = { createNewTab() },
            onOpenTabOverview = {
                overlayStore.closeActiveOverlay()
                navigateTo(BrowserDestination.TabOverview)
            },
            onCopyText = { text -> copyTextToClipboard(text) },
            onPasteFromSystemClipboard = {
                val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(app)?.toString()?.trim()
                if (!clip.isNullOrBlank()) {
                    overlayStore.addClipboardItem(clip)
                    showToast("Added from clipboard")
                } else {
                    showToast("System clipboard is empty")
                }
            },
            onToggleColorPickerArmed = { armed ->
                overlayStore.setColorPickerArmed(armed)
                runJsOnActiveTab(OverlayJsBridge.buildArmColorPickerScript(armed))
            },
            onPollColorPicker = {
                runJsOnActiveTab(OverlayJsBridge.SCRIPT_POLL_PICKED_COLOR_AND_PALETTE) { raw ->
                    val (picked, pal) = OverlayJsBridge.parseColorPollResult(raw)
                    overlayStore.updateColorResults(picked, pal)
                }
            },
            onScrollPage = { dir ->
                runJsOnActiveTab(OverlayJsBridge.buildScrollScript(dir))
            },
            onSetPageZoomPercent = { pct ->
                overlayStore.setPageZoomPercent(pct)
                runJsOnActiveTab(OverlayJsBridge.buildPageZoomScript(pct))
            },
            onClearCacheAndReload = {
                val pid = _prefs.value.activeProfileId
                webViewPool.clearAllBrowsingData(profileId = pid, clearCookies = false, clearCache = true)
                activeTab.value?.let { if (!it.isHomepage) webViewPool.getSession(it.id)?.reload() }
                showToast("Cache cleared & page reloaded")
            },
            onToggleExternalLinkWarning = { enabled ->
                overlayStore.setExternalLinkWarning(enabled)
                runJsOnActiveTab(OverlayJsBridge.buildExternalLinkWarningScript(enabled))
            },
            onExecuteShortcutAction = { action ->
                when (action) {
                    ShortcutActionType.NEW_TAB -> createNewTab()
                    ShortcutActionType.RELOAD -> reloadOrStop()
                    ShortcutActionType.GO_BACK -> goBack()
                    ShortcutActionType.SCROLL_TOP -> runJsOnActiveTab(OverlayJsBridge.buildScrollScript("top"))
                    ShortcutActionType.SCROLL_BOTTOM -> runJsOnActiveTab(OverlayJsBridge.buildScrollScript("bottom"))
                    ShortcutActionType.TOGGLE_PAGE_DARK -> {
                        val next = !overlayState.value.pageDarkActive
                        overlayStore.setPageDarkActive(next)
                        runJsOnActiveTab(OverlayJsBridge.buildPageDarkToggleScript(next))
                    }
                    ShortcutActionType.OPEN_READER -> {
                        overlayStore.closeActiveOverlay()
                        openReaderMode()
                    }
                    ShortcutActionType.CLEAR_CACHE -> {
                        val pid = _prefs.value.activeProfileId
                        webViewPool.clearAllBrowsingData(profileId = pid, clearCookies = false, clearCache = true)
                        activeTab.value?.let { if (!it.isHomepage) webViewPool.getSession(it.id)?.reload() }
                        showToast("Clean reload completed")
                    }
                }
            },
        )
    }

    fun togglePlugin(id: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.togglePlugin(id, enabled)
            activeTab.value?.let { if (!it.isHomepage) webViewPool.getSession(it.id)?.reload() }
        }
    }

    fun toggleExtension(id: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.toggleExtension(id, enabled)
            activeTab.value?.let { if (!it.isHomepage) webViewPool.getSession(it.id)?.reload() }
        }
    }

    fun setCustomCssSnippet(css: String) {
        viewModelScope.launch {
            prefsStore.setCustomCssSnippet(css)
            activeTab.value?.let { if (!it.isHomepage) webViewPool.getSession(it.id)?.reload() }
        }
    }

    private fun persistTabIfNormal(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (!tab.isPrivate) {
            viewModelScope.launch(Dispatchers.IO) { db.savedTabDao().upsert(tab.toSavedEntity()) }
        }
    }

    // -----------------------------------------------------------------------
    // Filger Server Client Actions (100% Server-Side Downloads)
    // -----------------------------------------------------------------------

    private suspend fun refreshFilgerConnectionSilently(settings: FilgerSettings) {
        filgerApiClient.testConnection(settings.serverUrl, settings.apiToken)
            .onSuccess { info ->
                _filgerMounts.value = info.mounts
                _filgerServerStatus.value = info.status
                _filgerConnectionError.value = null
                val writable = info.mounts.filter { it.isWritable }
                val currentMount = settings.defaultMountId
                if (currentMount.isBlank() || writable.none { it.id == currentMount }) {
                    val autoMount = writable.firstOrNull()?.id.orEmpty()
                    if (autoMount.isNotBlank()) {
                        filgerSettingsStore.setDefaultDestination(autoMount, settings.defaultTargetDir)
                    }
                }
            }
        filgerApiClient.listDownloads(settings)
            .onSuccess { (tasks, status) ->
                _filgerQueue.value = tasks
                _filgerServerStatus.value = status
            }
    }

    fun openFilgerSheet(initialTab: Int = 0, prefillUrl: String? = null) {
        _menuSheetOpen.value = false
        _siteShieldOpen.value = false
        _filgerSheetInitialTab.value = initialTab
        _filgerPrefillUrl.value = prefillUrl
        _filgerSheetOpen.value = true
        scanActiveTabDomMedia()
        activeTab.value?.id?.let { tid ->
            filgerSniffer.getItemsForTab(tid)
                .filter { it.category == FilgerMediaCategory.STREAM && !it.manifestParsed }
                .take(4)
                .forEach { enrichStreamManifestInBackground(tid, it) }
        }
        val settings = _filgerSettings.value
        if (settings.isConfigured) {
            viewModelScope.launch {
                if (_filgerMounts.value.isEmpty()) {
                    refreshFilgerConnectionSilently(settings)
                } else {
                    refreshFilgerQueue()
                }
            }
        }
    }

    fun closeFilgerSheet() {
        _filgerSheetOpen.value = false
        _filgerPrefillUrl.value = null
        _filgerProbeState.value = null
    }

    private fun enrichStreamManifestInBackground(tabId: String, item: CapturedMediaItem) {
        if (!manifestEnrichInFlight.add(item.key)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = filgerApiClient.fetchManifestText(
                    url = item.url,
                    headers = item.headers,
                    cookieHeader = item.cookieHeader,
                )
                res.onSuccess { (finalUrl, text) ->
                    val isHls = item.format == "HLS" || text.contains("#EXTM3U")
                    val (variants, parsedDur) = if (isHls) {
                        FilgerMediaSniffer.parseHlsPlaylistMetadata(text, finalUrl)
                    } else {
                        FilgerMediaSniffer.parseDashManifestMetadata(text)
                    }
                    var durationSec = parsedDur
                    if (isHls && durationSec <= 0 && variants.isNotEmpty() && variants[0].url.isNotBlank()) {
                        filgerApiClient.fetchManifestText(
                            url = variants[0].url,
                            headers = item.headers,
                            cookieHeader = item.cookieHeader,
                        ).onSuccess { (subUrl, subText) ->
                            val (_, subDur) = FilgerMediaSniffer.parseHlsPlaylistMetadata(subText, subUrl)
                            if (subDur > 0) durationSec = subDur
                        }
                    }
                    filgerSniffer.applyManifestMetadata(tabId, item.id, variants, durationSec)
                }
            } finally {
                manifestEnrichInFlight.remove(item.key)
            }
        }
    }

    fun probeUrlWithFilgerServer(
        url: String,
        headers: Map<String, String> = emptyMap(),
        cookieHeader: String = "",
    ) {
        val settings = _filgerSettings.value
        if (!settings.isConfigured) {
            showToast("Connect to your Filger server first")
            return
        }
        val effectiveHeaders = if (headers.isNotEmpty()) {
            headers
        } else {
            val ref = FilgerUrlNormalizer.ensureRefererUrl(activeTab.value?.url.orEmpty())
            if (ref.isNotBlank()) mapOf("Referer" to ref) else emptyMap()
        }
        _filgerProbeState.value = FilgerProbeState(
            url = url,
            headers = effectiveHeaders,
            cookieHeader = cookieHeader,
            loading = true,
        )
        viewModelScope.launch {
            filgerApiClient.probeUrl(
                settings = settings,
                url = url,
                headers = effectiveHeaders,
                cookieHeader = cookieHeader,
                includeCookies = settings.includeCookies,
            ).onSuccess { res ->
                val preferred = res.qualities.firstOrNull { it.id == "1080p" }?.id
                    ?: res.qualities.firstOrNull()?.id
                    ?: "best"
                _filgerProbeState.value = FilgerProbeState(
                    url = url,
                    headers = effectiveHeaders,
                    cookieHeader = cookieHeader,
                    loading = false,
                    result = res,
                    selectedQualityId = preferred,
                    includeSubtitles = res.subtitles.isNotEmpty(),
                )
            }.onFailure { err ->
                _filgerProbeState.value = FilgerProbeState(
                    url = url,
                    headers = effectiveHeaders,
                    cookieHeader = cookieHeader,
                    loading = false,
                    error = err.message ?: "Server probe failed",
                )
            }
        }
    }

    fun selectFilgerProbeQuality(qualityId: String) {
        _filgerProbeState.update { it?.copy(selectedQualityId = qualityId) }
    }

    fun toggleFilgerProbeSubtitles(enabled: Boolean) {
        _filgerProbeState.update { it?.copy(includeSubtitles = enabled) }
    }

    fun dismissFilgerProbe() {
        _filgerProbeState.value = null
    }

    fun sendFilgerProbeToServer() {
        val state = _filgerProbeState.value ?: return
        val res = state.result ?: return
        val chosen = res.qualities.firstOrNull { it.id == state.selectedQualityId } ?: res.qualities.firstOrNull()
        val chosenId = chosen?.id ?: "best"
        val isAudio = chosenId == "audio-m4a" || chosenId == "audio-mp3"
        val targetUrl = chosen?.url?.takeIf { it.isNotBlank() } ?: state.url
        val subLangs = if (state.includeSubtitles && !isAudio && res.subtitles.isNotEmpty()) {
            res.subtitles.take(2).joinToString(",") { it.lang }
        } else {
            ""
        }
        sendUrlToFilger(
            url = targetUrl,
            engine = if (!chosen?.url.isNullOrBlank()) "auto" else res.engine.ifBlank { "auto" },
            filename = res.filename,
            quality = if (!chosen?.url.isNullOrBlank()) "" else chosenId,
            audioOnly = isAudio,
            subtitleLangs = subLangs,
            subtitleAuto = res.subtitles.any { it.auto },
            headers = state.headers,
            cookieHeader = state.cookieHeader,
        )
        _filgerProbeState.value = null
    }

    fun connectFilgerWithQuickCode(rawCode: String) {
        val decoded = FilgerQuickConnect.decode(rawCode)
        decoded.onFailure { err ->
            val msg = err.message ?: "Invalid Quick-Connect code"
            _filgerConnectionError.value = msg
            showToast(msg)
            return
        }
        val payload = decoded.getOrThrow()
        connectFilgerManual(
            serverUrl = payload.url,
            apiToken = payload.token,
            preferredMount = payload.mount,
            preferredDir = payload.dir,
        )
    }

    fun connectFilgerManual(
        serverUrl: String,
        apiToken: String,
        preferredMount: String? = null,
        preferredDir: String? = null,
    ) {
        viewModelScope.launch {
            _filgerBusy.value = true
            _filgerConnectionError.value = null
            filgerApiClient.testConnection(serverUrl, apiToken)
                .onSuccess { info ->
                    val writable = info.mounts.filter { it.isWritable }
                    val chosenMount = when {
                        !preferredMount.isNullOrBlank() && writable.any { it.id == preferredMount } -> preferredMount
                        _filgerSettings.value.defaultMountId.isNotBlank() && writable.any { it.id == _filgerSettings.value.defaultMountId } -> _filgerSettings.value.defaultMountId
                        else -> writable.firstOrNull()?.id.orEmpty()
                    }
                    val chosenDir = preferredDir?.trim()?.ifBlank { "/" }
                        ?: _filgerSettings.value.defaultTargetDir.ifBlank { "/" }
                    filgerSettingsStore.saveConnection(
                        serverUrl = serverUrl,
                        apiToken = apiToken,
                        defaultMountId = chosenMount,
                        defaultTargetDir = chosenDir,
                        username = info.username,
                        role = info.role,
                    )
                    _filgerMounts.value = info.mounts
                    _filgerServerStatus.value = info.status
                    showToast("Connected to Filger as ${info.username}")
                    refreshFilgerQueue()
                }
                .onFailure { err ->
                    val msg = err.message ?: "Failed to connect to Filger server"
                    _filgerConnectionError.value = msg
                    showToast(msg)
                }
            _filgerBusy.value = false
        }
    }

    fun disconnectFilger() {
        viewModelScope.launch {
            filgerSettingsStore.disconnect()
            _filgerMounts.value = emptyList()
            _filgerServerStatus.value = null
            _filgerQueue.value = emptyList()
            _filgerConnectionError.value = null
            showToast("Disconnected from Filger server")
        }
    }

    fun setFilgerDestination(mountId: String, targetDir: String) {
        viewModelScope.launch {
            filgerSettingsStore.setDefaultDestination(mountId, targetDir)
        }
    }

    suspend fun listFilgerDirs(mountId: String, dirPath: String): Result<List<FilgerDirNode>> {
        return filgerApiClient.listDirectories(_filgerSettings.value, mountId, dirPath)
    }

    fun setFilgerAutoPairSubtitles(enabled: Boolean) {
        viewModelScope.launch { filgerSettingsStore.setAutoPairSubtitles(enabled) }
    }

    fun setFilgerIncludeCookies(enabled: Boolean) {
        viewModelScope.launch { filgerSettingsStore.setIncludeCookies(enabled) }
    }

    fun setFilgerFilterSegments(enabled: Boolean) {
        viewModelScope.launch { filgerSettingsStore.setFilterSegments(enabled) }
    }

    fun setFilgerShowFloatingPill(enabled: Boolean) {
        viewModelScope.launch { filgerSettingsStore.setShowFloatingPill(enabled) }
    }

    fun setFilgerInterceptDownloads(enabled: Boolean) {
        viewModelScope.launch { filgerSettingsStore.setInterceptDownloadsToServer(enabled) }
    }

    fun scanActiveTabDomMedia() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) return
        webViewPool.getSession(tab.id)?.scanDomMedia()
    }

    fun clearActiveTabFilgerMedia() {
        val tabId = activeTab.value?.id ?: return
        filgerSniffer.clearTab(tabId)
        showToast("Cleared captured media on this tab")
    }

    fun sendMediaItemToFilger(
        item: CapturedMediaItem,
        engineOverride: String = "auto",
        customFilename: String = "",
        selectedVariant: FilgerQualityVariant? = null,
    ) {
        val settings = _filgerSettings.value
        val tabId = activeTab.value?.id
        val subtitleTargets = if (item.category != FilgerMediaCategory.SUBTITLE && settings.autoPairSubtitles && tabId != null) {
            filgerSniffer.getItemsForTab(tabId)
                .filter { it.category == FilgerMediaCategory.SUBTITLE }
                .take(4)
                .map { FilgerSubtitleTarget(lang = it.lang.ifBlank { "und" }, url = it.url, ext = it.ext) }
        } else {
            emptyList()
        }

        val resolvedEngine = when {
            item.category == FilgerMediaCategory.SUBTITLE -> "http"
            engineOverride.isNotBlank() -> engineOverride
            else -> item.engine
        }

        val targetUrl = selectedVariant?.url?.takeIf { it.isNotBlank() } ?: item.url
        val qualityPreset = if (selectedVariant != null && selectedVariant.url.isBlank()) selectedVariant.id else ""

        sendUrlToFilger(
            url = targetUrl,
            engine = resolvedEngine,
            filename = customFilename.ifBlank { item.suggestedName },
            quality = qualityPreset,
            headers = item.headers,
            cookieHeader = item.cookieHeader,
            subtitleTargets = subtitleTargets,
        )
    }

    fun sendUrlToFilger(
        url: String,
        engine: String = "auto",
        filename: String = "",
        quality: String = "",
        audioOnly: Boolean = false,
        subtitleLangs: String = "",
        subtitleAuto: Boolean = false,
        headers: Map<String, String> = emptyMap(),
        cookieHeader: String = "",
        subtitleTargets: List<FilgerSubtitleTarget> = emptyList(),
    ) {
        val settings = _filgerSettings.value
        if (!settings.isConfigured) {
            openFilgerSheet(initialTab = 2, prefillUrl = url)
            showToast("Connect to your Filger server first")
            return
        }
        viewModelScope.launch {
            _filgerBusy.value = true
            val effectiveHeaders = if (headers.isNotEmpty()) {
                headers
            } else {
                val ref = FilgerUrlNormalizer.ensureRefererUrl(activeTab.value?.url.orEmpty())
                if (ref.isNotBlank()) mapOf("Referer" to ref) else emptyMap()
            }
            filgerApiClient.sendDownload(
                settings = settings,
                mountId = settings.defaultMountId,
                targetDir = settings.defaultTargetDir,
                url = url,
                engine = engine,
                filename = filename,
                quality = quality,
                audioOnly = audioOnly,
                subtitleLangs = subtitleLangs,
                subtitleAuto = subtitleAuto,
                headers = effectiveHeaders,
                cookieHeader = cookieHeader,
                includeCookies = settings.includeCookies,
                subtitleTargets = subtitleTargets,
            ).onSuccess { task ->
                val subNote = if (subtitleTargets.isNotEmpty()) " (+${subtitleTargets.size} sub)" else ""
                showToast("Server downloading: ${task.filename}$subNote")
                refreshFilgerQueue()
            }.onFailure { err ->
                showToast("Filger server error: ${err.message ?: "failed"}")
            }
            _filgerBusy.value = false
        }
    }

    fun refreshFilgerQueue() {
        val settings = _filgerSettings.value
        if (!settings.isConfigured) return
        viewModelScope.launch {
            _filgerQueueLoading.value = true
            filgerApiClient.listDownloads(settings)
                .onSuccess { (tasks, status) ->
                    _filgerQueue.value = tasks
                    _filgerServerStatus.value = status
                }
            _filgerQueueLoading.value = false
        }
    }

    fun controlFilgerTask(taskId: String, action: String) {
        val settings = _filgerSettings.value
        if (!settings.isConfigured) return
        viewModelScope.launch {
            filgerApiClient.controlDownload(settings, taskId, action)
                .onSuccess { refreshFilgerQueue() }
                .onFailure { err -> showToast("Action failed: ${err.message}") }
        }
    }

    fun openFilgerServerInTab() {
        val url = FilgerUrlNormalizer.normalizeServerUrl(_filgerSettings.value.serverUrl)
        if (url.isBlank()) return
        closeFilgerSheet()
        createNewTab(initialUrl = url, isPrivate = false, switchTo = true)
    }

    fun resolvePendingFilgerDownload(sendToServer: Boolean) {
        val pending = _pendingFilgerDownload.value ?: return
        _pendingFilgerDownload.value = null
        if (sendToServer) {
            val guessed = android.webkit.URLUtil.guessFileName(
                pending.request.url,
                pending.request.contentDisposition,
                pending.request.mimeType,
            )
            val headers = buildMap {
                val ref = FilgerUrlNormalizer.ensureRefererUrl(pending.pageUrl)
                if (ref.isNotBlank()) {
                    put("Referer", ref)
                    val origin = FilgerUrlNormalizer.originOf(ref)
                    if (origin.isNotBlank()) put("Origin", origin)
                }
                if (pending.request.userAgent.isNotBlank()) {
                    put("User-Agent", pending.request.userAgent)
                }
            }
            sendUrlToFilger(
                url = pending.request.url,
                engine = "auto",
                filename = guessed,
                headers = headers,
                cookieHeader = pending.cookieHeader,
            )
        } else {
            downloadManager.enqueueDownload(pending.request)
            showToast("Downloading to phone: ${android.webkit.URLUtil.guessFileName(pending.request.url, pending.request.contentDisposition, pending.request.mimeType)}")
        }
    }

    fun dismissPendingFilgerDownload() {
        _pendingFilgerDownload.value = null
    }

    override fun onCleared() {
        webViewPool.destroyAll()
        super.onCleared()
    }
}
