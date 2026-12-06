package com.example.browser.ui

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.adblock.AdBlockSettingsScreen
import com.example.browser.adblock.AdBlockStatsSnapshot
import com.example.browser.bookmarks.BookmarksScreen
import com.example.browser.bookmarks.HistoryScreen
import com.example.browser.downloads.DownloadsScreen
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.extensions.PluginsAndExtensionsScreen
import com.example.browser.filger.FilgerDownloadInterceptDialog
import com.example.browser.filger.FilgerFloatingGrabberPill
import com.example.browser.filger.FilgerGrabberSheet
import com.example.browser.filger.FilgerMediaCategory
import com.example.browser.filger.FilgerMediaSniffer
import com.example.browser.home.MonoHomeScreen
import com.example.browser.overlays.FloatingOverlayLayer
import com.example.browser.overlays.OverlayHubSheet
import com.example.browser.profiles.ProfilesScreen
import com.example.browser.reader.ReaderModeScreen
import com.example.browser.settings.SettingsScreen
import com.example.browser.storage.AddressBarPosition
import com.example.browser.storage.BookmarkEntity
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.BrowserProfileEntity
import com.example.browser.storage.HistoryEntity
import com.example.browser.storage.TabLayoutMode
import com.example.browser.storage.WebAppEntity
import com.example.browser.tabs.BrowserTab
import com.example.browser.tabs.TabOverviewScreen
import com.example.browser.theme.ThemeStudioScreen
import com.example.browser.translate.TranslateSheet
import com.example.browser.ui.components.MonoAddressBar
import com.example.browser.ui.components.MonoBottomToolbar
import com.example.browser.ui.components.MonoCompactTopTabBar
import com.example.browser.ui.components.MonoFindInPageBar
import com.example.browser.ui.components.MonoHiddenChromeRestorePill
import com.example.browser.ui.components.MonoVerticalTabRail
import com.example.browser.webapps.InstallWebAppDialog
import com.example.browser.webapps.WebAppsScreen
import com.example.ui.theme.MonoTheme
import kotlinx.coroutines.launch

