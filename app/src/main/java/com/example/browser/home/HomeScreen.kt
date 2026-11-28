package com.example.browser.home

import android.graphics.BitmapFactory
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.adblock.AdBlockStatsSnapshot
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.storage.BgImageScaleMode
import com.example.browser.storage.BookmarkEntity
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.BrowserProfileEntity
import com.example.browser.storage.HistoryEntity
import com.example.browser.storage.HomepageBgStyle
import com.example.browser.storage.SearchEnginePreset
import com.example.ui.theme.MonoTheme
import java.io.File

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MonoHomeScreen(
    prefs: BrowserPreferencesState,
    activeProfile: BrowserProfileEntity?,
    isPrivateTab: Boolean,
    adBlockStats: AdBlockStatsSnapshot,
    shortcuts: List<BookmarkEntity>,
    recentHistory: List<HistoryEntity>,
    onNavigateUrl: (String) -> Unit,
    onSelectSearchEngine: (String) -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onRemoveShortcut: (BookmarkEntity) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPrivateTab: () -> Unit,
    onOpenAdBlockDashboard: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    val uiConfig = MonoTheme.uiConfig
    val corner = uiConfig.effectiveCornerDp
    var searchInput by remember { mutableStateOf("") }
    var showAddShortcutDialog by remember { mutableStateOf(false) }
    var searchEngineMenuOpen by remember { mutableStateOf(false) }

    val baseBg = if (isPrivateTab) palette.privateSurface else palette.bgPrimary
    val wallpaperBitmap = remember(prefs.bgImagePath) {
        prefs.bgImagePath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                when (prefs.homepageBgStyle) {
                    HomepageBgStyle.MATTE_GRID -> {
                        val step = 32.dp.toPx()
                        val dotColor = palette.border.copy(alpha = 0.34f)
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
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(prefs.bgGradColor1),
                                    Color(prefs.bgGradColor2),
                                ),
                            )
                        )
                    }

                    HomepageBgStyle.TRI_GRADIENT -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(prefs.bgGradColor1),
                                    Color(prefs.bgGradColor2),
                                    Color(prefs.bgGradColor3),
                                ),
                            )
                        )
                    }

                    HomepageBgStyle.GEOMETRIC_LINES -> {
                        val stroke = 1.dp.toPx()
                        val lineColor = palette.accent.copy(alpha = 0.08f)
                        val spacing = 56.dp.toPx()
                        var offset = -size.height
                        while (offset < size.width + size.height) {
                            drawLine(
                                color = lineColor,
                                start = Offset(offset, 0f),
                                end = Offset(offset + size.height, size.height),
                                strokeWidth = stroke,
                            )
                            offset += spacing
                        }
                        drawCircle(
                            color = lineColor,
                            radius = size.minDimension * 0.42f,
                            center = Offset(size.width * 0.5f, size.height * 0.34f),
                            style = Stroke(width = stroke),
                        )
                    }

                    HomepageBgStyle.MINIMAL_WAVES -> {
                        val waveColor = palette.accent.copy(alpha = 0.07f)
                        for (i in 0..3) {
                            val baseY = size.height * (0.28f + i * 0.16f)
                            val path = Path().apply {
                                moveTo(0f, baseY)
                                cubicTo(
                                    size.width * 0.3f, baseY - 50.dp.toPx(),
                                    size.width * 0.7f, baseY + 50.dp.toPx(),
                                    size.width, baseY - 12.dp.toPx(),
                                )
                                lineTo(size.width, size.height)
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(path = path, color = waveColor)
                        }
                    }

                    HomepageBgStyle.GLASSMORPHISM -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(palette.accent.copy(alpha = 0.16f), Color.Transparent),
                                center = Offset(size.width * 0.2f, size.height * 0.22f),
                                radius = size.minDimension * 0.55f,
                            ),
                            center = Offset(size.width * 0.2f, size.height * 0.22f),
                            radius = size.minDimension * 0.55f,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(palette.textSecondary.copy(alpha = 0.15f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.65f),
                                radius = size.minDimension * 0.5f,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.65f),
                            radius = size.minDimension * 0.5f,
                        )
                    }

                    HomepageBgStyle.PURE_BLACK,
                    HomepageBgStyle.CUSTOM_IMAGE -> Unit
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!isPrivateTab && prefs.homepageBgStyle == HomepageBgStyle.CUSTOM_IMAGE && wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap.asImageBitmap(),
                contentDescription = "Custom homepage wallpaper",
                contentScale = if (prefs.bgImageScaleMode == BgImageScaleMode.COVER) ContentScale.Crop else ContentScale.Fit,
                alignment = BiasAlignment(prefs.bgImageOffsetX, prefs.bgImageOffsetY),
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(prefs.bgOpacity)
                    .then(if (prefs.bgBlurDp > 0.5f) Modifier.blur(prefs.bgBlurDp.dp) else Modifier),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = prefs.bgDimAlpha)),
            )
        } else if (!isPrivateTab && prefs.bgDimAlpha > 0f && prefs.homepageBgStyle in listOf(
                HomepageBgStyle.SUBTLE_HORIZON,
                HomepageBgStyle.TRI_GRADIENT,
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = prefs.bgDimAlpha * 0.45f)),
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = (24f * uiConfig.spacingDensity.scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Profile switcher pill + Theme Studio quick shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val avatarBmp = remember(activeProfile?.avatarImagePath) {
                    activeProfile?.avatarImagePath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenProfiles)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("home_profile_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarBmp != null) {
                            Image(
                                bitmap = avatarBmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = activeProfile?.avatarSymbol?.ifBlank { "M" } ?: "M",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.onAccent,
                            )
                        }
                    }
                    Text(
                        text = activeProfile?.name ?: "Default Profile",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenThemeStudio)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("home_theme_studio_chip"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Theme Studio",
                            tint = MonoTheme.iconTint(),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Themes",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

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

            Spacer(Modifier.height(14.dp))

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
                    tint = MonoTheme.iconTint(),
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

            Spacer(Modifier.height(22.dp))

            // Centered Search Bar with 1-tap Search Engine Switcher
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
                trailingIcon = {
                    Box {
                        Row(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.bgElevated)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .clickable { searchEngineMenuOpen = true }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("home_search_engine_switcher"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = prefs.activeSearchEngine.displayName.substringBefore(" "),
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
                            expanded = searchEngineMenuOpen,
                            onDismissRequest = { searchEngineMenuOpen = false },
                        ) {
                            SearchEnginePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(preset.displayName, color = palette.textPrimary)
                                            if (prefs.searchEngineId == preset.id) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSelectSearchEngine(preset.id)
                                        searchEngineMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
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
                shape = RoundedCornerShape(corner),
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

            Spacer(Modifier.height(26.dp))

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
                            .clip(RoundedCornerShape(corner))
                            .background(palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(corner))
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
                        .clip(RoundedCornerShape(corner))
                        .background(palette.bgSecondary)
                        .border(1.dp, palette.border, RoundedCornerShape(corner))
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
                Spacer(Modifier.height(26.dp))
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
                        .clip(RoundedCornerShape(corner))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(corner)),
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
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(corner))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(corner))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MonoTheme.iconTint(isPrimary = false),
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
        )
    }
}
