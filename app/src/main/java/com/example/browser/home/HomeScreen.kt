package com.example.browser.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.adblock.AdBlockStatsSnapshot
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.storage.BookmarkEntity
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.HistoryEntity
import com.example.browser.storage.HomepageBgStyle
import com.example.ui.theme.MonoTheme

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MonoHomeScreen(
    prefs: BrowserPreferencesState,
    isPrivateTab: Boolean,
    adBlockStats: AdBlockStatsSnapshot,
    shortcuts: List<BookmarkEntity>,
    recentHistory: List<HistoryEntity>,
    onNavigateUrl: (String) -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onRemoveShortcut: (BookmarkEntity) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPrivateTab: () -> Unit,
    onOpenAdBlockDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    var searchInput by remember { mutableStateOf("") }
    var showAddShortcutDialog by remember { mutableStateOf(false) }

    val baseBg = if (isPrivateTab) palette.privateSurface else palette.bgPrimary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                when (prefs.homepageBgStyle) {
                    HomepageBgStyle.MATTE_GRID -> {
                        val step = 32.dp.toPx()
                        val dotColor = palette.border.copy(alpha = 0.32f)
                        var x = step
                        while (x < size.width) {
                            var y = step
                            while (y < size.height) {
                                drawCircle(color = dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    }

                    HomepageBgStyle.SUBTLE_HORIZON -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.bgElevated.copy(alpha = 0.55f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width / 2f, size.height * 0.25f),
                                radius = size.maxDimension * 0.6f,
                            )
                        )
                    }

                    HomepageBgStyle.PURE_BLACK -> Unit
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))

            // Brand header
            Image(
                painter = painterResource(id = R.drawable.ic_mono_mark),
                contentDescription = "Mono Browser logo",
                modifier = Modifier.size(52.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (isPrivateTab) "Private Browsing" else "Mono Browser",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isPrivateTab) "History, cookies, and site cache are discarded on close." else "Browse without the clutter.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )

            Spacer(Modifier.height(16.dp))

            // Privacy Shield Status Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenAdBlockDashboard)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("home_privacy_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (prefs.adBlockMasterEnabled) {
                        "Shield Active · ${adBlockStats.totalBlocked} blocked"
                    } else {
                        "Shield Paused · Tap to configure"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
            }

            Spacer(Modifier.height(24.dp))

            // Centered Search Bar
            OutlinedTextField(
                value = searchInput,
                onValueChange = { searchInput = it },
                placeholder = {
                    Text(
                        text = "Search with ${prefs.activeSearchEngine.displayName} or enter URL",
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (searchInput.isNotBlank()) {
                            val target = searchInput
                            searchInput = ""
                            onNavigateUrl(target)
                        }
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input"),
            )

            Spacer(Modifier.height(16.dp))

            // Quick utility chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeQuickChip(
                    icon = Icons.Default.Bookmark,
                    label = "Bookmarks",
                    onClick = onOpenBookmarks,
                    testTag = "home_bookmarks_chip",
                )
                HomeQuickChip(
                    icon = Icons.Default.History,
                    label = "History",
                    onClick = onOpenHistory,
                    testTag = "home_history_chip",
                )
                HomeQuickChip(
                    icon = Icons.Default.Download,
                    label = "Downloads",
                    onClick = onOpenDownloads,
                    testTag = "home_downloads_chip",
                )
                if (!isPrivateTab) {
                    HomeQuickChip(
                        icon = Icons.Default.VisibilityOff,
                        label = "Private Tab",
                        onClick = onOpenPrivateTab,
                        testTag = "home_private_tab_chip",
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Homepage Shortcuts Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Shortcuts",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textSecondary,
                )
                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showAddShortcutDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("add_shortcut_button"),
                )
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                shortcuts.forEach { shortcut ->
                    val monogram = shortcut.title.firstOrNull()?.uppercase() ?: "M"
                    Column(
                        modifier = Modifier
                            .width(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onNavigateUrl(shortcut.url) },
                                onLongClick = { onRemoveShortcut(shortcut) },
                            )
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.bgElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = monogram,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = shortcut.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Add Shortcut tile
                Column(
                    modifier = Modifier
                        .width(82.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgSecondary)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .clickable { showAddShortcutDialog = true }
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.bgCard),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add shortcut",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }

            if (prefs.showRecentlyVisitedOnHome && !isPrivateTab && recentHistory.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Recently Visited",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textSecondary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp)),
                ) {
                    recentHistory.take(5).forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateUrl(item.url) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.bgElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = item.title.firstOrNull()?.uppercase() ?: "W",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = BrowserUrlUtils.formatDisplayUrl(item.url),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (idx < recentHistory.take(5).lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.5.dp)
                                    .background(palette.border)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddShortcutDialog) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddShortcutDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Add Homepage Shortcut", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Name") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL (e.g. wikipedia.org)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (url.isNotBlank()) {
                            onAddShortcut(title, url)
                            showAddShortcutDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddShortcutDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun HomeQuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
        )
    }
}
