package com.example.browser.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.adblock.AdBlockStatsSnapshot
import com.example.browser.storage.AddressBarPosition
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.HomepageBgStyle
import com.example.browser.storage.PermissionState
import com.example.browser.storage.SearchEnginePreset
import com.example.browser.storage.SitePermissionEntity
import com.example.browser.storage.TabLayoutMode
import com.example.browser.storage.ToolbarActionItem
import com.example.browser.storage.WorkspaceEntity
import com.example.browser.storage.WorkspaceRuleEntity
import com.example.browser.translate.TranslateLanguage
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    prefs: BrowserPreferencesState,
    activeProfileName: String,
    profilesCount: Int,
    webAppsCount: Int,
    adBlockStats: AdBlockStatsSnapshot,
    workspaces: List<WorkspaceEntity>,
    workspaceRules: List<WorkspaceRuleEntity>,
    sitePermissions: List<SitePermissionEntity>,
    onBack: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenWebApps: () -> Unit,
    onOpenAdBlockDashboard: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPluginsExtensions: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAddressBarPos: (AddressBarPosition) -> Unit,
    onSetTabLayoutMode: (TabLayoutMode) -> Unit,
    onSetCompactMode: (Boolean) -> Unit,
    onSetAutoHideToolbars: (Boolean) -> Unit,
    onSetShowRecentlyVisited: (Boolean) -> Unit,
    onSetHomepageBgStyle: (HomepageBgStyle) -> Unit,
    onSetToolbarOrder: (List<ToolbarActionItem>) -> Unit,
    onSetSearchEngine: (String) -> Unit,
    onSetCustomSearchTemplate: (String) -> Unit,
    onSetTranslateTargetLang: (String) -> Unit,
    onSetAutoTranslate: (Boolean) -> Unit,
    onSetHttpsFirst: (Boolean) -> Unit,
    onSetBlockThirdPartyCookies: (Boolean) -> Unit,
    onSetAntiFingerprinting: (Boolean) -> Unit,
    onSetSendDoNotTrack: (Boolean) -> Unit,
    onSetStripTrackingParams: (Boolean) -> Unit,
    onSetPopupGuard: (Boolean) -> Unit,
    onSetRedirectGuard: (Boolean) -> Unit,
    onSetAutoWipeOnExit: (Boolean) -> Unit,
    onSetJavaScript: (Boolean) -> Unit,
    onSetDesktopModeDefault: (Boolean) -> Unit,
    onSetOpenExternalLinks: (Boolean) -> Unit,
    onClearBrowsingData: (history: Boolean, cookies: Boolean, cache: Boolean, permissions: Boolean) -> Unit,
    onCreateWorkspace: (String) -> Unit,
    onDeleteWorkspace: (WorkspaceEntity) -> Unit,
    onAddWorkspaceRule: (String, String) -> Unit,
    onDeleteWorkspaceRule: (Long) -> Unit,
    onUpdateSitePermission: (host: String, cam: PermissionState?, mic: PermissionState?, loc: PermissionState?) -> Unit,
    onDeleteSitePermission: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette
    val context = LocalContext.current
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showPermissionsDialog by remember { mutableStateOf(false) }
    var showToolbarDialog by remember { mutableStateOf(false) }
    var showCustomSearchDialog by remember { mutableStateOf(false) }
    var showWorkspaceDialog by remember { mutableStateOf(false) }
    var showWorkspaceRulesDialog by remember { mutableStateOf(false) }
    var showTranslateLangDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = palette.bgPrimary,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Text("Settings", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                }
            }

            // 0. Profiles
            item {
                SettingsSection("Browser Profiles") {
                    SettingsActionRow(
                        title = "Active Profile: $activeProfileName",
                        subtitle = "$profilesCount profile(s) · Isolated cookies, history, bookmarks, search & theme",
                        onClick = onOpenProfiles,
                        testTag = "settings_profiles",
                    )
                }
            }

            // 1. General
            item {
                SettingsSection("1. General") {
                    SettingsSwitchRow(
                        title = "Show Recently Visited on Home",
                        subtitle = "Display recent pages from normal tabs on Mono Home",
                        checked = prefs.showRecentlyVisitedOnHome,
                        onCheckedChange = onSetShowRecentlyVisited,
                    )
                    SettingsSwitchRow(
                        title = "Open External Links in Mono",
                        subtitle = "Handle http/https links sent from other apps",
                        checked = prefs.openExternalLinksInMono,
                        onCheckedChange = onSetOpenExternalLinks,
                    )
                    SettingsActionRow(
                        title = "Installed Web Apps",
                        subtitle = "$webAppsCount home screen shortcut(s) in this profile",
                        onClick = onOpenWebApps,
                        testTag = "settings_webapps",
                    )
                    SettingsActionRow(
                        title = "Translation Target Language",
                        subtitle = "${TranslateLanguage.findByCode(prefs.translateTargetLang).name} (${TranslateLanguage.findByCode(prefs.translateTargetLang).nativeName})",
                        onClick = { showTranslateLangDialog = true },
                        testTag = "settings_translate_language",
                    )
                    SettingsSwitchRow(
                        title = "Auto-Translate Foreign Pages",
                        subtitle = "Automatically translate pages to ${TranslateLanguage.findByCode(prefs.translateTargetLang).name}",
                        checked = prefs.autoTranslateEnabled,
                        onCheckedChange = onSetAutoTranslate,
                    )
                }
            }

            // 2. Appearance
            item {
                SettingsSection("2. Appearance & Theme Studio") {
                    SettingsActionRow(
                        title = "Theme Studio & Wallpapers",
                        subtitle = "${prefs.activeThemeDefinition.name} · ${prefs.homepageBgStyle.label}",
                        onClick = onOpenThemeStudio,
                        testTag = "settings_theme_studio",
                    )
                    SettingsChoiceRow(
                        title = "Theme Mode",
                        options = ThemeMode.entries.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                        selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode),
                        onSelect = { onSetThemeMode(ThemeMode.entries[it]) },
                    )
                    SettingsChoiceRow(
                        title = "Address Bar Placement",
                        options = listOf("Top", "Bottom"),
                        selectedIndex = if (prefs.addressBarPosition == AddressBarPosition.TOP) 0 else 1,
                        onSelect = { onSetAddressBarPos(if (it == 0) AddressBarPosition.TOP else AddressBarPosition.BOTTOM) },
                    )
                    val quickBgOptions = listOf(HomepageBgStyle.PURE_BLACK, HomepageBgStyle.MATTE_GRID, HomepageBgStyle.SUBTLE_HORIZON)
                    SettingsChoiceRow(
                        title = "Quick Background",
                        options = listOf("Solid", "Matte Grid", "Gradient"),
                        selectedIndex = quickBgOptions.indexOf(prefs.homepageBgStyle).coerceAtLeast(0),
                        onSelect = { onSetHomepageBgStyle(quickBgOptions[it]) },
                    )
                    SettingsSwitchRow(
                        title = "Auto-Hide Bars on Scroll",
                        subtitle = "Hide top and bottom bars while scrolling down webpages",
                        checked = prefs.autoHideToolbars,
                        onCheckedChange = onSetAutoHideToolbars,
                    )
                    SettingsSwitchRow(
                        title = "Compact Browsing Mode",
                        subtitle = "Minimize visible browser bars while reading pages",
                        checked = prefs.compactModeEnabled,
                        onCheckedChange = onSetCompactMode,
                    )
                    SettingsActionRow(
                        title = "Toolbar Arrangement",
                        subtitle = prefs.toolbarOrder.joinToString(" · ") { it.label },
                        onClick = { showToolbarDialog = true },
                    )
                }
            }

            // 3. Privacy and Security
            item {
                SettingsSection("3. Privacy and Security") {
                    SettingsSwitchRow(
                        title = "HTTPS-First Browsing",
                        subtitle = "Automatically upgrade HTTP navigations to HTTPS with fallback",
                        checked = prefs.httpsFirstEnabled,
                        onCheckedChange = onSetHttpsFirst,
                    )
                    SettingsSwitchRow(
                        title = "Block Third-Party Cookies",
                        subtitle = "Prevent cross-site cookie tracking by default",
                        checked = prefs.blockThirdPartyCookies,
                        onCheckedChange = onSetBlockThirdPartyCookies,
                    )
                    SettingsSwitchRow(
                        title = "Anti-Fingerprinting Mitigations",
                        subtitle = "Normalize hardware concurrency, memory, and disable battery API",
                        checked = prefs.antiFingerprintingEnabled,
                        onCheckedChange = onSetAntiFingerprinting,
                    )
                    SettingsSwitchRow(
                        title = "Send Do Not Track & GPC",
                        subtitle = "Attach DNT: 1 and Sec-GPC: 1 headers to requests",
                        checked = prefs.sendDoNotTrack,
                        onCheckedChange = onSetSendDoNotTrack,
                    )
                    SettingsSwitchRow(
                        title = "Strip Tracking Parameters",
                        subtitle = "Remove utm_*, fbclid, gclid, igshid, and ref tokens from links",
                        checked = prefs.stripTrackingParams,
                        onCheckedChange = onSetStripTrackingParams,
                    )
                    SettingsSwitchRow(
                        title = "Pop-up Blocking Guard",
                        subtitle = "Block unrequested popup windows triggered by scripts",
                        checked = prefs.popupGuardEnabled,
                        onCheckedChange = onSetPopupGuard,
                    )
                    SettingsSwitchRow(
                        title = "External App Redirect Guard",
                        subtitle = "Prompt before sites hand off intent://, market://, or tel:// schemes",
                        checked = prefs.redirectGuardEnabled,
                        onCheckedChange = onSetRedirectGuard,
                    )
                    SettingsSwitchRow(
                        title = "Auto-Wipe Browsing Data on Exit",
                        subtitle = "Automatically clear history, cookies, and cache when leaving Mono",
                        checked = prefs.autoWipeOnExit,
                        onCheckedChange = onSetAutoWipeOnExit,
                    )
                    SettingsActionRow(
                        title = "Private DNS (DoT / DoH)",
                        subtitle = "Chromium WebView honors Android's system Private DNS settings",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                    )
                    SettingsActionRow(
                        title = "Per-Site Permissions",
                        subtitle = "${sitePermissions.size} site override(s) configured",
                        onClick = { showPermissionsDialog = true },
                    )
                    SettingsActionRow(
                        title = "Clear Browsing Data",
                        subtitle = "Clear history, cookies, cache, and site permissions",
                        onClick = { showClearDataDialog = true },
                        testTag = "settings_clear_browsing_data",
                    )
                }
            }

            // 4. Ad Blocking
            item {
                SettingsSection("4. Ad Blocking") {
                    SettingsActionRow(
                        title = "Ad & Tracker Blocking Dashboard",
                        subtitle = "${adBlockStats.totalBlocked} requests blocked · EasyList & EasyPrivacy",
                        onClick = onOpenAdBlockDashboard,
                        testTag = "settings_adblock_dashboard",
                    )
                }
            }

            // 5. Search Engines
            item {
                SettingsSection("5. Search Engines") {
                    SearchEnginePreset.entries.forEach { preset ->
                        val selected = prefs.searchEngineId == preset.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (preset == SearchEnginePreset.CUSTOM) {
                                        showCustomSearchDialog = true
                                    } else {
                                        onSetSearchEngine(preset.id)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.displayName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    text = if (preset == SearchEnginePreset.CUSTOM) prefs.customSearchTemplate else preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.textPrimary)
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.border)
                    }
                }
            }

            // 6. Tabs and Workspaces
            item {
                SettingsSection("6. Tabs and Workspaces") {
                    SettingsChoiceRow(
                        title = "Tab Layout",
                        options = listOf("Horizontal Strip", "Vertical Drawer", "Overview Only"),
                        selectedIndex = TabLayoutMode.entries.indexOf(prefs.tabLayoutMode),
                        onSelect = { onSetTabLayoutMode(TabLayoutMode.entries[it]) },
                    )
                    SettingsActionRow(
                        title = "Manage Workspaces",
                        subtitle = "${workspaces.size} workspaces (${workspaces.joinToString(", ") { it.name }})",
                        onClick = { showWorkspaceDialog = true },
                    )
                    SettingsActionRow(
                        title = "Workspace Auto-Rules",
                        subtitle = "${workspaceRules.size} domain routing rule(s) configured",
                        onClick = { showWorkspaceRulesDialog = true },
                    )
                }
            }

            // 7. Downloads
            item {
                SettingsSection("7. Downloads") {
                    SettingsActionRow(
                        title = "Open Download Manager",
                        subtitle = "Local app storage with FileProvider sharing & MediaStore export",
                        onClick = onOpenDownloads,
                    )
                }
            }

            // 8. Advanced
            item {
                SettingsSection("8. Advanced") {
                    SettingsSwitchRow(
                        title = "Desktop Site by Default",
                        subtitle = "Request desktop viewport and user-agent for new tabs",
                        checked = prefs.desktopModeByDefault,
                        onCheckedChange = onSetDesktopModeDefault,
                    )
                    SettingsSwitchRow(
                        title = "Enable JavaScript",
                        subtitle = "Recommended for modern web apps; disable for strict static browsing",
                        checked = prefs.javaScriptEnabled,
                        onCheckedChange = onSetJavaScript,
                    )
                    SettingsActionRow(
                        title = "Plugins & Extensions (20 Built-in)",
                        subtitle = "${prefs.enabledPluginIds.size} plugins · ${prefs.enabledExtensionIds.size} extensions active",
                        onClick = onOpenPluginsExtensions,
                        testTag = "settings_plugins_extensions",
                    )
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Sandboxed Add-on Architecture", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Mono bundles 10 engine-level plugins and 10 sandboxed page extensions with isolated permissions. Untrusted external .crx/.xpi binaries remain blocked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }

            // 9. About Mono Browser
            item {
                SettingsSection("9. About Mono Browser") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_mono_mark),
                                contentDescription = "Mono Browser",
                                modifier = Modifier.size(36.dp),
                            )
                            Column {
                                Text("Mono Browser · v1.2", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("Browse without the clutter.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                        Text(
                            text = "100% Free · Open Source · No Ads · No Telemetry · No Accounts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Engine Architecture: Uses Android's Chromium-backed System WebView (androidx.webkit) behind a modular EngineSession abstraction, enabling real Blink/V8 rendering and network-level ad interception in a reproducible Gradle APK while keeping Mono's UI and filter engine ready for future custom Cromite native builds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showClearDataDialog) {
        var clearHistory by remember { mutableStateOf(true) }
        var clearCookies by remember { mutableStateOf(true) }
        var clearCache by remember { mutableStateOf(true) }
        var clearPerms by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Clear Browsing Data", color = palette.textPrimary) },
            text = {
                Column {
                    ClearCheckboxRow("Browsing History", clearHistory) { clearHistory = it }
                    ClearCheckboxRow("Cookies & Site Data", clearCookies) { clearCookies = it }
                    ClearCheckboxRow("Cached Files", clearCache) { clearCache = it }
                    ClearCheckboxRow("Site Permissions & Allowlist", clearPerms) { clearPerms = it }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearBrowsingData(clearHistory, clearCookies, clearCache, clearPerms)
                        showClearDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Clear Selected")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showCustomSearchDialog) {
        var template by remember { mutableStateOf(prefs.customSearchTemplate) }
        AlertDialog(
            onDismissRequest = { showCustomSearchDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Custom Search Engine", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = template,
                    onValueChange = { template = it },
                    label = { Text("URL template with %s") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (template.isNotBlank()) {
                            onSetCustomSearchTemplate(template)
                            onSetSearchEngine(SearchEnginePreset.CUSTOM.id)
                            showCustomSearchDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomSearchDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showToolbarDialog) {
        var workingOrder by remember(prefs.toolbarOrder) { mutableStateOf(prefs.toolbarOrder) }
        AlertDialog(
            onDismissRequest = { showToolbarDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Bottom Toolbar Order", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    workingOrder.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(item.label, color = palette.textPrimary)
                            Row {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val mutable = workingOrder.toMutableList()
                                            val swapped = mutable[idx - 1]
                                            mutable[idx - 1] = mutable[idx]
                                            mutable[idx] = swapped
                                            workingOrder = mutable
                                        }
                                    },
                                    enabled = idx > 0,
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = palette.textPrimary)
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < workingOrder.lastIndex) {
                                            val mutable = workingOrder.toMutableList()
                                            val swapped = mutable[idx + 1]
                                            mutable[idx + 1] = mutable[idx]
                                            mutable[idx] = swapped
                                            workingOrder = mutable
                                        }
                                    },
                                    enabled = idx < workingOrder.lastIndex,
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetToolbarOrder(workingOrder)
                        showToolbarDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showToolbarDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showWorkspaceDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWorkspaceDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Manage Workspaces", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    workspaces.forEach { ws ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(ws.name, color = palette.textPrimary)
                            if (!ws.isDefault) {
                                IconButton(onClick = { onDeleteWorkspace(ws) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete workspace", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Add new workspace") },
                        singleLine = true,
                    )
                    OutlinedButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreateWorkspace(newName)
                                newName = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Create Workspace", color = palette.textPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkspaceDialog = false }) { Text("Done", color = palette.textPrimary) }
            },
        )
    }

    if (showWorkspaceRulesDialog) {
        var domainInput by remember { mutableStateOf("") }
        var selectedWorkspaceId by remember(workspaces) {
            mutableStateOf(workspaces.firstOrNull { !it.isDefault }?.id ?: workspaces.firstOrNull()?.id ?: "personal")
        }
        AlertDialog(
            onDismissRequest = { showWorkspaceRulesDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Workspace Auto-Rules", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Automatically open matching domains inside a dedicated workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    if (workspaceRules.isEmpty()) {
                        Text("No rules added yet (e.g., github.com -> Work).", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    } else {
                        workspaceRules.forEach { rule ->
                            val wsName = workspaces.firstOrNull { it.id == rule.workspaceId }?.name ?: rule.workspaceId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.domainPattern, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Text("Routes to $wsName", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                                IconButton(onClick = { onDeleteWorkspaceRule(rule.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = { Text("Domain (e.g. github.com)") },
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        workspaces.forEach { ws ->
                            val selected = ws.id == selectedWorkspaceId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) palette.accent else palette.bgCard)
                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                    .clickable { selectedWorkspaceId = ws.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = ws.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.onAccent else palette.textSecondary,
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (domainInput.isNotBlank()) {
                                onAddWorkspaceRule(domainInput, selectedWorkspaceId)
                                domainInput = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Add Auto-Rule", color = palette.textPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkspaceRulesDialog = false }) { Text("Done", color = palette.textPrimary) }
            },
        )
    }

    if (showPermissionsDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionsDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Per-Site Permissions", color = palette.textPrimary) },
            text = {
                if (sitePermissions.isEmpty()) {
                    Text("No site-specific permission overrides saved.", color = palette.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sitePermissions.forEach { sp ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sp.host, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Text(
                                        text = "JS:${if (sp.allowJavaScript) "ON" else "OFF"} · Cam:${sp.camera} · Mic:${sp.microphone} · Loc:${sp.location}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                IconButton(onClick = { onDeleteSitePermission(sp.host) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Reset site", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPermissionsDialog = false }) { Text("Close", color = palette.textPrimary) }
            },
        )
    }

    if (showTranslateLangDialog) {
        AlertDialog(
            onDismissRequest = { showTranslateLangDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Target Translation Language", color = palette.textPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                ) {
                    items(TranslateLanguage.ALL.size) { idx ->
                        val lang = TranslateLanguage.ALL[idx]
                        val selected = lang.code.equals(prefs.translateTargetLang, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetTranslateTargetLang(lang.code)
                                    showTranslateLangDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${lang.name} (${lang.nativeName})", color = palette.textPrimary)
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.accent)
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.border)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTranslateLangDialog = false }) { Text("Close", color = palette.textPrimary) }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = MonoTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.bgCard)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp)),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
    HorizontalDivider(thickness = 0.5.dp, color = palette.border)
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textSecondary)
    }
    HorizontalDivider(thickness = 0.5.dp, color = palette.border)
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = MonoTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else palette.bgSecondary)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) palette.onAccent else palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = palette.border)
}

@Composable
private fun ClearCheckboxRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }
}
