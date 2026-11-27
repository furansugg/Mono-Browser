package com.example.browser.extensions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import com.example.browser.storage.BrowserPreferencesState
import com.example.ui.theme.MonoTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginsAndExtensionsScreen(
    prefs: BrowserPreferencesState,
    onBack: () -> Unit,
    onTogglePlugin: (String, Boolean) -> Unit,
    onToggleExtension: (String, Boolean) -> Unit,
    onUpdateCustomCss: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette
    var selectedKind by remember { mutableStateOf(AddonKind.PLUGIN) }
    var searchQuery by remember { mutableStateOf("") }
    var showCustomCssDialog by remember { mutableStateOf(false) }

    val itemsList = remember(selectedKind, searchQuery) {
        val base = if (selectedKind == AddonKind.PLUGIN) MonoAddonRegistry.PLUGINS else MonoAddonRegistry.EXTENSIONS
        base.filter {
            searchQuery.isBlank() ||
                it.name.contains(searchQuery, true) ||
                it.description.contains(searchQuery, true) ||
                it.category.contains(searchQuery, true)
        }
    }

    Scaffold(
        containerColor = palette.bgPrimary,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Text("Plugins & Extensions", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                }
                Text(
                    text = "${prefs.enabledPluginIds.size + prefs.enabledExtensionIds.size} active",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }

            // Segmented Switcher: 10 Plugins | 10 Extensions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(4.dp),
            ) {
                listOf(
                    AddonKind.PLUGIN to "Mono Plugins (10)",
                    AddonKind.EXTENSION to "Extensions (10)",
                ).forEach { (kind, label) ->
                    val selected = selectedKind == kind
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) palette.accent else palette.bgCard)
                            .clickable { selectedKind = kind }
                            .padding(vertical = 10.dp)
                            .testTag("tab_${kind.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) palette.onAccent else palette.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter plugins & extensions") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgSecondary)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Built-in sandboxed Mono modules. All 20 add-ons are optional, run locally with explicit permissions, and untrusted external .crx/.xpi installs remain blocked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }

                items(itemsList, key = { it.id }) { addon ->
                    val enabled = if (addon.kind == AddonKind.PLUGIN) {
                        addon.id in prefs.enabledPluginIds
                    } else {
                        addon.id in prefs.enabledExtensionIds
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.bgCard)
                            .border(
                                width = if (enabled) 1.3.dp else 1.dp,
                                color = if (enabled) palette.accent.copy(alpha = 0.6f) else palette.border,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Extension,
                                        contentDescription = null,
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(addon.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                }
                                Text(
                                    text = "${addon.category} · v${addon.version}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { next ->
                                    if (addon.kind == AddonKind.PLUGIN) {
                                        onTogglePlugin(addon.id, next)
                                    } else {
                                        onToggleExtension(addon.id, next)
                                    }
                                },
                                modifier = Modifier.testTag("switch_${addon.id}"),
                            )
                        }

                        Text(
                            text = addon.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            addon.permissions.forEach { perm ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.bgElevated)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = perm.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }

                        if (addon.id == "ext_custom_css") {
                            OutlinedButton(
                                onClick = { showCustomCssDialog = true },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                                Text(" Edit CSS Snippet", color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomCssDialog) {
        var cssText by remember { mutableStateOf(prefs.customCssSnippet) }
        AlertDialog(
            onDismissRequest = { showCustomCssDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Custom User CSS", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = cssText,
                    onValueChange = { cssText = it },
                    label = { Text("CSS rules") },
                    minLines = 4,
                    maxLines = 8,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCustomCss(cssText)
                        showCustomCssDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Save CSS")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCssDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }
}
