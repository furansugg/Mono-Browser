package com.example.browser.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.browser.tabs.DefaultWorkspaces
import com.example.ui.theme.BuiltInMonoThemes
import com.example.ui.theme.ButtonShapeStyle
import com.example.ui.theme.IconStyleMode
import com.example.ui.theme.MonoThemeDefinition
import com.example.ui.theme.MonoUiConfig
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ToolbarAppearance
import com.example.ui.theme.UiSpacingDensity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monoDataStore: DataStore<Preferences> by preferencesDataStore(name = "mono_prefs")

enum class AddressBarPosition { TOP, BOTTOM }
enum class TabLayoutMode { HORIZONTAL_STRIP, VERTICAL_DRAWER, COMPACT_OVERVIEW }
enum class HomepageBgStyle(val label: String) {
    PURE_BLACK("Solid Color"),
    MATTE_GRID("Matte Grid"),
    SUBTLE_HORIZON("2-Color Gradient"),
    TRI_GRADIENT("3-Color Gradient"),
    GEOMETRIC_LINES("Geometric Pattern"),
    MINIMAL_WAVES("Minimal Wallpaper"),
    GLASSMORPHISM("Glassmorphism"),
    CUSTOM_IMAGE("Personal Image"),
}
enum class BgImageScaleMode(val label: String) {
    COVER("Cover"),
    CONTAIN("Contain"),
}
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
    OVERLAYS("overlays", "Overlays"),
    NEW_TAB("new_tab", "New Tab"),
    TABS("tabs", "Tabs"),
    MENU("menu", "Menu"),
}

