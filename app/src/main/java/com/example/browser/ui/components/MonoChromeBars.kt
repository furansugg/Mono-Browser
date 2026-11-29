package com.example.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.storage.ToolbarActionItem
import com.example.browser.storage.WorkspaceEntity
import com.example.browser.tabs.BrowserTab
import com.example.browser.ui.OmniboxSuggestion
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.ToolbarAppearance

/**
 * Unified ultra-slim top bar (~40dp): displays tabs or active site pill without wasting space
 * on permanent URL + Shield bloat. Tapping the active tab/site pill expands [MonoAddressBar]
 * containing the full URL editor, Shield counter/sheet trigger, and page actions.
 */
@Composable
fun MonoCompactTopTabBar(
    tabs: List<BrowserTab>,
    activeTab: BrowserTab?,
    activeTabId: String?,
    showHorizontalTabs: Boolean,
    addressBarExpanded: Boolean,
    showPerfHud: Boolean,
    blockedCountOnTab: Long,
    onSelectTab: (String) -> Unit,
    onToggleAddressBar: () -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onOpenVerticalTabs: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    val uiConfig = MonoTheme.uiConfig
    val barBg = when (uiConfig.toolbarAppearance) {
        ToolbarAppearance.TRANSLUCENT -> palette.bgSecondary.copy(alpha = 0.85f)
        ToolbarAppearance.FLOATING_PILL -> palette.bgPrimary
        ToolbarAppearance.SOLID -> palette.bgSecondary
    }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum > 100f) onSwipeTab(-1)
                        else if (dragAccum < -100f) onSwipeTab(1)
                        dragAccum = 0f
                    },
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (onOpenVerticalTabs != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenVerticalTabs)
                        .testTag("vertical_tabs_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open vertical tabs drawer",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (showHorizontalTabs) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val isActive = tab.id == activeTabId
                        val label = when {
                            tab.isHomepage -> if (tab.isPrivate) "Private" else "Mono Home"
                            tab.title.isNotBlank() && tab.title != tab.url -> tab.title
                            else -> BrowserUrlUtils.formatDisplayUrl(tab.url).ifBlank { "Tab" }
                        }
                        Row(
                            modifier = Modifier
                                .widthIn(min = 96.dp, max = 186.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isActive) palette.bgElevated else palette.bgCard)
                                .border(
                                    width = if (isActive) 1.2.dp else 0.8.dp,
                                    color = if (isActive && addressBarExpanded) {
                                        palette.accent
                                    } else if (isActive) {
                                        palette.accent.copy(alpha = 0.55f)
                                    } else {
                                        palette.border
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                )
                                .clickable {
                                    if (isActive) onToggleAddressBar() else onSelectTab(tab.id)
                                }
                                .padding(horizontal = 8.dp)
                                .testTag(if (isActive) "active_tab_pill" else "tab_pill_${tab.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            when {
                                tab.isPrivate -> Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "Private tab",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(12.dp),
                                )
                                tab.isPinned -> Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Pinned",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(11.dp),
                                )
                                tab.favicon != null -> Image(
                                    bitmap = tab.favicon.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape),
                                )
                                isActive && !tab.isHomepage -> Icon(
                                    imageVector = if (tab.isSecureHttps) Icons.Default.Lock else Icons.Outlined.LockOpen,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(11.dp),
                                )
                            }

                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                color = if (isActive) palette.textPrimary else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )

                            if (isActive) {
                                Icon(
                                    imageVector = if (addressBarExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.Search,
                                    contentDescription = "Toggle URL and Shield",
                                    tint = if (addressBarExpanded) palette.accent else palette.textSecondary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close ${tab.title}",
                                tint = palette.textSecondary,
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { onCloseTab(tab.id) },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                        .clickable(onClick = onNewTab)
                        .testTag("top_new_tab_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Tab",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                // Single compact active site pill when horizontal tabs are off (Drawer / Overview / Wide Rail)
                val siteLabel = when {
                    activeTab == null || activeTab.isHomepage -> "Search, URL, or >command"
                    else -> BrowserUrlUtils.formatDisplayUrl(activeTab.url).ifBlank { activeTab.title }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (activeTab?.isPrivate == true) palette.privateSurface else palette.bgCard)
                        .border(
                            width = if (addressBarExpanded) 1.2.dp else 0.8.dp,
                            color = if (addressBarExpanded) palette.accent else palette.border,
                            shape = RoundedCornerShape(9.dp),
                        )
                        .clickable(onClick = onToggleAddressBar)
                        .padding(horizontal = 10.dp)
                        .testTag("active_tab_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = when {
                            activeTab?.isPrivate == true -> Icons.Default.VisibilityOff
                            activeTab != null && !activeTab.isHomepage && activeTab.isSecureHttps -> Icons.Default.Lock
                            activeTab != null && !activeTab.isHomepage -> Icons.Outlined.LockOpen
                            else -> Icons.Default.Search
                        },
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = siteLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = if (activeTab?.isHomepage == true) palette.textSecondary else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (addressBarExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand URL and Shield controls",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        if (showPerfHud && activeTab != null && !activeTab.isHomepage && !activeTab.isLoading && activeTab.loadDurationMs > 0L) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgPrimary)
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${activeTab.loadDurationMs}ms · ${activeTab.requestCount} req",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
                Text(
                    text = "Blocked: $blockedCountOnTab",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
        }

        if (activeTab?.isLoading == true) {
            LinearProgressIndicator(
                progress = { (activeTab.progress.coerceIn(5, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = palette.accent,
                trackColor = palette.border,
            )
        } else {
            HorizontalDivider(thickness = 0.5.dp, color = palette.border)
        }
    }
}

@Composable
fun MonoAddressBar(
    activeTab: BrowserTab?,
    blockedCountOnTab: Long,
    adBlockActiveForSite: Boolean,
    isBookmarked: Boolean,
    compactMode: Boolean,
    showPerfHud: Boolean,
    suggestions: List<OmniboxSuggestion>,
    onQueryChange: (String) -> Unit,
    onSubmitInput: (String) -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShieldClick: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onOpenReaderMode: () -> Unit,
    onOpenTranslate: () -> Unit = {},
    onOpenVerticalTabs: (() -> Unit)? = null,
    onCollapse: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    val uiConfig = MonoTheme.uiConfig
    val corner = uiConfig.effectiveCornerDp
    val barBg = when (uiConfig.toolbarAppearance) {
        ToolbarAppearance.TRANSLUCENT -> palette.bgSecondary.copy(alpha = 0.85f)
        ToolbarAppearance.FLOATING_PILL -> palette.bgPrimary
        ToolbarAppearance.SOLID -> palette.bgSecondary
    }
    val focusManager = LocalFocusManager.current
    val tabUrl = activeTab?.url.orEmpty()
    var isEditing by remember { mutableStateOf(false) }
    var textValue by remember(tabUrl, activeTab?.id) {
        mutableStateOf(tabUrl)
    }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg)
            .pointerInput(isEditing) {
                if (!isEditing) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                        onDragEnd = {
                            if (dragAccum > 110f) onSwipeTab(-1)
                            else if (dragAccum < -110f) onSwipeTab(1)
                            dragAccum = 0f
                        },
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onOpenVerticalTabs != null && !compactMode) {
                IconButton(
                    onClick = onOpenVerticalTabs,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("vertical_tabs_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open vertical tabs drawer",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Shield status pill (now inside expandable inspector bar instead of always consuming top bar width)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                    .clickable(onClick = onShieldClick)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .testTag("privacy_shield_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (adBlockActiveForSite) Icons.Filled.Shield else Icons.Outlined.Shield,
                    contentDescription = "Privacy and Ad Block status",
                    tint = if (adBlockActiveForSite) MonoTheme.iconTint() else palette.textSecondary,
                    modifier = Modifier.size(15.dp),
                )
                if (blockedCountOnTab > 0) {
                    Text(
                        text = blockedCountOnTab.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                    )
                }
            }

            val fieldCorner = if (uiConfig.toolbarAppearance == ToolbarAppearance.FLOATING_PILL) 22.dp else corner
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(fieldCorner))
                    .background(
                        if (activeTab?.isPrivate == true) palette.privateSurface else palette.bgCard
                    )
                    .border(1.dp, palette.border, RoundedCornerShape(fieldCorner))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (activeTab?.isPrivate == true) {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = "Private Tab",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                } else if (tabUrl.isNotBlank() && !isEditing) {
                    Icon(
                        imageVector = if (activeTab?.isSecureHttps == true) Icons.Default.Lock else Icons.Outlined.LockOpen,
                        contentDescription = if (activeTab?.isSecureHttps == true) "HTTPS Secure" else "Unencrypted HTTP",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                } else {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val displayOrEditText = if (isEditing) {
                        textValue
                    } else if (tabUrl.isBlank()) {
                        ""
                    } else {
                        BrowserUrlUtils.formatDisplayUrl(tabUrl)
                    }

                    BasicTextField(
                        value = displayOrEditText,
                        onValueChange = { updated ->
                            textValue = updated
                            onQueryChange(updated)
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.textPrimary,
                            fontFamily = if (isEditing || tabUrl.isNotBlank()) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                onSubmitInput(textValue)
                                isEditing = false
                                focusManager.clearFocus()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_bar_input")
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused && !isEditing) {
                                    textValue = tabUrl
                                    isEditing = true
                                } else if (!focusState.isFocused && isEditing) {
                                    isEditing = false
                                    onQueryChange("")
                                }
                            },
                    )
                    if (displayOrEditText.isEmpty()) {
                        Text(
                            text = if (activeTab?.isPrivate == true) "Search privately or >command" else "Search, URL, or >command",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (isEditing && textValue.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            textValue = ""
                            onQueryChange("")
                        },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear address",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                } else if (tabUrl.isNotBlank()) {
                    if (activeTab?.isTranslated == true || activeTab?.isTranslating == true) {
                        IconButton(
                            onClick = onOpenTranslate,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("address_translate_indicator"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Page Translation",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    if (activeTab?.articleDetected == true) {
                        IconButton(
                            onClick = onOpenReaderMode,
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "Article detected — open Reader Mode",
                                tint = MonoTheme.iconTint(),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("bookmark_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark page",
                            tint = if (isBookmarked) MonoTheme.iconTint() else palette.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = onReloadOrStop,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("reload_stop_button"),
                    ) {
                        Icon(
                            imageVector = if (activeTab?.isLoading == true) Icons.Default.Close else Icons.Default.Refresh,
                            contentDescription = if (activeTab?.isLoading == true) "Stop loading" else "Reload page",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (onCollapse != null) {
                IconButton(
                    onClick = {
                        isEditing = false
                        focusManager.clearFocus()
                        onCollapse()
                    },
                    modifier = Modifier.size(34.dp).testTag("collapse_address_bar_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Hide address bar",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (showPerfHud && activeTab != null && !activeTab.isHomepage && !activeTab.isLoading && activeTab.loadDurationMs > 0L) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgPrimary)
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Load: ${activeTab.loadDurationMs} ms · Requests: ${activeTab.requestCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
                Text(
                    text = "Blocked: $blockedCountOnTab",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = palette.border)

        AnimatedVisibility(visible = isEditing && suggestions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgElevated)
            ) {
                suggestions.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isEditing = false
                                focusManager.clearFocus()
                                onSubmitInput(item.url)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = when {
                                item.commandId != null -> Icons.Default.Terminal
                                item.isBookmark -> Icons.Filled.Bookmark
                                else -> Icons.Default.Search
                            },
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.border)
                }
            }
        }
    }
}

@Composable
fun MonoBottomToolbar(
    toolbarOrder: List<ToolbarActionItem>,
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    compactMode: Boolean,
    showTabControls: Boolean,
    overlayActive: Boolean,
    onHome: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onNewTab: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenOverlays: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    val uiConfig = MonoTheme.uiConfig
    val barBg = when (uiConfig.toolbarAppearance) {
        ToolbarAppearance.TRANSLUCENT -> palette.bgSecondary.copy(alpha = 0.85f)
        ToolbarAppearance.FLOATING_PILL -> palette.bgCard
        ToolbarAppearance.SOLID -> palette.bgSecondary
    }
    val itemsToDisplay = remember(compactMode, showTabControls, toolbarOrder) {
        if (compactMode) {
            listOfNotNull(
                ToolbarActionItem.BACK,
                ToolbarActionItem.OVERLAYS,
                if (showTabControls) ToolbarActionItem.TABS else null,
                ToolbarActionItem.MENU,
            )
        } else {
            val filtered = toolbarOrder.filter { action ->
                showTabControls || (action != ToolbarActionItem.NEW_TAB && action != ToolbarActionItem.TABS)
            }
            if (ToolbarActionItem.OVERLAYS in filtered) {
                filtered
            } else {
                filtered + ToolbarActionItem.OVERLAYS
            }
        }
    }
    var verticalDrag by remember { mutableFloatStateOf(0f) }

    val pillShape = if (uiConfig.toolbarAppearance == ToolbarAppearance.FLOATING_PILL) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    } else {
        RoundedCornerShape(0.dp)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDrag = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDrag += dragAmount },
                    onDragEnd = {
                        if (verticalDrag < -75f) onOpenTabs()
                        verticalDrag = 0f
                    },
                )
            },
        color = barBg,
        shape = pillShape,
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                itemsToDisplay.forEach { action ->
                    when (action) {
                        ToolbarActionItem.HOME -> IconButton(
                            onClick = onHome,
                            modifier = Modifier.testTag("toolbar_home"),
                        ) {
                            Icon(Icons.Default.Home, contentDescription = "Home", tint = MonoTheme.iconTint(), modifier = Modifier.size(20.dp))
                        }

                        ToolbarActionItem.BACK -> IconButton(
                            onClick = onBack,
                            enabled = canGoBack,
                            modifier = Modifier.testTag("toolbar_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = if (canGoBack) MonoTheme.iconTint() else palette.textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        ToolbarActionItem.FORWARD -> IconButton(
                            onClick = onForward,
                            enabled = canGoForward,
                            modifier = Modifier.testTag("toolbar_forward"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward",
                                tint = if (canGoForward) MonoTheme.iconTint() else palette.textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        ToolbarActionItem.OVERLAYS -> IconButton(
                            onClick = onOpenOverlays,
                            modifier = Modifier.testTag("toolbar_overlays"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Apps,
                                contentDescription = "30 Browser Overlays",
                                tint = if (overlayActive) palette.accent else MonoTheme.iconTint(),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        ToolbarActionItem.NEW_TAB -> IconButton(
                            onClick = onNewTab,
                            modifier = Modifier.testTag("toolbar_new_tab"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "New Tab", tint = MonoTheme.iconTint(), modifier = Modifier.size(20.dp))
                        }

                        ToolbarActionItem.TABS -> IconButton(
                            onClick = onOpenTabs,
                            modifier = Modifier.testTag("toolbar_tabs"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .border(1.5.dp, MonoTheme.iconTint(), RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tabCount.coerceAtMost(99).toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = MonoTheme.iconTint(),
                                )
                            }
                        }

                        ToolbarActionItem.MENU -> IconButton(
                            onClick = onOpenMenu,
                            modifier = Modifier.testTag("toolbar_menu"),
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Browser Menu", tint = MonoTheme.iconTint(), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonoHiddenChromeRestorePill(
    overlayActive: Boolean,
    onShowBars: () -> Unit,
    onOpenOverlays: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.bgElevated.copy(alpha = 0.90f),
        shadowElevation = 6.dp,
        modifier = modifier
            .border(1.dp, palette.border, RoundedCornerShape(22.dp))
            .testTag("restore_chrome_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            IconButton(onClick = onShowBars, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Show browser controls",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onOpenOverlays, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = "Open Overlays",
                    tint = if (overlayActive) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
fun MonoFindInPageBar(
    activeMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = MonoTheme.palette
    var query by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bgElevated)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        BasicTextField(
            value = query,
            onValueChange = {
                query = it
                onQueryChange(it)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
                .weight(1f)
                .testTag("find_in_page_input"),
        )
        Text(
            text = if (query.isEmpty()) "" else "$activeMatch/$totalMatches",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
        )
        IconButton(onClick = onFindPrev, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous match", tint = palette.textPrimary)
        }
        IconButton(onClick = onFindNext, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next match", tint = palette.textPrimary)
        }
        IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close find in page", tint = palette.textPrimary)
        }
    }
}

@Composable
fun MonoVerticalTabRail(
    workspaces: List<WorkspaceEntity>,
    activeWorkspaceId: String,
    tabs: List<BrowserTab>,
    activeTabId: String?,
    onSelectWorkspace: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    val workspaceTabs = tabs.filter { it.workspaceId == activeWorkspaceId }

    Column(
        modifier = modifier
            .width(240.dp)
            .fillMaxHeight()
            .background(palette.bgSecondary)
            .border(0.5.dp, palette.border)
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mono_mark),
                    contentDescription = "Mono Browser",
                    modifier = Modifier.size(22.dp),
                )
                Text("Workspaces", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            }
            IconButton(onClick = onNewTab, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Add, contentDescription = "New Tab", tint = palette.textPrimary)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            workspaces.forEach { ws ->
                val selected = ws.id == activeWorkspaceId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else palette.bgCard)
                        .clickable { onSelectWorkspace(ws.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = ws.name,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = if (selected) palette.onAccent else palette.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.5.dp, color = palette.border)
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(workspaceTabs, key = { it.id }) { tab ->
                val active = tab.id == activeTabId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.bgElevated else palette.bgCard)
                        .border(
                            1.dp,
                            if (active) palette.accent.copy(alpha = 0.5f) else palette.border,
                            RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectTab(tab.id) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (tab.isPrivate) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = "Private", tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                    } else if (tab.isPinned) {
                        Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tab.title.ifBlank { "Mono Home" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (tab.groupName != null) {
                            Text(tab.groupName, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close tab",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onCloseTab(tab.id) },
                    )
                }
            }
        }
    }
}