@Composable
fun MonoBrowserRoot(
    viewModel: BrowserViewModel,
    onRequestPermissionAndResolve: (com.example.browser.engine.PendingSitePermission) -> Unit,
    onImportBookmarksHtml: () -> Unit,
    onExportBookmarksHtml: () -> Unit,
    onPickWallpaperImage: () -> Unit,
    onPickProfileAvatarImage: (profileId: String) -> Unit,
    onExportThemesJson: () -> Unit,
    onImportThemesJson: () -> Unit,
) {
    val palette = MonoTheme.palette
    val isInitialized by viewModel.isInitialized.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val webApps by viewModel.webApps.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val primaryTab by viewModel.primaryTab.collectAsStateWithLifecycle()
    val secondaryTab by viewModel.secondaryTab.collectAsStateWithLifecycle()
    val splitScreenEnabled by viewModel.splitScreenEnabled.collectAsStateWithLifecycle()
    val activePaneIndex by viewModel.activePaneIndex.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val closedTabs by viewModel.closedTabs.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
    val workspaceRules by viewModel.workspaceRules.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val sitePermissions by viewModel.sitePermissions.collectAsStateWithLifecycle()
    val filterSubscriptions by viewModel.filterSubscriptions.collectAsStateWithLifecycle()
    val customFilterRules by viewModel.customFilterRules.collectAsStateWithLifecycle()
    val adBlockStats by viewModel.adBlockStats.collectAsStateWithLifecycle()
    val findBarVisible by viewModel.findBarVisible.collectAsStateWithLifecycle()
    val siteShieldOpen by viewModel.siteShieldOpen.collectAsStateWithLifecycle()
    val menuSheetOpen by viewModel.menuSheetOpen.collectAsStateWithLifecycle()
    val translateSheetOpen by viewModel.translateSheetOpen.collectAsStateWithLifecycle()
    val installWebAppDialogOpen by viewModel.installWebAppDialogOpen.collectAsStateWithLifecycle()
    val standaloneWebApp by viewModel.standaloneWebApp.collectAsStateWithLifecycle()
    val readerArticle by viewModel.readerArticle.collectAsStateWithLifecycle()
    val readerLoading by viewModel.readerLoading.collectAsStateWithLifecycle()
    val tocHeadings by viewModel.tocHeadings.collectAsStateWithLifecycle()
    val pendingPermission by viewModel.pendingPermission.collectAsStateWithLifecycle()
    val pendingExternalRedirect by viewModel.pendingExternalRedirect.collectAsStateWithLifecycle()
    val qrCodeUrl by viewModel.qrCodeUrl.collectAsStateWithLifecycle()
    val omniboxSuggestions by viewModel.omniboxSuggestions.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isUpdatingFilters by viewModel.isUpdatingFilters.collectAsStateWithLifecycle()
    val tabEventsRevision by viewModel.adBlockEngine.tabEventsRevision.collectAsStateWithLifecycle()
    val overlayState by viewModel.overlayState.collectAsStateWithLifecycle()
    val chromeHidden by viewModel.chromeHidden.collectAsStateWithLifecycle()
    val addressBarExpanded by viewModel.addressBarExpanded.collectAsStateWithLifecycle()
    val overlayTocHeadings by viewModel.overlayTocHeadings.collectAsStateWithLifecycle()
    val overlayPageLinks by viewModel.overlayPageLinks.collectAsStateWithLifecycle()
    val filgerSettings by viewModel.filgerSettings.collectAsStateWithLifecycle()
    val filgerMediaByTab by viewModel.filgerMediaByTab.collectAsStateWithLifecycle()
    val filgerSheetOpen by viewModel.filgerSheetOpen.collectAsStateWithLifecycle()
    val filgerSheetInitialTab by viewModel.filgerSheetInitialTab.collectAsStateWithLifecycle()
    val filgerPrefillUrl by viewModel.filgerPrefillUrl.collectAsStateWithLifecycle()
    val filgerMounts by viewModel.filgerMounts.collectAsStateWithLifecycle()
    val filgerServerStatus by viewModel.filgerServerStatus.collectAsStateWithLifecycle()
    val filgerQueue by viewModel.filgerQueue.collectAsStateWithLifecycle()
    val filgerQueueLoading by viewModel.filgerQueueLoading.collectAsStateWithLifecycle()
    val filgerBusy by viewModel.filgerBusy.collectAsStateWithLifecycle()
    val filgerConnectionError by viewModel.filgerConnectionError.collectAsStateWithLifecycle()
    val pendingFilgerDownload by viewModel.pendingFilgerDownload.collectAsStateWithLifecycle()
    val filgerProbeState by viewModel.filgerProbeState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    if (!isInitialized) {
        Box(modifier = Modifier.fillMaxSize().background(palette.bgPrimary))
        return
    }

    if (!prefs.onboardingCompleted) {
        OnboardingScreen(
            onComplete = { engineId, includeShortcuts ->
                viewModel.completeOnboarding(engineId, includeShortcuts)
            }
        )
        return
    }

    val currentHost = BrowserUrlUtils.extractHost(activeTab?.url.orEmpty())
    val currentSitePerm = sitePermissions.firstOrNull { it.host == currentHost }
    val currentSiteAdBlockEnabled = currentSitePerm?.adBlockEnabled ?: true
    val currentSiteThirdPartyCookies = currentSitePerm?.thirdPartyCookiesAllowed ?: false
    val isBookmarked = activeTab?.let { t -> bookmarks.any { it.url == t.url && t.url.isNotBlank() } } ?: false
    val isShortcut = activeTab?.let { t -> shortcuts.any { it.url == t.url && t.url.isNotBlank() } } ?: false

    val focusedTabId = activeTab?.id
    val filgerTabItems = remember(focusedTabId, filgerMediaByTab) {
        focusedTabId?.let { filgerMediaByTab[it] }.orEmpty()
    }
    val filgerTabMediaCount = remember(filgerTabItems) {
        filgerTabItems.count { it.category != FilgerMediaCategory.SUBTITLE }
    }
    val filgerTabSubCount = remember(filgerTabItems) {
        filgerTabItems.count { it.category == FilgerMediaCategory.SUBTITLE }
    }
    val filgerTopQualityLabel = remember(filgerTabItems) {
        FilgerMediaSniffer.bestDetectedQualityBadge(filgerTabItems)
    }
    val filgerActiveQueueCount = remember(filgerQueue) {
        filgerQueue.count { it.isActive }
    }
    val filgerIsYtdlpPage = remember(activeTab?.url, filgerSettings.serverUrl) {
        val u = activeTab?.url.orEmpty()
        u.isNotBlank() &&
            !FilgerMediaSniffer.isFilgerOwnUrl(u, filgerSettings.serverUrl) &&
            FilgerMediaSniffer.isYtdlpFriendlyHost(u)
    }
    val blockedOnTabCount = remember(focusedTabId, tabEventsRevision) {
        focusedTabId?.let { viewModel.getTabBlockedCount(it) } ?: 0L
    }
    val blockedOnTabEvents = remember(focusedTabId, tabEventsRevision, siteShieldOpen) {
        focusedTabId?.let { viewModel.getTabBlockedEvents(it) }.orEmpty()
    }
    val showPerfHud = "plugin_perf_hud" in prefs.enabledPluginIds

    val workspaceTabs = remember(tabs, prefs.activeWorkspaceId) {
        tabs.filter { it.workspaceId == prefs.activeWorkspaceId }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.bgPrimary)) {
        when (destination) {
            BrowserDestination.Browser -> {
                val appModeTarget = standaloneWebApp
                if (appModeTarget != null && activeTab?.isHomepage == false) {
                    BackHandler {
                        val session = activeTab?.let { viewModel.webViewPool.getSession(it.id) }
                        if (session != null && session.webView.canGoBack()) {
                            session.goBack()
                        } else {
                            viewModel.exitStandaloneWebAppMode()
                        }
                    }
                    StandaloneWebAppShell(
                        webApp = appModeTarget,
                        tab = activeTab,
                        onReload = { viewModel.reloadOrStop() },
                        onTranslate = { viewModel.setTranslateSheetOpen(true) },
                        onExitAppMode = { viewModel.exitStandaloneWebAppMode() },
                        viewport = {
                            BrowserViewportPane(
                                tab = activeTab,
                                prefs = prefs,
                                activeProfile = activeProfile,
                                isFocused = true,
                                showFocusBorder = false,
                                onFocus = {},
                                viewModel = viewModel,
                                adBlockStats = adBlockStats,
                                shortcuts = shortcuts,
                                recentHistory = recentHistory,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        },
                    )
                } else {
                    val drawerState = rememberDrawerState(DrawerValue.Closed)
                    val coroutineScope = rememberCoroutineScope()
                    val effectiveChromeHidden = chromeHidden &&
                        prefs.autoHideToolbars &&
                        activeTab?.isHomepage == false &&
                        !addressBarExpanded &&
                        !findBarVisible &&
                        !splitScreenEnabled

                    BackHandler(enabled = activeTab?.isHomepage == false || findBarVisible || addressBarExpanded) {
                        when {
                            addressBarExpanded -> viewModel.setAddressBarExpanded(false)
                            findBarVisible -> viewModel.closeFindInPage()
                            else -> viewModel.goBack()
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWideScreen = maxWidth >= 700.dp
                        val useDrawer = prefs.tabLayoutMode == TabLayoutMode.VERTICAL_DRAWER && !isWideScreen
                        val showTopHorizontalTabs = !isWideScreen && prefs.tabLayoutMode == TabLayoutMode.HORIZONTAL_STRIP && !prefs.compactModeEnabled
                        val showTabControlsInBottom = !isWideScreen && !showTopHorizontalTabs
                        val showTopBarUnit = prefs.addressBarPosition == AddressBarPosition.TOP || showTopHorizontalTabs

                        val browserBody: @Composable () -> Unit = {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (isWideScreen) {
                                    MonoVerticalTabRail(
                                        workspaces = workspaces,
                                        activeWorkspaceId = prefs.activeWorkspaceId,
                                        tabs = tabs,
                                        activeTabId = activeTabId,
                                        onSelectWorkspace = { viewModel.switchWorkspace(it) },
                                        onSelectTab = { viewModel.switchToTab(it) },
                                        onCloseTab = { viewModel.closeTab(it) },
                                        onNewTab = { viewModel.createNewTab() },
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(palette.bgPrimary),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (effectiveChromeHidden) palette.bgPrimary else palette.bgSecondary)
                                            .windowInsetsPadding(WindowInsets.statusBars)
                                    )

                                    AnimatedVisibility(
                                        visible = !effectiveChromeHidden && showTopBarUnit,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut(),
                                    ) {
                                        Column {
                                            MonoCompactTopTabBar(
                                                tabs = workspaceTabs,
                                                activeTab = activeTab,
                                                activeTabId = activeTabId,
                                                showHorizontalTabs = showTopHorizontalTabs,
                                                addressBarExpanded = addressBarExpanded,
                                                showPerfHud = showPerfHud && !addressBarExpanded,
                                                blockedCountOnTab = blockedOnTabCount,
                                                onSelectTab = { viewModel.switchToTab(it) },
                                                onToggleAddressBar = { viewModel.setAddressBarExpanded(!addressBarExpanded) },
                                                onCloseTab = { viewModel.closeTab(it) },
                                                onNewTab = { viewModel.createNewTab() },
                                                onSwipeTab = { viewModel.switchAdjacentTab(it) },
                                                onOpenVerticalTabs = if (useDrawer) {
                                                    { coroutineScope.launch { drawerState.open() } }
                                                } else null,
                                            )

                                            if (prefs.addressBarPosition == AddressBarPosition.TOP) {
                                                AnimatedVisibility(visible = addressBarExpanded) {
                                                    MonoAddressBar(
                                                        activeTab = activeTab,
                                                        blockedCountOnTab = blockedOnTabCount,
                                                        adBlockActiveForSite = currentSiteAdBlockEnabled && prefs.adBlockMasterEnabled,
                                                        isBookmarked = isBookmarked,
                                                        compactMode = prefs.compactModeEnabled,
                                                        showPerfHud = showPerfHud,
                                                        suggestions = omniboxSuggestions,
                                                        onQueryChange = { viewModel.updateOmniboxQuery(it) },
                                                        onSubmitInput = { viewModel.navigateToInput(it) },
                                                        onReloadOrStop = { viewModel.reloadOrStop() },
                                                        onToggleBookmark = { viewModel.toggleBookmarkForActiveTab() },
                                                        onShieldClick = { viewModel.setSiteShieldOpen(true) },
                                                        onSwipeTab = { viewModel.switchAdjacentTab(it) },
                                                        onOpenReaderMode = { viewModel.openReaderMode() },
                                                        onOpenTranslate = { viewModel.setTranslateSheetOpen(true) },
                                                        onOpenVerticalTabs = null,
                                                        onCollapse = { viewModel.setAddressBarExpanded(false) },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (findBarVisible) {
                                        MonoFindInPageBar(
                                            activeMatch = activeTab?.findActiveMatchIndex ?: 0,
                                            totalMatches = activeTab?.findTotalMatches ?: 0,
                                            onQueryChange = { viewModel.updateFindQuery(it) },
                                            onFindPrev = { viewModel.findNext(false) },
                                            onFindNext = { viewModel.findNext(true) },
                                            onClose = { viewModel.closeFindInPage() },
                                        )
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        val secTab = secondaryTab
                                        if (splitScreenEnabled && secTab != null) {
                                            if (isWideScreen) {
                                                Row(modifier = Modifier.fillMaxSize()) {
                                                    BrowserViewportPane(
                                                        tab = primaryTab,
                                                        prefs = prefs,
                                                        activeProfile = activeProfile,
                                                        isFocused = activePaneIndex == 0,
                                                        showFocusBorder = true,
                                                        onFocus = { viewModel.focusPane(0) },
                                                        viewModel = viewModel,
                                                        adBlockStats = adBlockStats,
                                                        shortcuts = shortcuts,
                                                        recentHistory = recentHistory,
                                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                                    )
                                                    Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(palette.border))
                                                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                                        SplitPaneHeaderBar(
                                                            paneTab = secTab,
                                                            allTabs = workspaceTabs,
                                                            isFocused = activePaneIndex == 1,
                                                            onSelectTab = { viewModel.setSecondaryTab(it) },
                                                            onCloseSplit = { viewModel.toggleSplitScreen() },
                                                        )
                                                        BrowserViewportPane(
                                                            tab = secTab,
                                                            prefs = prefs,
                                                            activeProfile = activeProfile,
                                                            isFocused = activePaneIndex == 1,
                                                            showFocusBorder = true,
                                                            onFocus = { viewModel.focusPane(1) },
                                                            viewModel = viewModel,
                                                            adBlockStats = adBlockStats,
                                                            shortcuts = shortcuts,
                                                            recentHistory = recentHistory,
                                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                                        )
                                                    }
                                                }
                                            } else {
                                                Column(modifier = Modifier.fillMaxSize()) {
                                                    BrowserViewportPane(
                                                        tab = primaryTab,
                                                        prefs = prefs,
                                                        activeProfile = activeProfile,
                                                        isFocused = activePaneIndex == 0,
                                                        showFocusBorder = true,
                                                        onFocus = { viewModel.focusPane(0) },
                                                        viewModel = viewModel,
                                                        adBlockStats = adBlockStats,
                                                        shortcuts = shortcuts,
                                                        recentHistory = recentHistory,
                                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                                    )
                                                    SplitPaneHeaderBar(
                                                        paneTab = secTab,
                                                        allTabs = workspaceTabs,
                                                        isFocused = activePaneIndex == 1,
                                                        onSelectTab = { viewModel.setSecondaryTab(it) },
                                                        onCloseSplit = { viewModel.toggleSplitScreen() },
                                                    )
                                                    BrowserViewportPane(
                                                        tab = secTab,
                                                        prefs = prefs,
                                                        activeProfile = activeProfile,
                                                        isFocused = activePaneIndex == 1,
                                                        showFocusBorder = true,
                                                        onFocus = { viewModel.focusPane(1) },
                                                        viewModel = viewModel,
                                                        adBlockStats = adBlockStats,
                                                        shortcuts = shortcuts,
                                                        recentHistory = recentHistory,
                                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                                    )
                                                }
                                            }
                                        } else {
                                            BrowserViewportPane(
                                                tab = activeTab,
                                                prefs = prefs,
                                                activeProfile = activeProfile,
                                                isFocused = true,
                                                showFocusBorder = false,
                                                onFocus = { viewModel.focusPane(0) },
                                                viewModel = viewModel,
                                                adBlockStats = adBlockStats,
                                                shortcuts = shortcuts,
                                                recentHistory = recentHistory,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }

                                        FloatingOverlayLayer(
                                            state = overlayState,
                                            activeTab = activeTab,
                                            allTabs = tabs,
                                            workspaceTabs = workspaceTabs,
                                            isBookmarked = isBookmarked,
                                            isShortcut = isShortcut,
                                            tocHeadings = overlayTocHeadings,
                                            pageLinks = overlayPageLinks,
                                            store = viewModel.overlayStore,
                                            callbacks = viewModel.overlayCallbacks,
                                            modifier = Modifier.fillMaxSize(),
                                        )

                                        if (filgerSettings.showFloatingPill &&
                                            activeTab?.isHomepage == false &&
                                            (filgerTabMediaCount > 0 || filgerIsYtdlpPage || filgerActiveQueueCount > 0)
                                        ) {
                                            FilgerFloatingGrabberPill(
                                                mediaCount = filgerTabMediaCount,
                                                subtitleCount = filgerTabSubCount,
                                                activeQueueCount = filgerActiveQueueCount,
                                                topQualityLabel = filgerTopQualityLabel,
                                                isYtdlpFriendly = filgerIsYtdlpPage,
                                                isConnected = filgerSettings.isConfigured,
                                                onClick = { viewModel.openFilgerSheet(initialTab = 0) },
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(start = 12.dp, bottom = 12.dp),
                                            )
                                        }

                                        if (effectiveChromeHidden) {
                                            MonoHiddenChromeRestorePill(
                                                overlayActive = overlayState.activeTool != null,
                                                onShowBars = { viewModel.setChromeHidden(false) },
                                                onOpenOverlays = { viewModel.overlayStore.openHub() },
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                                    .padding(end = 12.dp, bottom = 12.dp),
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = !effectiveChromeHidden,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut(),
                                    ) {
                                        Column {
                                            if (prefs.addressBarPosition == AddressBarPosition.BOTTOM) {
                                                if (!showTopHorizontalTabs && !addressBarExpanded) {
                                                    MonoCompactTopTabBar(
                                                        tabs = workspaceTabs,
                                                        activeTab = activeTab,
                                                        activeTabId = activeTabId,
                                                        showHorizontalTabs = false,
                                                        addressBarExpanded = false,
                                                        showPerfHud = showPerfHud,
                                                        blockedCountOnTab = blockedOnTabCount,
                                                        onSelectTab = { viewModel.switchToTab(it) },
                                                        onToggleAddressBar = { viewModel.setAddressBarExpanded(true) },
                                                        onCloseTab = { viewModel.closeTab(it) },
                                                        onNewTab = { viewModel.createNewTab() },
                                                        onSwipeTab = { viewModel.switchAdjacentTab(it) },
                                                        onOpenVerticalTabs = if (useDrawer) {
                                                            { coroutineScope.launch { drawerState.open() } }
                                                        } else null,
                                                    )
                                                }
                                                AnimatedVisibility(visible = addressBarExpanded) {
                                                    MonoAddressBar(
                                                        activeTab = activeTab,
                                                        blockedCountOnTab = blockedOnTabCount,
                                                        adBlockActiveForSite = currentSiteAdBlockEnabled && prefs.adBlockMasterEnabled,
                                                        isBookmarked = isBookmarked,
                                                        compactMode = prefs.compactModeEnabled,
                                                        showPerfHud = showPerfHud,
                                                        suggestions = omniboxSuggestions,
                                                        onQueryChange = { viewModel.updateOmniboxQuery(it) },
                                                        onSubmitInput = { viewModel.navigateToInput(it) },
                                                        onReloadOrStop = { viewModel.reloadOrStop() },
                                                        onToggleBookmark = { viewModel.toggleBookmarkForActiveTab() },
                                                        onShieldClick = { viewModel.setSiteShieldOpen(true) },
                                                        onSwipeTab = { viewModel.switchAdjacentTab(it) },
                                                        onOpenReaderMode = { viewModel.openReaderMode() },
                                                        onOpenTranslate = { viewModel.setTranslateSheetOpen(true) },
                                                        onOpenVerticalTabs = null,
                                                        onCollapse = { viewModel.setAddressBarExpanded(false) },
                                                    )
                                                }
                                            }

                                            MonoBottomToolbar(
                                                toolbarOrder = prefs.toolbarOrder,
                                                canGoBack = activeTab?.canGoBack == true || activeTab?.isHomepage == false,
                                                canGoForward = activeTab?.canGoForward == true,
                                                tabCount = workspaceTabs.size,
                                                compactMode = prefs.compactModeEnabled,
                                                showTabControls = showTabControlsInBottom,
                                                overlayActive = overlayState.activeTool != null,
                                                onHome = { viewModel.goHome() },
                                                onBack = { viewModel.goBack() },
                                                onForward = { viewModel.goForward() },
                                                onNewTab = { viewModel.createNewTab() },
                                                onOpenTabs = { viewModel.navigateTo(BrowserDestination.TabOverview) },
                                                onOpenOverlays = { viewModel.overlayStore.openHub() },
                                                onOpenMenu = { viewModel.setMenuSheetOpen(true) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (useDrawer) {
                            ModalNavigationDrawer(
                                drawerState = drawerState,
                                gesturesEnabled = drawerState.isOpen,
                                drawerContent = {
                                    ModalDrawerSheet(drawerContainerColor = palette.bgSecondary) {
                                        MonoVerticalTabRail(
                                            workspaces = workspaces,
                                            activeWorkspaceId = prefs.activeWorkspaceId,
                                            tabs = tabs,
                                            activeTabId = activeTabId,
                                            onSelectWorkspace = { viewModel.switchWorkspace(it) },
                                            onSelectTab = {
                                                viewModel.switchToTab(it)
                                                coroutineScope.launch { drawerState.close() }
                                            },
                                            onCloseTab = { viewModel.closeTab(it) },
                                            onNewTab = {
                                                viewModel.createNewTab()
                                                coroutineScope.launch { drawerState.close() }
                                            },
                                        )
                                    }
                                },
                                content = browserBody,
                            )
                        } else {
                            browserBody()
                        }
                    }
                }
            }

            BrowserDestination.Profiles -> ProfilesScreen(
                profiles = profiles,
                activeProfileId = prefs.activeProfileId,
                activeSearchEngineName = prefs.activeSearchEngine.displayName,
                activeThemeName = prefs.activeThemeDefinition.name,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onSwitchProfile = { viewModel.switchProfile(it) },
                onCreateProfile = { name, sym, engineId -> viewModel.createProfile(name, sym, engineId) },
                onUpdateProfile = { id, name, sym, clearImg -> viewModel.updateProfile(id, name, sym, clearImg) },
                onDeleteProfile = { viewModel.deleteProfile(it) },
                onPickAvatarImage = onPickProfileAvatarImage,
            )

            BrowserDestination.WebApps -> WebAppsScreen(
                webApps = webApps,
                currentTabTitle = activeTab?.takeIf { !it.isHomepage }?.title,
                currentTabUrl = activeTab?.takeIf { !it.isHomepage }?.url,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onLaunchWebApp = { viewModel.launchWebApp(it) },
                onRepinToHomeScreen = { viewModel.repinWebApp(it) },
                onRenameWebApp = { app, newTitle -> viewModel.renameWebApp(app, newTitle) },
                onRemoveWebApp = { viewModel.removeWebApp(it) },
                onInstallWebApp = { title, url -> viewModel.installWebApp(title, url) },
            )

            BrowserDestination.ThemeStudio -> ThemeStudioScreen(
                prefs = prefs,
                activeProfileName = activeProfile?.name ?: "Default Profile",
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onSelectTheme = { viewModel.selectThemeDefinition(it) },
                onSaveCustomTheme = { viewModel.saveCustomTheme(it) },
                onDeleteCustomTheme = { viewModel.deleteCustomTheme(it) },
                onDuplicateTheme = { viewModel.duplicateTheme(it) },
                onExportThemesJson = onExportThemesJson,
                onImportThemesJson = onImportThemesJson,
                onSetHomepageBgStyle = { viewModel.setHomepageBgStyle(it) },
                onPickBgImage = onPickWallpaperImage,
                onRemoveBgImage = { viewModel.removeWallpaper() },
                onSetBgScaleMode = { viewModel.setBgScaleMode(it) },
                onSetBgOffsets = { x, y -> viewModel.setBgOffsets(x, y) },
                onSetBgBlurDp = { viewModel.setBgBlurDp(it) },
                onSetBgDimAlpha = { viewModel.setBgDimAlpha(it) },
                onSetBgOpacity = { viewModel.setBgOpacity(it) },
                onSetBgGradientColors = { c1, c2, c3 -> viewModel.setBgGradientColors(c1, c2, c3) },
                onSetToolbarAppearance = { viewModel.setToolbarAppearance(it) },
                onSetIconStyle = { viewModel.setIconStyle(it) },
                onSetUiFontScale = { viewModel.setUiFontScale(it) },
                onSetButtonShape = { viewModel.setButtonShape(it) },
                onSetUiSpacing = { viewModel.setUiSpacing(it) },
                onSetTransparentPanels = { viewModel.setTransparentPanels(it) },
                onResetAppearanceToDefault = { viewModel.resetAppearanceToDefault() },
            )

            BrowserDestination.TabOverview -> TabOverviewScreen(
                workspaces = workspaces,
                activeWorkspaceId = prefs.activeWorkspaceId,
                tabs = tabs,
                activeTabId = activeTabId,
                closedTabs = closedTabs,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onSelectWorkspace = { viewModel.switchWorkspace(it) },
                onCreateWorkspace = { viewModel.createWorkspace(it) },
                onSelectTab = { viewModel.switchToTab(it) },
                onCloseTab = { viewModel.closeTab(it) },
                onCloseAllTabs = { wsId, priv -> viewModel.closeAllTabsInWorkspace(wsId, priv) },
                onRestoreClosedTab = { viewModel.restoreRecentlyClosedTab() },
                onTogglePinTab = { viewModel.togglePinTab(it) },
                onAssignGroup = { id, grp -> viewModel.assignTabToGroup(id, grp) },
                onNewTab = { priv -> viewModel.createNewTab(isPrivate = priv) },
            )

            BrowserDestination.Bookmarks -> BookmarksScreen(
                bookmarks = bookmarks,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onOpenUrl = { viewModel.navigateToInput(it) },
                onToggleShortcut = { viewModel.toggleShortcut(it) },
                onDeleteBookmark = { viewModel.deleteBookmark(it) },
                onImportHtml = onImportBookmarksHtml,
                onExportHtml = onExportBookmarksHtml,
            )

            BrowserDestination.History -> HistoryScreen(
                history = history,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onOpenUrl = { viewModel.navigateToInput(it) },
                onDeleteItem = { viewModel.deleteHistoryItem(it) },
                onClearAll = { viewModel.clearBrowsingData(clearHistory = true, clearCookiesAndSiteData = false, clearCache = false, clearPermissions = false) },
            )

            BrowserDestination.Downloads -> DownloadsScreen(
                downloads = downloads,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onPause = { viewModel.downloadManager.pauseDownload(it) },
                onResume = { viewModel.downloadManager.resumeDownload(it) },
                onCancel = { viewModel.downloadManager.cancelDownload(it) },
                onDelete = { viewModel.downloadManager.deleteDownload(it) },
                onOpen = { entity ->
                    viewModel.downloadManager.openDownloadedFile(entity)
                        .onFailure { viewModel.showToast(it.message ?: "No app can open this file") }
                },
                onShare = { entity ->
                    viewModel.downloadManager.shareDownloadedFile(entity)
                        .onFailure { viewModel.showToast("Unable to share file") }
                },
                onExportToDevice = { entity ->
                    kotlinx.coroutines.MainScope().launch {
                        viewModel.downloadManager.exportToPublicDownloads(entity)
                            .onSuccess { viewModel.showToast("Saved to Downloads/MonoBrowser") }
                            .onFailure { viewModel.showToast("Export failed: ${it.message}") }
                    }
                },
                onClearFinished = { viewModel.downloadManager.clearFinished() },
            )

            BrowserDestination.ReaderMode -> ReaderModeScreen(
                article = readerArticle,
                isLoading = readerLoading,
                fontSizeSp = prefs.readerFontSizeSp,
                readerTheme = prefs.readerTheme,
                onChangeFontSize = { viewModel.setReaderFontSize(it) },
                onChangeTheme = { viewModel.setReaderTheme(it) },
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
            )

            BrowserDestination.AdBlockSettings -> AdBlockSettingsScreen(
                prefs = prefs,
                stats = adBlockStats,
                currentSiteHost = currentHost,
                currentSiteAdBlockEnabled = currentSiteAdBlockEnabled,
                subscriptions = filterSubscriptions,
                customRules = customFilterRules,
                allowlistedSites = sitePermissions.filter { !it.adBlockEnabled },
                isUpdatingFilters = isUpdatingFilters,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onToggleMaster = { viewModel.setAdBlockMaster(it) },
                onToggleTrackers = { viewModel.setTrackerProtection(it) },
                onToggleCosmetic = { viewModel.setCosmeticFiltering(it) },
                onToggleCurrentSite = { viewModel.toggleSiteAdBlock(it) },
                onRemoveAllowlistSite = { viewModel.toggleSiteAdBlock(it) },
                onToggleSubscription = { sub, en ->
                    kotlinx.coroutines.MainScope().launch { viewModel.adBlockEngine.toggleSubscription(sub, en) }
                },
                onUpdateFiltersNow = { viewModel.updateFilterSubscriptionsNow() },
                onAddSubscription = { name, url -> viewModel.addCustomSubscription(name, url) },
                onDeleteCustomSubscription = { id ->
                    kotlinx.coroutines.MainScope().launch { viewModel.adBlockEngine.removeCustomSubscription(id) }
                },
                onAddCustomRule = { rule ->
                    kotlinx.coroutines.MainScope().launch { viewModel.adBlockEngine.addCustomRule(rule) }
                },
                onToggleCustomRule = { rule, en ->
                    kotlinx.coroutines.MainScope().launch { viewModel.adBlockEngine.toggleCustomRule(rule, en) }
                },
                onDeleteCustomRule = { id ->
                    kotlinx.coroutines.MainScope().launch { viewModel.adBlockEngine.deleteCustomRule(id) }
                },
                onRestoreDefaults = { viewModel.restoreDefaultFilters() },
            )

            BrowserDestination.Settings -> SettingsScreen(
                prefs = prefs,
                activeProfileName = activeProfile?.name ?: "Default Profile",
                profilesCount = profiles.size,
                webAppsCount = webApps.size,
                adBlockStats = adBlockStats,
                workspaces = workspaces,
                workspaceRules = workspaceRules,
                sitePermissions = sitePermissions,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onOpenProfiles = { viewModel.navigateTo(BrowserDestination.Profiles) },
                onOpenThemeStudio = { viewModel.navigateTo(BrowserDestination.ThemeStudio) },
                onOpenWebApps = { viewModel.navigateTo(BrowserDestination.WebApps) },
                onOpenAdBlockDashboard = { viewModel.navigateTo(BrowserDestination.AdBlockSettings) },
                onOpenDownloads = { viewModel.navigateTo(BrowserDestination.Downloads) },
                onOpenPluginsExtensions = { viewModel.navigateTo(BrowserDestination.PluginsAndExtensions) },
                onSetThemeMode = { viewModel.setThemeMode(it) },
                onSetAddressBarPos = { viewModel.setAddressBarPosition(it) },
                onSetTabLayoutMode = { viewModel.setTabLayoutMode(it) },
                onSetCompactMode = { viewModel.setCompactMode(it) },
                onSetAutoHideToolbars = { viewModel.setAutoHideToolbars(it) },
                onSetShowRecentlyVisited = { viewModel.setShowRecentlyVisited(it) },
                onSetHomepageBgStyle = { viewModel.setHomepageBgStyle(it) },
                onSetToolbarOrder = { viewModel.setToolbarOrder(it) },
                onSetSearchEngine = { viewModel.setSearchEngine(it) },
                onSetCustomSearchTemplate = { viewModel.setCustomSearchTemplate(it) },
                onSetTranslateTargetLang = { viewModel.setTranslateTargetLang(it) },
                onSetAutoTranslate = { viewModel.setAutoTranslateEnabled(it) },
                onSetHttpsFirst = { viewModel.setHttpsFirst(it) },
                onSetBlockThirdPartyCookies = { viewModel.setBlockThirdPartyCookies(it) },
                onSetAntiFingerprinting = { viewModel.setAntiFingerprinting(it) },
                onSetSendDoNotTrack = { viewModel.setSendDoNotTrack(it) },
                onSetStripTrackingParams = { viewModel.setStripTrackingParams(it) },
                onSetPopupGuard = { viewModel.setPopupGuard(it) },
                onSetRedirectGuard = { viewModel.setRedirectGuard(it) },
                onSetAutoWipeOnExit = { viewModel.setAutoWipeOnExit(it) },
                onSetJavaScript = { viewModel.setJavaScriptEnabled(it) },
                onSetDesktopModeDefault = { viewModel.setDesktopModeDefault(it) },
                onSetOpenExternalLinks = { viewModel.setOpenExternalLinks(it) },
                onClearBrowsingData = { h, c, ca, p -> viewModel.clearBrowsingData(h, c, ca, p) },
                onCreateWorkspace = { viewModel.createWorkspace(it) },
                onDeleteWorkspace = { viewModel.deleteWorkspace(it) },
                onAddWorkspaceRule = { domain, wsId -> viewModel.addWorkspaceRule(domain, wsId) },
                onDeleteWorkspaceRule = { viewModel.deleteWorkspaceRule(it) },
                onUpdateSitePermission = { host, cam, mic, loc ->
                    viewModel.updateSitePermission(host, camera = cam, microphone = mic, location = loc)
                },
                onDeleteSitePermission = { viewModel.deleteSitePermission(it) },
            )

            BrowserDestination.PluginsAndExtensions -> PluginsAndExtensionsScreen(
                prefs = prefs,
                onBack = { viewModel.navigateTo(BrowserDestination.Browser) },
                onTogglePlugin = { id, en -> viewModel.togglePlugin(id, en) },
                onToggleExtension = { id, en -> viewModel.toggleExtension(id, en) },
                onUpdateCustomCss = { viewModel.setCustomCssSnippet(it) },
            )
        }

        if (siteShieldOpen) {
            SiteShieldSheet(
                activeTab = activeTab,
                prefs = prefs,
                siteAdBlockEnabled = currentSiteAdBlockEnabled,
                siteThirdPartyCookiesAllowed = currentSiteThirdPartyCookies,
                siteJavaScriptAllowed = currentSitePerm?.allowJavaScript ?: true,
                blockedEvents = blockedOnTabEvents,
                onDismiss = { viewModel.setSiteShieldOpen(false) },
                onToggleSiteAdBlock = { viewModel.toggleSiteAdBlock(it) },
                onToggleSiteThirdPartyCookies = { viewModel.toggleSiteThirdPartyCookies(it) },
                onToggleSiteJavaScript = { viewModel.toggleSiteJavaScript(it) },
                onOpenAdBlockSettings = { viewModel.navigateTo(BrowserDestination.AdBlockSettings) },
            )
        }

        if (menuSheetOpen) {
            BrowserMenuSheet(
                activeTab = activeTab,
                activeProfile = activeProfile,
                activeSearchEngine = prefs.activeSearchEngine,
                compactMode = prefs.compactModeEnabled,
                splitScreenEnabled = splitScreenEnabled,
                activeAddonsCount = prefs.enabledPluginIds.size + prefs.enabledExtensionIds.size,
                filgerConnected = filgerSettings.isConfigured,
                filgerMediaCount = filgerTabMediaCount,
                onDismiss = { viewModel.setMenuSheetOpen(false) },
                onOpenFilger = { viewModel.openFilgerSheet(initialTab = 0) },
                onSendPageToFilger = {
                    val u = activeTab?.url.orEmpty()
                    viewModel.setMenuSheetOpen(false)
                    if (u.isNotBlank()) {
                        viewModel.sendUrlToFilger(
                            url = u,
                            engine = if (filgerIsYtdlpPage) "ytdlp" else "auto",
                        )
                    }
                },
                onNewTab = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.createNewTab()
                },
                onNewPrivateTab = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.createNewTab(isPrivate = true)
                },
                onOpenProfiles = { viewModel.navigateTo(BrowserDestination.Profiles) },
                onSelectSearchEngine = { viewModel.setSearchEngine(it) },
                onOpenThemeStudio = { viewModel.navigateTo(BrowserDestination.ThemeStudio) },
                onOpenWebApps = { viewModel.navigateTo(BrowserDestination.WebApps) },
                onInstallWebApp = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.setInstallWebAppDialogOpen(true)
                },
                onOpenTranslate = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.setTranslateSheetOpen(true)
                },
                onOpenVerticalTabs = { viewModel.navigateTo(BrowserDestination.TabOverview) },
                onOpenBookmarks = { viewModel.navigateTo(BrowserDestination.Bookmarks) },
                onOpenHistory = { viewModel.navigateTo(BrowserDestination.History) },
                onOpenDownloads = { viewModel.navigateTo(BrowserDestination.Downloads) },
                onOpenPluginsExtensions = { viewModel.navigateTo(BrowserDestination.PluginsAndExtensions) },
                onOpenOverlays = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.overlayStore.openHub()
                },
                onOpenReaderMode = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.openReaderMode()
                },
                onOpenToc = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.openTableOfContents()
                },
                onOpenFindInPage = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.openFindInPage()
                },
                onToggleDesktopMode = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.toggleDesktopMode()
                },
                onToggleSplitScreen = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.toggleSplitScreen()
                },
                onToggleCompactMode = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.setCompactMode(!prefs.compactModeEnabled)
                },
                onSaveOffline = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.saveActivePageOffline()
                },
                onShowQrCode = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.openQrCodeForActiveTab()
                },
                onShareUrl = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.shareActiveUrl()
                },
                onCopyUrl = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.copyActiveUrl()
                },
                onOpenExternal = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.openActiveUrlExternally()
                },
                onBurnSession = {
                    viewModel.setMenuSheetOpen(false)
                    viewModel.burnSession()
                },
                onOpenAdBlock = { viewModel.navigateTo(BrowserDestination.AdBlockSettings) },
                onOpenSettings = { viewModel.navigateTo(BrowserDestination.Settings) },
            )
        }

        if (translateSheetOpen) {
            TranslateSheet(
                activeTab = activeTab,
                targetLangCode = prefs.translateTargetLang,
                autoTranslateEnabled = prefs.autoTranslateEnabled,
                onSelectTargetLang = { viewModel.setTranslateTargetLang(it) },
                onToggleAutoTranslate = { viewModel.setAutoTranslateEnabled(it) },
                onTranslateNow = { code -> viewModel.translateActiveTab(code) },
                onRestoreOriginal = { viewModel.restoreOriginalPage() },
                onDismiss = { viewModel.setTranslateSheetOpen(false) },
            )
        }

        if (installWebAppDialogOpen && activeTab != null && !activeTab!!.isHomepage) {
            InstallWebAppDialog(
                initialTitle = activeTab!!.title.ifBlank { BrowserUrlUtils.formatDisplayUrl(activeTab!!.url) },
                initialUrl = activeTab!!.url,
                onDismiss = { viewModel.setInstallWebAppDialogOpen(false) },
                onConfirm = { title, url ->
                    viewModel.installWebApp(title, url)
                    viewModel.setInstallWebAppDialogOpen(false)
                },
            )
        }

        pendingPermission?.let { req ->
            SitePermissionDialog(
                pending = req,
                onDecision = { allow, rememberChoice ->
                    if (allow) {
                        onRequestPermissionAndResolve(req)
                    } else {
                        viewModel.resolvePendingSitePermission(allow = false, rememberChoice = rememberChoice)
                    }
                },
            )
        }

        pendingExternalRedirect?.let { redirect ->
            ExternalRedirectDialog(
                redirect = redirect,
                onDecision = { allow -> viewModel.resolveExternalRedirect(allow) },
            )
        }

        qrCodeUrl?.let { url ->
            QrCodeDialog(
                url = url,
                onDismiss = { viewModel.dismissQrCode() },
            )
        }

        tocHeadings?.let { headings ->
            TableOfContentsSheet(
                headings = headings,
                onSelectHeading = { viewModel.jumpToTocHeading(it) },
                onDismiss = { viewModel.dismissToc() },
            )
        }

        if (overlayState.hubOpen) {
            OverlayHubSheet(
                state = overlayState,
                onSelectTool = { tool -> viewModel.summonOverlay(tool) },
                onDismiss = { viewModel.overlayStore.closeHub() },
            )
        }

        if (filgerSheetOpen) {
            FilgerGrabberSheet(
                initialTab = filgerSheetInitialTab,
                prefillUrl = filgerPrefillUrl,
                pageUrl = activeTab?.url.orEmpty(),
                pageTitle = activeTab?.title.orEmpty(),
                settings = filgerSettings,
                mounts = filgerMounts,
                serverStatus = filgerServerStatus,
                capturedItems = filgerTabItems,
                serverQueue = filgerQueue,
                probeState = filgerProbeState,
                queueLoading = filgerQueueLoading,
                busy = filgerBusy,
                connectionError = filgerConnectionError,
                onDismiss = { viewModel.closeFilgerSheet() },
                onConnectQuickCode = { viewModel.connectFilgerWithQuickCode(it) },
                onConnectManual = { url, token -> viewModel.connectFilgerManual(url, token) },
                onDisconnect = { viewModel.disconnectFilger() },
                onSelectDestination = { mountId, dir -> viewModel.setFilgerDestination(mountId, dir) },
                onListDirs = { mountId, dir -> viewModel.listFilgerDirs(mountId, dir) },
                onSendMediaItem = { item, engine, fn, chosenVar ->
                    viewModel.sendMediaItemToFilger(item, engine, fn, chosenVar)
                },
                onSendUrl = { url, engine, fn, quality, audioOnly ->
                    viewModel.sendUrlToFilger(url, engine, fn, quality = quality, audioOnly = audioOnly)
                },
                onProbeUrl = { url, hdrs, ck -> viewModel.probeUrlWithFilgerServer(url, hdrs, ck) },
                onSelectProbeQuality = { viewModel.selectFilgerProbeQuality(it) },
                onToggleProbeSubtitles = { viewModel.toggleFilgerProbeSubtitles(it) },
                onDismissProbe = { viewModel.dismissFilgerProbe() },
                onSendProbe = { viewModel.sendFilgerProbeToServer() },
                onScanDom = { viewModel.scanActiveTabDomMedia() },
                onClearCaptured = { viewModel.clearActiveTabFilgerMedia() },
                onRefreshQueue = { viewModel.refreshFilgerQueue() },
                onControlTask = { id, action -> viewModel.controlFilgerTask(id, action) },
                onOpenFilgerWeb = { viewModel.openFilgerServerInTab() },
                onToggleAutoPairSubs = { viewModel.setFilgerAutoPairSubtitles(it) },
                onToggleIncludeCookies = { viewModel.setFilgerIncludeCookies(it) },
                onToggleFilterSegments = { viewModel.setFilgerFilterSegments(it) },
                onToggleFloatingPill = { viewModel.setFilgerShowFloatingPill(it) },
                onToggleInterceptDownloads = { viewModel.setFilgerInterceptDownloads(it) },
            )
        }

        pendingFilgerDownload?.let { pending ->
            val mountLabel = filgerMounts.firstOrNull { it.id == filgerSettings.defaultMountId }?.name
                ?: filgerMounts.firstOrNull { it.isWritable }?.name
                ?: "Default Mount"
            FilgerDownloadInterceptDialog(
                pending = pending,
                destinationLabel = "$mountLabel:${filgerSettings.defaultTargetDir.ifBlank { "/" }}",
                onSendToServer = { viewModel.resolvePendingFilgerDownload(sendToServer = true) },
                onDownloadToPhone = { viewModel.resolvePendingFilgerDownload(sendToServer = false) },
                onDismiss = { viewModel.dismissPendingFilgerDownload() },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp),
        )
    }
}

