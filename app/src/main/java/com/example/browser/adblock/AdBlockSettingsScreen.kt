package com.example.browser.adblock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.CustomFilterRuleEntity
import com.example.browser.storage.FilterSubscriptionEntity
import com.example.browser.storage.SitePermissionEntity
import com.example.ui.theme.MonoTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun AdBlockSettingsScreen(
    prefs: BrowserPreferencesState,
    stats: AdBlockStatsSnapshot,
    currentSiteHost: String,
    currentSiteAdBlockEnabled: Boolean,
    subscriptions: List<FilterSubscriptionEntity>,
    customRules: List<CustomFilterRuleEntity>,
    allowlistedSites: List<SitePermissionEntity>,
    isUpdatingFilters: Boolean,
    onBack: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onToggleTrackers: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onToggleCurrentSite: (String) -> Unit,
    onRemoveAllowlistSite: (String) -> Unit,
    onToggleSubscription: (FilterSubscriptionEntity, Boolean) -> Unit,
    onUpdateFiltersNow: () -> Unit,
    onAddSubscription: (name: String, url: String) -> Unit,
    onDeleteCustomSubscription: (String) -> Unit,
    onAddCustomRule: (String) -> Unit,
    onToggleCustomRule: (CustomFilterRuleEntity, Boolean) -> Unit,
    onDeleteCustomRule: (Long) -> Unit,
    onRestoreDefaults: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette
    var showAddSubDialog by remember { mutableStateOf(false) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    val lastUpdatedLabel = if (stats.lastFilterUpdateAt > 0L) {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(stats.lastFilterUpdateAt))
    } else {
        "Built-in snapshot"
    }

    Scaffold(
        containerColor = palette.bgPrimary,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                        }
                        Text("Ad Blocking", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                    }
                    IconButton(
                        onClick = onUpdateFiltersNow,
                        enabled = !isUpdatingFilters,
                        modifier = Modifier.testTag("update_filters_button"),
                    ) {
                        if (isUpdatingFilters) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.textPrimary)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Update filter lists", tint = palette.textPrimary)
                        }
                    }
                }
            }

            // Local Statistics Cards
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = palette.textPrimary)
                        Text("Local Blocking Statistics", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatMetricBox("Ads Blocked", stats.adsBlocked.toString(), Modifier.weight(1f))
                        StatMetricBox("Trackers", stats.trackersBlocked.toString(), Modifier.weight(1f))
                        StatMetricBox("Total", stats.totalBlocked.toString(), Modifier.weight(1f))
                    }
                    Text(
                        text = "${stats.activeNetworkRuleCount} network rules · ${stats.activeCosmeticRuleCount} cosmetic rules · Last update: $lastUpdatedLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }

            // Core Switches
            item {
                Text("Protection Controls", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp)),
                ) {
                    AdBlockSwitchRow(
                        title = "Master Ad Blocking",
                        subtitle = "Block third-party ad networks, pop-up ads, and malvertising",
                        checked = prefs.adBlockMasterEnabled,
                        onCheckedChange = onToggleMaster,
                        testTag = "switch_adblock_master",
                    )
                    AdBlockSwitchRow(
                        title = "Tracker Protection",
                        subtitle = "Block analytics scripts, tracking pixels, and cross-site beacons",
                        checked = prefs.trackerProtectionEnabled,
                        onCheckedChange = onToggleTrackers,
                        testTag = "switch_tracker_protection",
                    )
                    AdBlockSwitchRow(
                        title = "Cosmetic Filtering",
                        subtitle = "Hide empty ad containers and sponsored placeholders in DOM",
                        checked = prefs.cosmeticFilteringEnabled,
                        onCheckedChange = onToggleCosmetic,
                        testTag = "switch_cosmetic_filtering",
                    )
                }
            }

            // Current Website Control
            if (currentSiteHost.isNotBlank()) {
                item {
                    Text("Current Website", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    AdBlockSwitchRow(
                        title = currentSiteHost,
                        subtitle = if (currentSiteAdBlockEnabled) "Blocking enabled on this site" else "Allowlisted (blocking paused)",
                        checked = currentSiteAdBlockEnabled,
                        onCheckedChange = { onToggleCurrentSite(currentSiteHost) },
                        testTag = "switch_current_site_adblock",
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp)),
                    )
                }
            }

            // Filter Subscriptions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Filter Lists", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
                    TextButton(onClick = { showAddSubDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Subscription", color = palette.textPrimary)
                    }
                }
            }

            items(subscriptions, key = { it.id }) { sub ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sub.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(
                            text = "${sub.ruleCount} rules · ${sub.url}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!sub.isBuiltIn) {
                        IconButton(onClick = { onDeleteCustomSubscription(sub.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete subscription", tint = palette.textSecondary)
                        }
                    }
                    Switch(
                        checked = sub.isEnabled,
                        onCheckedChange = { onToggleSubscription(sub, it) },
                    )
                }
            }

            // Custom Rules
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Custom Block Rules", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
                    TextButton(onClick = { showAddRuleDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Rule", color = palette.textPrimary)
                    }
                }
            }

            if (customRules.isEmpty()) {
                item {
                    Text(
                        text = "No custom rules added. Supports EasyList syntax like ||ads.example.com^ or @@||trusted.org^.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            } else {
                items(customRules, key = { it.id }) { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = rule.ruleText,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = rule.isEnabled, onCheckedChange = { onToggleCustomRule(rule, it) })
                        IconButton(onClick = { onDeleteCustomRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = palette.textSecondary)
                        }
                    }
                }
            }

            // Website Allowlist
            item {
                Text("Website Allowlist", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
            }

            if (allowlistedSites.isEmpty()) {
                item {
                    Text(
                        text = "No websites allowlisted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            } else {
                items(allowlistedSites, key = { it.host }) { site ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(site.host, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        IconButton(onClick = { onRemoveAllowlistSite(site.host) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Re-enable blocking", tint = palette.textSecondary)
                        }
                    }
                }
            }

            // Restore Defaults + Honest Limitations
            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showRestoreConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, tint = palette.textPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Restore Default Filters", color = palette.textPrimary)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Note: First-party server-inserted ads or site-embedded promotions may not be blockable without breaking content. Mono Browser does not bypass DRM or paywalls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showAddSubDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Add Filter Subscription", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("List Name") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("https://... filter list URL") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (url.isNotBlank()) {
                            onAddSubscription(name, url)
                            showAddSubDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Subscribe")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showAddRuleDialog) {
        var rule by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Add Custom Rule", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = rule,
                    onValueChange = { rule = it },
                    label = { Text("e.g. ||tracker.example.com^") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rule.isNotBlank()) {
                            onAddCustomRule(rule)
                            showAddRuleDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRuleDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            containerColor = palette.bgElevated,
            title = { Text("Restore Default Filters?", color = palette.textPrimary) },
            text = { Text("Custom subscriptions and custom rules will be removed and built-in lists reset.", color = palette.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreDefaults()
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }
}

@Composable
private fun StatMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = MonoTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgSecondary)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(10.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
}

@Composable
private fun AdBlockSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
