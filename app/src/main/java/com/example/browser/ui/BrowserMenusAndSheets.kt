package com.example.browser.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.adblock.BlockedEvent
import com.example.browser.adblock.FilterCategory
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.engine.PendingExternalRedirect
import com.example.browser.engine.PendingSitePermission
import com.example.browser.engine.SiteCapability
import com.example.browser.extensions.TocHeading
import com.example.browser.privacy.OfflineQrGenerator
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.BrowserProfileEntity
import com.example.browser.storage.SearchEnginePreset
import com.example.browser.tabs.BrowserTab
import com.example.ui.theme.MonoTheme
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteShieldSheet(
    activeTab: BrowserTab?,
    prefs: BrowserPreferencesState,
    siteAdBlockEnabled: Boolean,
    siteThirdPartyCookiesAllowed: Boolean,
    siteJavaScriptAllowed: Boolean,
    blockedEvents: List<BlockedEvent>,
    onDismiss: () -> Unit,
    onToggleSiteAdBlock: (String) -> Unit,
    onToggleSiteThirdPartyCookies: (String) -> Unit,
    onToggleSiteJavaScript: (String) -> Unit,
    onOpenAdBlockSettings: () -> Unit,
) {
    val palette = MonoTheme.palette
    val host = BrowserUrlUtils.extractHost(activeTab?.url.orEmpty())
    val adsCount = blockedEvents.count { it.category != FilterCategory.TRACKER }
    val trackersCount = blockedEvents.count { it.category == FilterCategory.TRACKER }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSecondary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = palette.textPrimary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = host.ifBlank { "Mono Home" },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (activeTab?.isSecureHttps == true) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = when {
                                activeTab?.isHomepage == true -> "Local Mono Homepage · Zero network requests"
                                activeTab?.isSecureHttps == true -> "Encrypted HTTPS Connection"
                                else -> "Unencrypted HTTP Connection"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }

            if (host.isNotBlank()) {
                ShieldToggleCard(
                    title = "Ad & Tracker Blocking on Site",
                    subtitle = if (siteAdBlockEnabled && prefs.adBlockMasterEnabled) "Active for $host" else "Paused / Allowlisted",
                    checked = siteAdBlockEnabled && prefs.adBlockMasterEnabled,
                    onCheckedChange = { onToggleSiteAdBlock(host) },
                )
                ShieldToggleCard(
                    title = "Allow Third-Party Cookies",
                    subtitle = if (siteThirdPartyCookiesAllowed) "Allowed on $host" else "Blocked by default",
                    checked = siteThirdPartyCookiesAllowed,
                    onCheckedChange = { onToggleSiteThirdPartyCookies(host) },
                )
                ShieldToggleCard(
                    title = "Site JavaScript Execution",
                    subtitle = if (siteJavaScriptAllowed && prefs.javaScriptEnabled) "Enabled on $host" else "Blocked on $host (Strict)",
                    checked = siteJavaScriptAllowed && prefs.javaScriptEnabled,
                    onCheckedChange = { onToggleSiteJavaScript(host) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ShieldStatBox(label = "Ads Blocked (Page)", value = adsCount.toString(), modifier = Modifier.weight(1f))
                ShieldStatBox(label = "Trackers Blocked", value = trackersCount.toString(), modifier = Modifier.weight(1f))
            }

            if (blockedEvents.isNotEmpty()) {
                Text(
                    text = "Blocked Requests on This Page",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textSecondary,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp)),
                ) {
                    items(blockedEvents.take(25)) { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.host, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ev.matchedRule, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(ev.category.name, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.border)
                    }
                }
            }

            Button(
                onClick = onOpenAdBlockSettings,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open Ad Blocking Dashboard")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ShieldToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ShieldStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = MonoTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text(text = value, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowserMenuSheet(
    activeTab: BrowserTab?,
    activeProfile: BrowserProfileEntity?,
    activeSearchEngine: SearchEnginePreset,
    compactMode: Boolean,
    splitScreenEnabled: Boolean,
    activeAddonsCount: Int,
    filgerConnected: Boolean = false,
    filgerMediaCount: Int = 0,
    onDismiss: () -> Unit,
    onOpenFilger: () -> Unit = {},
    onSendPageToFilger: () -> Unit = {},
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onOpenProfiles: () -> Unit,
    onSelectSearchEngine: (String) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenWebApps: () -> Unit,
    onInstallWebApp: () -> Unit,
    onOpenTranslate: () -> Unit,
    onOpenVerticalTabs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPluginsExtensions: () -> Unit,
    onOpenOverlays: () -> Unit,
    onOpenReaderMode: () -> Unit,
    onOpenToc: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleSplitScreen: () -> Unit,
    onToggleCompactMode: () -> Unit,
    onSaveOffline: () -> Unit,
    onShowQrCode: () -> Unit,
    onShareUrl: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenExternal: () -> Unit,
    onBurnSession: () -> Unit,
    onOpenAdBlock: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    val onPage = activeTab != null && !activeTab.isHomepage
    var searchMenuOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSecondary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Active Profile & Search Engine Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                    .clickable(onClick = onOpenProfiles)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("menu_active_profile_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val avatarBmp = remember(activeProfile?.avatarImagePath) {
                    activeProfile?.avatarImagePath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    if (avatarBmp != null) {
                        Image(
                            bitmap = avatarBmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(34.dp),
                        )
                    } else {
                        Text(
                            text = activeProfile?.avatarSymbol?.ifBlank { "M" } ?: "M",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.onAccent,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeProfile?.name ?: "Default Profile",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Tap to switch profile",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }

                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.bgElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .clickable { searchMenuOpen = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("menu_search_engine_button"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = activeSearchEngine.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Switch search engine",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = searchMenuOpen,
                        onDismissRequest = { searchMenuOpen = false },
                    ) {
                        SearchEnginePreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(preset.displayName, color = palette.textPrimary)
                                        if (activeSearchEngine == preset) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                onClick = {
                                    onSelectSearchEngine(preset.id)
                                    searchMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuGridTile(Icons.Default.Add, "New Tab", onNewTab, "menu_new_tab")
                MenuGridTile(Icons.Default.VisibilityOff, "Private Tab", onNewPrivateTab, "menu_private_tab")
                MenuGridTile(
                    Icons.Default.CloudDownload,
                    when {
                        filgerMediaCount > 0 -> "Filger ($filgerMediaCount)"
                        filgerConnected -> "Filger Server"
                        else -> "Connect Filger"
                    },
                    onOpenFilger,
                    "menu_filger",
                )
                MenuGridTile(Icons.Default.Bookmark, "Bookmarks", onOpenBookmarks, "menu_bookmarks")
                MenuGridTile(Icons.Default.History, "History", onOpenHistory, "menu_history")
                MenuGridTile(Icons.Default.Download, "Downloads", onOpenDownloads, "menu_downloads")
                MenuGridTile(Icons.Default.ViewSidebar, "Workspaces", onOpenVerticalTabs, "menu_workspaces")
                MenuGridTile(Icons.Default.Person, "Profiles", onOpenProfiles, "menu_profiles")
                MenuGridTile(Icons.Default.Palette, "Themes", onOpenThemeStudio, "menu_themes")
                MenuGridTile(Icons.Default.WebAsset, "Web Apps", onOpenWebApps, "menu_webapps")
                MenuGridTile(Icons.Default.Apps, "30 Overlays", onOpenOverlays, "menu_overlays")
                MenuGridTile(
                    Icons.Default.Extension,
                    if (activeAddonsCount > 0) "Add-ons ($activeAddonsCount)" else "Add-ons",
                    onOpenPluginsExtensions,
                    "menu_plugins_extensions",
                )
                MenuGridTile(Icons.Default.Shield, "Ad Blocker", onOpenAdBlock, "menu_adblock")
                MenuGridTile(Icons.Default.Settings, "Settings", onOpenSettings, "menu_settings")
                MenuGridTile(Icons.Default.LocalFireDepartment, "Burn Session", onBurnSession, "menu_burn_session")
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.border)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner)),
            ) {
                MenuActionRow(
                    icon = Icons.Default.Splitscreen,
                    label = if (splitScreenEnabled) "Exit Split-Screen View" else "Split-Screen Dual View",
                    onClick = onToggleSplitScreen,
                )
                if (onPage) {
                    MenuActionRow(
                        icon = Icons.Default.CloudDownload,
                        label = "Send Page to Filger Server",
                        onClick = onSendPageToFilger,
                    )
                    MenuActionRow(
                        icon = Icons.Default.Translate,
                        label = if (activeTab?.isTranslated == true) "Page Translation (Active)" else "Translate Page",
                        onClick = onOpenTranslate,
                    )
                    MenuActionRow(
                        icon = Icons.Default.AddToHomeScreen,
                        label = "Install Web App Shortcut",
                        onClick = onInstallWebApp,
                    )
                    MenuActionRow(Icons.Default.MenuBook, "Reader Mode", onOpenReaderMode)
                    MenuActionRow(Icons.Default.FormatListBulleted, "Table of Contents", onOpenToc)
                    MenuActionRow(Icons.Default.FindInPage, "Find in Page", onOpenFindInPage)
                    MenuActionRow(
                        icon = Icons.Default.DesktopWindows,
                        label = if (activeTab?.desktopMode == true) "Desktop Site (On)" else "Desktop Site (Off)",
                        onClick = onToggleDesktopMode,
                    )
                    MenuActionRow(Icons.Default.SaveAlt, "Save Page Offline (.mhtml)", onSaveOffline)
                    MenuActionRow(Icons.Default.QrCode2, "Offline QR Code", onShowQrCode)
                    MenuActionRow(Icons.Default.Share, "Share Clean Link", onShareUrl)
                    MenuActionRow(Icons.Default.ContentCopy, "Copy Clean URL", onCopyUrl)
                    MenuActionRow(Icons.AutoMirrored.Filled.OpenInNew, "Open in External App", onOpenExternal)
                }
                MenuActionRow(
                    icon = Icons.Default.Compress,
                    label = if (compactMode) "Exit Compact Browsing" else "Compact Browsing Mode",
                    onClick = onToggleCompactMode,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun MenuGridTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = MonoTheme.palette
    Column(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
}

@Composable
fun SitePermissionDialog(
    pending: PendingSitePermission,
    onDecision: (allow: Boolean, remember: Boolean) -> Unit,
) {
    val palette = MonoTheme.palette
    var rememberChoice by remember(pending) { mutableStateOf(true) }
    val capText = pending.permissions.joinToString(" & ") {
        when (it) {
            SiteCapability.CAMERA -> "Camera"
            SiteCapability.MICROPHONE -> "Microphone"
            SiteCapability.LOCATION -> "Location"
        }
    }

    AlertDialog(
        onDismissRequest = { onDecision(false, false) },
        containerColor = palette.bgElevated,
        title = { Text("Permission Request", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${pending.host} is requesting access to your $capText.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { rememberChoice = !rememberChoice },
                ) {
                    Checkbox(checked = rememberChoice, onCheckedChange = { rememberChoice = it })
                    Text("Remember decision for this site", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDecision(true, rememberChoice) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Allow") }
        },
        dismissButton = {
            TextButton(onClick = { onDecision(false, rememberChoice) }) { Text("Block", color = palette.textSecondary) }
        },
    )
}

@Composable
fun ExternalRedirectDialog(
    redirect: PendingExternalRedirect,
    onDecision: (allow: Boolean) -> Unit,
) {
    val palette = MonoTheme.palette
    AlertDialog(
        onDismissRequest = { onDecision(false) },
        containerColor = palette.bgElevated,
        title = { Text("External App Redirect Blocked", color = palette.textPrimary) },
        text = {
            Text(
                text = "This site wants to open an external app (${redirect.scheme}://). Allow leaving Mono Browser?",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = { onDecision(true) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Open App") }
        },
        dismissButton = {
            TextButton(onClick = { onDecision(false) }) { Text("Stay in Mono", color = palette.textPrimary) }
        },
    )
}

@Composable
fun QrCodeDialog(
    url: String,
    onDismiss: () -> Unit,
) {
    val palette = MonoTheme.palette
    val qrBitmap = remember(url) { OfflineQrGenerator.generateMonoQrBitmap(url, sizePx = 512) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgElevated,
        title = { Text("Offline QR Code", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR code for $url",
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
                Text(
                    text = url,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = palette.textPrimary) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableOfContentsSheet(
    headings: List<TocHeading>,
    onSelectHeading: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MonoTheme.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSecondary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Page Outline", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
            ) {
                items(headings) { h ->
                    val indent = ((h.level - 1).coerceAtLeast(0) * 14).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectHeading(h.index) }
                            .padding(start = indent, top = 10.dp, bottom = 10.dp),
                    ) {
                        Text(
                            text = h.text,
                            style = if (h.level == 1) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                            color = if (h.level == 1) palette.textPrimary else palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.border)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
