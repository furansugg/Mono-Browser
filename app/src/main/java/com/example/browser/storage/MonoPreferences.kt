package com.example.browser.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monoDataStore: DataStore<Preferences> by preferencesDataStore(name = "mono_prefs")

enum class AddressBarPosition { TOP, BOTTOM }
enum class TabLayoutMode { HORIZONTAL_STRIP, VERTICAL_DRAWER, COMPACT_OVERVIEW }
enum class HomepageBgStyle { PURE_BLACK, MATTE_GRID, SUBTLE_HORIZON }
enum class ReaderThemeMode { OBSIDIAN, DARK, LIGHT, SEPIA }

enum class SearchEnginePreset(
    val id: String,
    val displayName: String,
    val searchUrlTemplate: String,
    val homeUrl: String,
    val description: String,
) {
    DUCKDUCKGO(
        id = "duckduckgo",
        displayName = "DuckDuckGo",
        searchUrlTemplate = "https://duckduckgo.com/?q=%s",
        homeUrl = "https://duckduckgo.com",
        description = "Private search with no user profiling",
    ),
    BRAVE(
        id = "brave",
        displayName = "Brave Search",
        searchUrlTemplate = "https://search.brave.com/search?q=%s",
        homeUrl = "https://search.brave.com",
        description = "Independent index, privacy-first",
    ),
    GOOGLE(
        id = "google",
        displayName = "Google",
        searchUrlTemplate = "https://www.google.com/search?q=%s",
        homeUrl = "https://www.google.com",
        description = "Broad web coverage",
    ),
    BING(
        id = "bing",
        displayName = "Bing",
        searchUrlTemplate = "https://www.bing.com/search?q=%s",
        homeUrl = "https://www.bing.com",
        description = "Microsoft web search",
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom Engine",
        searchUrlTemplate = "https://duckduckgo.com/?q=%s",
        homeUrl = "",
        description = "Use any URL template with %s",
    );

    companion object {
        fun fromId(id: String): SearchEnginePreset =
            entries.firstOrNull { it.id == id } ?: DUCKDUCKGO
    }
}

enum class ToolbarActionItem(val id: String, val label: String) {
    HOME("home", "Home"),
    BACK("back", "Back"),
    FORWARD("forward", "Forward"),
    NEW_TAB("new_tab", "New Tab"),
    TABS("tabs", "Tabs"),
    MENU("menu", "Menu"),
}

data class BrowserPreferencesState(
    val onboardingCompleted: Boolean = false,
    val searchEngineId: String = SearchEnginePreset.DUCKDUCKGO.id,
    val customSearchTemplate: String = "https://search.brave.com/search?q=%s",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val addressBarPosition: AddressBarPosition = AddressBarPosition.TOP,
    val tabLayoutMode: TabLayoutMode = TabLayoutMode.HORIZONTAL_STRIP,
    val compactModeEnabled: Boolean = false,
    val showRecentlyVisitedOnHome: Boolean = true,
    val homepageBgStyle: HomepageBgStyle = HomepageBgStyle.MATTE_GRID,
    val adBlockMasterEnabled: Boolean = true,
    val trackerProtectionEnabled: Boolean = true,
    val cosmeticFilteringEnabled: Boolean = true,
    val httpsFirstEnabled: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val antiFingerprintingEnabled: Boolean = true,
    val sendDoNotTrack: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val popupGuardEnabled: Boolean = true,
    val redirectGuardEnabled: Boolean = true,
    val autoWipeOnExit: Boolean = false,
    val javaScriptEnabled: Boolean = true,
    val desktopModeByDefault: Boolean = false,
    val openExternalLinksInMono: Boolean = true,
    val readerFontSizeSp: Int = 18,
    val readerTheme: ReaderThemeMode = ReaderThemeMode.OBSIDIAN,
    val activeWorkspaceId: String = "personal",
    val toolbarOrder: List<ToolbarActionItem> = ToolbarActionItem.entries,
    val enabledPluginIds: Set<String> = emptySet(),
    val enabledExtensionIds: Set<String> = emptySet(),
    val customCssSnippet: String = "body { line-height: 1.65 !important; }",
) {
    val activeSearchEngine: SearchEnginePreset
        get() = SearchEnginePreset.fromId(searchEngineId)

    fun buildSearchUrl(query: String): String {
        val encoded = android.net.Uri.encode(query.trim())
        val template = if (activeSearchEngine == SearchEnginePreset.CUSTOM) {
            customSearchTemplate.ifBlank { SearchEnginePreset.DUCKDUCKGO.searchUrlTemplate }
        } else {
            activeSearchEngine.searchUrlTemplate
        }
        return if (template.contains("%s")) {
            template.replace("%s", encoded)
        } else {
            "$template$encoded"
        }
    }
}

class MonoPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SEARCH_ENGINE_ID = stringPreferencesKey("search_engine_id")
        val CUSTOM_SEARCH_TEMPLATE = stringPreferencesKey("custom_search_template")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ADDRESS_BAR_POSITION = stringPreferencesKey("address_bar_position")
        val TAB_LAYOUT_MODE = stringPreferencesKey("tab_layout_mode")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val SHOW_RECENTLY_VISITED = booleanPreferencesKey("show_recently_visited")
        val HOMEPAGE_BG_STYLE = stringPreferencesKey("homepage_bg_style")
        val ADBLOCK_MASTER = booleanPreferencesKey("adblock_master")
        val TRACKER_PROTECTION = booleanPreferencesKey("tracker_protection")
        val COSMETIC_FILTERING = booleanPreferencesKey("cosmetic_filtering")
        val HTTPS_FIRST = booleanPreferencesKey("https_first")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val ANTI_FINGERPRINTING = booleanPreferencesKey("anti_fingerprinting")
        val SEND_DNT = booleanPreferencesKey("send_dnt")
        val STRIP_TRACKING_PARAMS = booleanPreferencesKey("strip_tracking_params")
        val POPUP_GUARD = booleanPreferencesKey("popup_guard")
        val REDIRECT_GUARD = booleanPreferencesKey("redirect_guard")
        val AUTO_WIPE_ON_EXIT = booleanPreferencesKey("auto_wipe_on_exit")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val DESKTOP_MODE_DEFAULT = booleanPreferencesKey("desktop_mode_default")
        val OPEN_EXTERNAL_LINKS = booleanPreferencesKey("open_external_links")
        val READER_FONT_SIZE = intPreferencesKey("reader_font_size")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val ACTIVE_WORKSPACE_ID = stringPreferencesKey("active_workspace_id")
        val TOOLBAR_ORDER = stringPreferencesKey("toolbar_order")
        val ENABLED_PLUGINS = stringSetPreferencesKey("enabled_plugins")
        val ENABLED_EXTENSIONS = stringSetPreferencesKey("enabled_extensions")
        val CUSTOM_CSS_SNIPPET = stringPreferencesKey("custom_css_snippet")
    }

    val preferencesFlow: Flow<BrowserPreferencesState> = context.monoDataStore.data.map { prefs ->
        val toolbarRaw = prefs[Keys.TOOLBAR_ORDER]
        val parsedToolbar = if (toolbarRaw.isNullOrBlank()) {
            ToolbarActionItem.entries
        } else {
            toolbarRaw.split(",")
                .mapNotNull { id -> ToolbarActionItem.entries.firstOrNull { it.id == id } }
                .ifEmpty { ToolbarActionItem.entries }
        }

        BrowserPreferencesState(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            searchEngineId = prefs[Keys.SEARCH_ENGINE_ID] ?: SearchEnginePreset.DUCKDUCKGO.id,
            customSearchTemplate = prefs[Keys.CUSTOM_SEARCH_TEMPLATE] ?: "https://search.brave.com/search?q=%s",
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            addressBarPosition = prefs[Keys.ADDRESS_BAR_POSITION]?.let { runCatching { AddressBarPosition.valueOf(it) }.getOrNull() } ?: AddressBarPosition.TOP,
            tabLayoutMode = prefs[Keys.TAB_LAYOUT_MODE]?.let { runCatching { TabLayoutMode.valueOf(it) }.getOrNull() } ?: TabLayoutMode.HORIZONTAL_STRIP,
            compactModeEnabled = prefs[Keys.COMPACT_MODE] ?: false,
            showRecentlyVisitedOnHome = prefs[Keys.SHOW_RECENTLY_VISITED] ?: true,
            homepageBgStyle = prefs[Keys.HOMEPAGE_BG_STYLE]?.let { runCatching { HomepageBgStyle.valueOf(it) }.getOrNull() } ?: HomepageBgStyle.MATTE_GRID,
            adBlockMasterEnabled = prefs[Keys.ADBLOCK_MASTER] ?: true,
            trackerProtectionEnabled = prefs[Keys.TRACKER_PROTECTION] ?: true,
            cosmeticFilteringEnabled = prefs[Keys.COSMETIC_FILTERING] ?: true,
            httpsFirstEnabled = prefs[Keys.HTTPS_FIRST] ?: true,
            blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
            antiFingerprintingEnabled = prefs[Keys.ANTI_FINGERPRINTING] ?: true,
            sendDoNotTrack = prefs[Keys.SEND_DNT] ?: true,
            stripTrackingParams = prefs[Keys.STRIP_TRACKING_PARAMS] ?: true,
            popupGuardEnabled = prefs[Keys.POPUP_GUARD] ?: true,
            redirectGuardEnabled = prefs[Keys.REDIRECT_GUARD] ?: true,
            autoWipeOnExit = prefs[Keys.AUTO_WIPE_ON_EXIT] ?: false,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            desktopModeByDefault = prefs[Keys.DESKTOP_MODE_DEFAULT] ?: false,
            openExternalLinksInMono = prefs[Keys.OPEN_EXTERNAL_LINKS] ?: true,
            readerFontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: 18,
            readerTheme = prefs[Keys.READER_THEME]?.let { runCatching { ReaderThemeMode.valueOf(it) }.getOrNull() } ?: ReaderThemeMode.OBSIDIAN,
            activeWorkspaceId = prefs[Keys.ACTIVE_WORKSPACE_ID] ?: "personal",
            toolbarOrder = parsedToolbar,
            enabledPluginIds = prefs[Keys.ENABLED_PLUGINS] ?: emptySet(),
            enabledExtensionIds = prefs[Keys.ENABLED_EXTENSIONS] ?: emptySet(),
            customCssSnippet = prefs[Keys.CUSTOM_CSS_SNIPPET] ?: "body { line-height: 1.65 !important; }",
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = update { it[Keys.ONBOARDING_COMPLETED] = completed }
    suspend fun setSearchEngine(id: String) = update { it[Keys.SEARCH_ENGINE_ID] = id }
    suspend fun setCustomSearchTemplate(template: String) = update { it[Keys.CUSTOM_SEARCH_TEMPLATE] = template }
    suspend fun setThemeMode(mode: ThemeMode) = update { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAddressBarPosition(pos: AddressBarPosition) = update { it[Keys.ADDRESS_BAR_POSITION] = pos.name }
    suspend fun setTabLayoutMode(mode: TabLayoutMode) = update { it[Keys.TAB_LAYOUT_MODE] = mode.name }
    suspend fun setCompactMode(enabled: Boolean) = update { it[Keys.COMPACT_MODE] = enabled }
    suspend fun setShowRecentlyVisited(show: Boolean) = update { it[Keys.SHOW_RECENTLY_VISITED] = show }
    suspend fun setHomepageBgStyle(style: HomepageBgStyle) = update { it[Keys.HOMEPAGE_BG_STYLE] = style.name }
    suspend fun setAdBlockMaster(enabled: Boolean) = update { it[Keys.ADBLOCK_MASTER] = enabled }
    suspend fun setTrackerProtection(enabled: Boolean) = update { it[Keys.TRACKER_PROTECTION] = enabled }
    suspend fun setCosmeticFiltering(enabled: Boolean) = update { it[Keys.COSMETIC_FILTERING] = enabled }
    suspend fun setHttpsFirst(enabled: Boolean) = update { it[Keys.HTTPS_FIRST] = enabled }
    suspend fun setBlockThirdPartyCookies(enabled: Boolean) = update { it[Keys.BLOCK_THIRD_PARTY_COOKIES] = enabled }
    suspend fun setAntiFingerprinting(enabled: Boolean) = update { it[Keys.ANTI_FINGERPRINTING] = enabled }
    suspend fun setSendDoNotTrack(enabled: Boolean) = update { it[Keys.SEND_DNT] = enabled }
    suspend fun setStripTrackingParams(enabled: Boolean) = update { it[Keys.STRIP_TRACKING_PARAMS] = enabled }
    suspend fun setPopupGuard(enabled: Boolean) = update { it[Keys.POPUP_GUARD] = enabled }
    suspend fun setRedirectGuard(enabled: Boolean) = update { it[Keys.REDIRECT_GUARD] = enabled }
    suspend fun setAutoWipeOnExit(enabled: Boolean) = update { it[Keys.AUTO_WIPE_ON_EXIT] = enabled }
    suspend fun setJavaScriptEnabled(enabled: Boolean) = update { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    suspend fun setDesktopModeDefault(enabled: Boolean) = update { it[Keys.DESKTOP_MODE_DEFAULT] = enabled }
    suspend fun setOpenExternalLinks(enabled: Boolean) = update { it[Keys.OPEN_EXTERNAL_LINKS] = enabled }
    suspend fun setReaderFontSize(sizeSp: Int) = update { it[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(14, 28) }
    suspend fun setReaderTheme(theme: ReaderThemeMode) = update { it[Keys.READER_THEME] = theme.name }
    suspend fun setActiveWorkspaceId(workspaceId: String) = update { it[Keys.ACTIVE_WORKSPACE_ID] = workspaceId }
    suspend fun setToolbarOrder(order: List<ToolbarActionItem>) = update {
        it[Keys.TOOLBAR_ORDER] = order.joinToString(",") { item -> item.id }
    }

    suspend fun togglePlugin(pluginId: String, enabled: Boolean) = update { prefs ->
        val next = (prefs[Keys.ENABLED_PLUGINS] ?: emptySet()).toMutableSet()
        if (enabled) next.add(pluginId) else next.remove(pluginId)
        prefs[Keys.ENABLED_PLUGINS] = next
    }

    suspend fun toggleExtension(extensionId: String, enabled: Boolean) = update { prefs ->
        val next = (prefs[Keys.ENABLED_EXTENSIONS] ?: emptySet()).toMutableSet()
        if (enabled) next.add(extensionId) else next.remove(extensionId)
        prefs[Keys.ENABLED_EXTENSIONS] = next
    }

    suspend fun setCustomCssSnippet(css: String) = update { it[Keys.CUSTOM_CSS_SNIPPET] = css }

    private suspend inline fun update(crossinline block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.monoDataStore.edit { prefs -> block(prefs) }
    }
}