@Composable
private fun StandaloneWebAppShell(
    webApp: WebAppEntity,
    tab: BrowserTab?,
    onReload: () -> Unit,
    onTranslate: () -> Unit,
    onExitAppMode: () -> Unit,
    viewport: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val palette = MonoTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgSecondary)
                .windowInsetsPadding(WindowInsets.statusBars)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(palette.bgSecondary)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tab?.title?.takeIf { it.isNotBlank() } ?: webApp.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = BrowserUrlUtils.formatDisplayUrl(tab?.url?.ifBlank { webApp.url } ?: webApp.url),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row {
                IconButton(onClick = onTranslate, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = "Translate page",
                        tint = if (tab?.isTranslated == true) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onReload, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (tab?.isLoading == true) Icons.Default.Close else Icons.Default.Refresh,
                        contentDescription = "Reload",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onExitAppMode,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("exit_webapp_mode_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = "Open full Mono Browser controls",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (tab?.isLoading == true) {
            LinearProgressIndicator(
                progress = { (tab.progress.coerceIn(5, 100)) / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = palette.accent,
                trackColor = palette.border,
            )
        } else {
            HorizontalDivider(thickness = 0.5.dp, color = palette.border)
        }
        viewport()
    }
}

@Composable
private fun BrowserViewportPane(
    tab: BrowserTab?,
    prefs: BrowserPreferencesState,
    activeProfile: BrowserProfileEntity?,
    isFocused: Boolean,
    showFocusBorder: Boolean,
    onFocus: () -> Unit,
    viewModel: BrowserViewModel,
    adBlockStats: AdBlockStatsSnapshot,
    shortcuts: List<BookmarkEntity>,
    recentHistory: List<HistoryEntity>,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    Box(
        modifier = modifier
            .then(
                if (showFocusBorder) {
                    Modifier.border(
                        width = if (isFocused) 1.5.dp else 0.5.dp,
                        color = if (isFocused) palette.accent else palette.border,
                    )
                } else Modifier
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            onFocus()
                        }
                    }
                }
            },
    ) {
        if (tab == null || tab.isHomepage) {
            MonoHomeScreen(
                prefs = prefs,
                activeProfile = activeProfile,
                isPrivateTab = tab?.isPrivate == true,
                adBlockStats = adBlockStats,
                shortcuts = shortcuts,
                recentHistory = recentHistory,
                onNavigateUrl = {
                    onFocus()
                    viewModel.navigateToInput(it)
                },
                onSelectSearchEngine = { viewModel.setSearchEngine(it) },
                onAddShortcut = { title, url -> viewModel.addShortcut(title, url) },
                onRemoveShortcut = { viewModel.toggleShortcut(it) },
                onOpenBookmarks = { viewModel.navigateTo(BrowserDestination.Bookmarks) },
                onOpenHistory = { viewModel.navigateTo(BrowserDestination.History) },
                onOpenDownloads = { viewModel.navigateTo(BrowserDestination.Downloads) },
                onOpenPrivateTab = { viewModel.createNewTab(isPrivate = true) },
                onOpenAdBlockDashboard = { viewModel.navigateTo(BrowserDestination.AdBlockSettings) },
                onOpenProfiles = { viewModel.navigateTo(BrowserDestination.Profiles) },
                onOpenThemeStudio = { viewModel.navigateTo(BrowserDestination.ThemeStudio) },
            )
        } else {
            key(tab.id) {
                val session = remember(tab.id) {
                    viewModel.getOrCreateSessionForTab(tab)
                }
                AndroidView(
                    factory = {
                        val wv = session.webView
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        wv.apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun SplitPaneHeaderBar(
    paneTab: BrowserTab,
    allTabs: List<BrowserTab>,
    isFocused: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseSplit: () -> Unit,
) {
    val palette = MonoTheme.palette
    var dropdownExpanded by remember { mutableStateOf(false) }

    Column {
        HorizontalDivider(thickness = 0.5.dp, color = palette.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(if (isFocused) palette.bgElevated else palette.bgSecondary)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box {
                Row(
                    modifier = Modifier.clickable { dropdownExpanded = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Pane 2 · ${paneTab.title.ifBlank { "Mono Home" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFocused) palette.textPrimary else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select tab for second pane",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                ) {
                    allTabs.forEach { t ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = t.title.ifBlank { "Mono Home" },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = {
                                dropdownExpanded = false
                                onSelectTab(t.id)
                            },
                        )
                    }
                }
            }
            IconButton(
                onClick = onCloseSplit,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close split view",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