data class BrowserPreferencesState(
    val activeProfileId: String = "default",
    val onboardingCompleted: Boolean = false,
    val searchEngineId: String = SearchEnginePreset.DUCKDUCKGO.id,
    val customSearchTemplate: String = "https://search.brave.com/search?q=%s",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val selectedThemeId: String = BuiltInMonoThemes.DEFAULT.id,
    val customThemes: List<MonoThemeDefinition> = emptyList(),
    val addressBarPosition: AddressBarPosition = AddressBarPosition.TOP,
    val tabLayoutMode: TabLayoutMode = TabLayoutMode.HORIZONTAL_STRIP,
    val compactModeEnabled: Boolean = false,
    val autoHideToolbars: Boolean = true,
    val showRecentlyVisitedOnHome: Boolean = true,
    val homepageBgStyle: HomepageBgStyle = HomepageBgStyle.MATTE_GRID,
    val bgImagePath: String? = null,
    val bgImageScaleMode: BgImageScaleMode = BgImageScaleMode.COVER,
    val bgImageOffsetX: Float = 0f,
    val bgImageOffsetY: Float = 0f,
    val bgBlurDp: Float = 0f,
    val bgDimAlpha: Float = 0.25f,
    val bgOpacity: Float = 1.0f,
    val bgGradColor1: Long = 0xFF101010L,
    val bgGradColor2: Long = 0xFF262626L,
    val bgGradColor3: Long = 0xFF3A3A3AL,
    val toolbarAppearance: ToolbarAppearance = ToolbarAppearance.SOLID,
    val iconStyle: IconStyleMode = IconStyleMode.MONOCHROME,
    val uiFontScale: Float = 1.0f,
    val buttonShape: ButtonShapeStyle = ButtonShapeStyle.ROUNDED,
    val uiSpacing: UiSpacingDensity = UiSpacingDensity.BALANCED,
    val transparentPanels: Boolean = false,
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
    val translateTargetLang: String = "en",
    val autoTranslateEnabled: Boolean = false,
    val activeWorkspaceId: String = "personal",
    val toolbarOrder: List<ToolbarActionItem> = ToolbarActionItem.entries,
    val enabledPluginIds: Set<String> = emptySet(),
    val enabledExtensionIds: Set<String> = emptySet(),
    val customCssSnippet: String = "body { line-height: 1.65 !important; }",
) {
    val activeSearchEngine: SearchEnginePreset
        get() = SearchEnginePreset.fromId(searchEngineId)

    val allThemes: List<MonoThemeDefinition>
        get() = BuiltInMonoThemes.ALL + customThemes

    val activeThemeDefinition: MonoThemeDefinition
        get() = allThemes.firstOrNull { it.id == selectedThemeId } ?: BuiltInMonoThemes.DEFAULT

    val uiConfig: MonoUiConfig
        get() = MonoUiConfig(
            toolbarAppearance = toolbarAppearance,
            iconStyle = iconStyle,
            fontScale = uiFontScale,
            buttonShape = buttonShape,
            spacingDensity = uiSpacing,
            transparentPanels = transparentPanels,
            interfaceTransparency = activeThemeDefinition.interfaceTransparency,
            cornerRadiusDp = activeThemeDefinition.cornerRadiusDp,
            blurIntensityDp = activeThemeDefinition.blurIntensityDp,
        )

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

    private object GlobalKeys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    private fun pStr(profileId: String, name: String) = stringPreferencesKey("prof_${profileId}_$name")
    private fun pBool(profileId: String, name: String) = booleanPreferencesKey("prof_${profileId}_$name")
    private fun pInt(profileId: String, name: String) = intPreferencesKey("prof_${profileId}_$name")
    private fun pFloat(profileId: String, name: String) = floatPreferencesKey("prof_${profileId}_$name")
    private fun pSet(profileId: String, name: String) = stringSetPreferencesKey("prof_${profileId}_$name")

    private fun Preferences.getStr(profileId: String, name: String): String? =
        this[pStr(profileId, name)] ?: if (profileId == "default") this[stringPreferencesKey(name)] else null

    private fun Preferences.getBool(profileId: String, name: String): Boolean? =
        this[pBool(profileId, name)] ?: if (profileId == "default") this[booleanPreferencesKey(name)] else null

    private fun Preferences.getInt(profileId: String, name: String): Int? =
        this[pInt(profileId, name)] ?: if (profileId == "default") this[intPreferencesKey(name)] else null

    private fun Preferences.getFloat(profileId: String, name: String): Float? =
        this[pFloat(profileId, name)] ?: if (profileId == "default") this[floatPreferencesKey(name)] else null

    private fun Preferences.getSet(profileId: String, name: String): Set<String>? =
        this[pSet(profileId, name)] ?: if (profileId == "default") this[stringSetPreferencesKey(name)] else null

    val preferencesFlow: Flow<BrowserPreferencesState> = context.monoDataStore.data.map { prefs ->
        val pid = prefs[GlobalKeys.ACTIVE_PROFILE_ID] ?: "default"
        val toolbarRaw = prefs.getStr(pid, "toolbar_order")
        val parsedToolbar = if (toolbarRaw.isNullOrBlank()) {
            ToolbarActionItem.entries
        } else {
            toolbarRaw.split(",")
                .mapNotNull { id -> ToolbarActionItem.entries.firstOrNull { it.id == id } }
                .ifEmpty { ToolbarActionItem.entries }
        }

        val customThemes = MonoThemeDefinition.listFromJsonString(prefs.getStr(pid, "custom_themes_json"))
        val selectedThemeId = prefs.getStr(pid, "selected_theme_id") ?: BuiltInMonoThemes.DEFAULT.id

        BrowserPreferencesState(
            activeProfileId = pid,
            onboardingCompleted = prefs[GlobalKeys.ONBOARDING_COMPLETED] ?: false,
            searchEngineId = prefs.getStr(pid, "search_engine_id") ?: SearchEnginePreset.DUCKDUCKGO.id,
            customSearchTemplate = prefs.getStr(pid, "custom_search_template") ?: "https://search.brave.com/search?q=%s",
            themeMode = prefs.getStr(pid, "theme_mode")?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            selectedThemeId = selectedThemeId,
            customThemes = customThemes,
            addressBarPosition = prefs.getStr(pid, "address_bar_position")?.let { runCatching { AddressBarPosition.valueOf(it) }.getOrNull() } ?: AddressBarPosition.TOP,
            tabLayoutMode = prefs.getStr(pid, "tab_layout_mode")?.let { runCatching { TabLayoutMode.valueOf(it) }.getOrNull() } ?: TabLayoutMode.HORIZONTAL_STRIP,
            compactModeEnabled = prefs.getBool(pid, "compact_mode") ?: false,
            autoHideToolbars = prefs.getBool(pid, "auto_hide_toolbars") ?: true,
            showRecentlyVisitedOnHome = prefs.getBool(pid, "show_recently_visited") ?: true,
            homepageBgStyle = prefs.getStr(pid, "homepage_bg_style")?.let { runCatching { HomepageBgStyle.valueOf(it) }.getOrNull() } ?: HomepageBgStyle.MATTE_GRID,
            bgImagePath = prefs.getStr(pid, "bg_image_path")?.takeIf { it.isNotBlank() },
            bgImageScaleMode = prefs.getStr(pid, "bg_image_scale")?.let { runCatching { BgImageScaleMode.valueOf(it) }.getOrNull() } ?: BgImageScaleMode.COVER,
            bgImageOffsetX = prefs.getFloat(pid, "bg_image_offset_x") ?: 0f,
            bgImageOffsetY = prefs.getFloat(pid, "bg_image_offset_y") ?: 0f,
            bgBlurDp = prefs.getFloat(pid, "bg_blur_dp") ?: 0f,
            bgDimAlpha = prefs.getFloat(pid, "bg_dim_alpha") ?: 0.25f,
            bgOpacity = prefs.getFloat(pid, "bg_opacity") ?: 1.0f,
            bgGradColor1 = prefs.getStr(pid, "bg_grad_1")?.toLongOrNull() ?: 0xFF101010L,
            bgGradColor2 = prefs.getStr(pid, "bg_grad_2")?.toLongOrNull() ?: 0xFF262626L,
            bgGradColor3 = prefs.getStr(pid, "bg_grad_3")?.toLongOrNull() ?: 0xFF3A3A3AL,
            toolbarAppearance = prefs.getStr(pid, "toolbar_appearance")?.let { runCatching { ToolbarAppearance.valueOf(it) }.getOrNull() } ?: ToolbarAppearance.SOLID,
            iconStyle = prefs.getStr(pid, "icon_style")?.let { runCatching { IconStyleMode.valueOf(it) }.getOrNull() } ?: IconStyleMode.MONOCHROME,
            uiFontScale = prefs.getFloat(pid, "ui_font_scale") ?: 1.0f,
            buttonShape = prefs.getStr(pid, "button_shape")?.let { runCatching { ButtonShapeStyle.valueOf(it) }.getOrNull() } ?: ButtonShapeStyle.ROUNDED,
            uiSpacing = prefs.getStr(pid, "ui_spacing")?.let { runCatching { UiSpacingDensity.valueOf(it) }.getOrNull() } ?: UiSpacingDensity.BALANCED,
            transparentPanels = prefs.getBool(pid, "transparent_panels") ?: false,
            adBlockMasterEnabled = prefs.getBool(pid, "adblock_master") ?: true,
            trackerProtectionEnabled = prefs.getBool(pid, "tracker_protection") ?: true,
            cosmeticFilteringEnabled = prefs.getBool(pid, "cosmetic_filtering") ?: true,
            httpsFirstEnabled = prefs.getBool(pid, "https_first") ?: true,
            blockThirdPartyCookies = prefs.getBool(pid, "block_third_party_cookies") ?: true,
            antiFingerprintingEnabled = prefs.getBool(pid, "anti_fingerprinting") ?: true,
            sendDoNotTrack = prefs.getBool(pid, "send_dnt") ?: true,
            stripTrackingParams = prefs.getBool(pid, "strip_tracking_params") ?: true,
            popupGuardEnabled = prefs.getBool(pid, "popup_guard") ?: true,
            redirectGuardEnabled = prefs.getBool(pid, "redirect_guard") ?: true,
            autoWipeOnExit = prefs.getBool(pid, "auto_wipe_on_exit") ?: false,
            javaScriptEnabled = prefs.getBool(pid, "javascript_enabled") ?: true,
            desktopModeByDefault = prefs.getBool(pid, "desktop_mode_default") ?: false,
            openExternalLinksInMono = prefs.getBool(pid, "open_external_links") ?: true,
            readerFontSizeSp = prefs.getInt(pid, "reader_font_size") ?: 18,
            readerTheme = prefs.getStr(pid, "reader_theme")?.let { runCatching { ReaderThemeMode.valueOf(it) }.getOrNull() } ?: ReaderThemeMode.OBSIDIAN,
            translateTargetLang = prefs.getStr(pid, "translate_target_lang") ?: "en",
            autoTranslateEnabled = prefs.getBool(pid, "auto_translate_enabled") ?: false,
            activeWorkspaceId = prefs.getStr(pid, "active_workspace_id") ?: DefaultWorkspaces.personalIdFor(pid),
            toolbarOrder = parsedToolbar,
            enabledPluginIds = prefs.getSet(pid, "enabled_plugins") ?: emptySet(),
            enabledExtensionIds = prefs.getSet(pid, "enabled_extensions") ?: emptySet(),
            customCssSnippet = prefs.getStr(pid, "custom_css_snippet") ?: "body { line-height: 1.65 !important; }",
        )
    }

    suspend fun setActiveProfileId(profileId: String) = context.monoDataStore.edit {
        it[GlobalKeys.ACTIVE_PROFILE_ID] = profileId
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = context.monoDataStore.edit {
        it[GlobalKeys.ONBOARDING_COMPLETED] = completed
    }

    suspend fun clearProfilePreferences(profileId: String) = context.monoDataStore.edit { prefs ->
        val prefix = "prof_${profileId}_"
        val keysToRemove = prefs.asMap().keys.filter { it.name.startsWith(prefix) }
        keysToRemove.forEach { prefs.remove(it) }
    }

    suspend fun setSearchEngine(id: String) = updateActive { pid, p -> p[pStr(pid, "search_engine_id")] = id }
    suspend fun setCustomSearchTemplate(template: String) = updateActive { pid, p -> p[pStr(pid, "custom_search_template")] = template }
    suspend fun setThemeMode(mode: ThemeMode) = updateActive { pid, p ->
        p[pStr(pid, "theme_mode")] = mode.name
        if (mode == ThemeMode.LIGHT && p[pStr(pid, "selected_theme_id")] in listOf(null, "preset_mono_black", "preset_mono_graphite")) {
            p[pStr(pid, "selected_theme_id")] = "preset_mono_light"
        } else if (mode == ThemeMode.DARK && p[pStr(pid, "selected_theme_id")] == "preset_mono_light") {
            p[pStr(pid, "selected_theme_id")] = "preset_mono_black"
        }
    }

    suspend fun selectTheme(themeId: String, isDark: Boolean) = updateActive { pid, p ->
        p[pStr(pid, "selected_theme_id")] = themeId
        p[pStr(pid, "theme_mode")] = if (isDark) ThemeMode.DARK.name else ThemeMode.LIGHT.name
    }

    suspend fun saveCustomThemes(themes: List<MonoThemeDefinition>) = updateActive { pid, p ->
        p[pStr(pid, "custom_themes_json")] = MonoThemeDefinition.listToJsonString(themes)
    }

    suspend fun setAddressBarPosition(pos: AddressBarPosition) = updateActive { pid, p -> p[pStr(pid, "address_bar_position")] = pos.name }
    suspend fun setTabLayoutMode(mode: TabLayoutMode) = updateActive { pid, p -> p[pStr(pid, "tab_layout_mode")] = mode.name }
    suspend fun setCompactMode(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "compact_mode")] = enabled }
    suspend fun setAutoHideToolbars(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "auto_hide_toolbars")] = enabled }
    suspend fun setShowRecentlyVisited(show: Boolean) = updateActive { pid, p -> p[pBool(pid, "show_recently_visited")] = show }
    suspend fun setHomepageBgStyle(style: HomepageBgStyle) = updateActive { pid, p -> p[pStr(pid, "homepage_bg_style")] = style.name }
    suspend fun setBgImagePath(path: String?) = updateActive { pid, p ->
        if (path.isNullOrBlank()) p.remove(pStr(pid, "bg_image_path")) else p[pStr(pid, "bg_image_path")] = path
    }
    suspend fun setBgImageScaleMode(mode: BgImageScaleMode) = updateActive { pid, p -> p[pStr(pid, "bg_image_scale")] = mode.name }
    suspend fun setBgImageOffsets(x: Float, y: Float) = updateActive { pid, p ->
        p[pFloat(pid, "bg_image_offset_x")] = x.coerceIn(-1f, 1f)
        p[pFloat(pid, "bg_image_offset_y")] = y.coerceIn(-1f, 1f)
    }
    suspend fun setBgBlurDp(blur: Float) = updateActive { pid, p -> p[pFloat(pid, "bg_blur_dp")] = blur.coerceIn(0f, 25f) }
    suspend fun setBgDimAlpha(dim: Float) = updateActive { pid, p -> p[pFloat(pid, "bg_dim_alpha")] = dim.coerceIn(0f, 0.85f) }
    suspend fun setBgOpacity(opacity: Float) = updateActive { pid, p -> p[pFloat(pid, "bg_opacity")] = opacity.coerceIn(0.15f, 1f) }
    suspend fun setBgGradientColors(c1: Long, c2: Long, c3: Long) = updateActive { pid, p ->
        p[pStr(pid, "bg_grad_1")] = c1.toString()
        p[pStr(pid, "bg_grad_2")] = c2.toString()
        p[pStr(pid, "bg_grad_3")] = c3.toString()
    }
    suspend fun setToolbarAppearance(mode: ToolbarAppearance) = updateActive { pid, p -> p[pStr(pid, "toolbar_appearance")] = mode.name }
    suspend fun setIconStyle(mode: IconStyleMode) = updateActive { pid, p -> p[pStr(pid, "icon_style")] = mode.name }
    suspend fun setUiFontScale(scale: Float) = updateActive { pid, p -> p[pFloat(pid, "ui_font_scale")] = scale.coerceIn(0.85f, 1.3f) }
    suspend fun setButtonShape(shape: ButtonShapeStyle) = updateActive { pid, p -> p[pStr(pid, "button_shape")] = shape.name }
    suspend fun setUiSpacing(density: UiSpacingDensity) = updateActive { pid, p -> p[pStr(pid, "ui_spacing")] = density.name }
    suspend fun setTransparentPanels(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "transparent_panels")] = enabled }

    suspend fun resetAppearanceToDefault() = updateActive { pid, p ->
        p[pStr(pid, "selected_theme_id")] = BuiltInMonoThemes.DEFAULT.id
        p[pStr(pid, "theme_mode")] = ThemeMode.DARK.name
        p[pStr(pid, "homepage_bg_style")] = HomepageBgStyle.MATTE_GRID.name
        p.remove(pStr(pid, "bg_image_path"))
        p[pFloat(pid, "bg_blur_dp")] = 0f
        p[pFloat(pid, "bg_dim_alpha")] = 0.25f
        p[pFloat(pid, "bg_opacity")] = 1.0f
        p[pFloat(pid, "bg_image_offset_x")] = 0f
        p[pFloat(pid, "bg_image_offset_y")] = 0f
        p[pStr(pid, "toolbar_appearance")] = ToolbarAppearance.SOLID.name
        p[pStr(pid, "icon_style")] = IconStyleMode.MONOCHROME.name
        p[pFloat(pid, "ui_font_scale")] = 1.0f
        p[pStr(pid, "button_shape")] = ButtonShapeStyle.ROUNDED.name
        p[pStr(pid, "ui_spacing")] = UiSpacingDensity.BALANCED.name
        p[pBool(pid, "transparent_panels")] = false
    }

    suspend fun setAdBlockMaster(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "adblock_master")] = enabled }
    suspend fun setTrackerProtection(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "tracker_protection")] = enabled }
    suspend fun setCosmeticFiltering(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "cosmetic_filtering")] = enabled }
    suspend fun setHttpsFirst(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "https_first")] = enabled }
    suspend fun setBlockThirdPartyCookies(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "block_third_party_cookies")] = enabled }
    suspend fun setAntiFingerprinting(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "anti_fingerprinting")] = enabled }
    suspend fun setSendDoNotTrack(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "send_dnt")] = enabled }
    suspend fun setStripTrackingParams(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "strip_tracking_params")] = enabled }
    suspend fun setPopupGuard(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "popup_guard")] = enabled }
    suspend fun setRedirectGuard(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "redirect_guard")] = enabled }
    suspend fun setAutoWipeOnExit(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "auto_wipe_on_exit")] = enabled }
    suspend fun setJavaScriptEnabled(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "javascript_enabled")] = enabled }
    suspend fun setDesktopModeDefault(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "desktop_mode_default")] = enabled }
    suspend fun setOpenExternalLinks(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "open_external_links")] = enabled }
    suspend fun setReaderFontSize(sizeSp: Int) = updateActive { pid, p -> p[pInt(pid, "reader_font_size")] = sizeSp.coerceIn(14, 28) }
    suspend fun setReaderTheme(theme: ReaderThemeMode) = updateActive { pid, p -> p[pStr(pid, "reader_theme")] = theme.name }
    suspend fun setTranslateTargetLang(langCode: String) = updateActive { pid, p -> p[pStr(pid, "translate_target_lang")] = langCode }
    suspend fun setAutoTranslateEnabled(enabled: Boolean) = updateActive { pid, p -> p[pBool(pid, "auto_translate_enabled")] = enabled }
    suspend fun setActiveWorkspaceId(workspaceId: String) = updateActive { pid, p -> p[pStr(pid, "active_workspace_id")] = workspaceId }
    suspend fun setToolbarOrder(order: List<ToolbarActionItem>) = updateActive { pid, p ->
        p[pStr(pid, "toolbar_order")] = order.joinToString(",") { item -> item.id }
    }

    suspend fun togglePlugin(pluginId: String, enabled: Boolean) = updateActive { pid, p ->
        val next = (p.getSet(pid, "enabled_plugins") ?: emptySet()).toMutableSet()
        if (enabled) next.add(pluginId) else next.remove(pluginId)
        p[pSet(pid, "enabled_plugins")] = next
    }

    suspend fun toggleExtension(extensionId: String, enabled: Boolean) = updateActive { pid, p ->
        val next = (p.getSet(pid, "enabled_extensions") ?: emptySet()).toMutableSet()
        if (enabled) next.add(extensionId) else next.remove(extensionId)
        p[pSet(pid, "enabled_extensions")] = next
    }

    suspend fun setCustomCssSnippet(css: String) = updateActive { pid, p -> p[pStr(pid, "custom_css_snippet")] = css }

    private suspend inline fun updateActive(crossinline block: (profileId: String, MutablePreferences) -> Unit) {
        context.monoDataStore.edit { prefs ->
            val pid = prefs[GlobalKeys.ACTIVE_PROFILE_ID] ?: "default"
            block(pid, prefs)
        }
    }
}
