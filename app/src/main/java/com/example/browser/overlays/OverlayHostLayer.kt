package com.example.browser.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.browser.extensions.TocHeading
import com.example.browser.tabs.BrowserTab
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoTheme
import java.util.Locale
import kotlin.math.roundToInt

data class OverlayHostCallbacks(
    val onHighlightPageSelection: () -> Unit,
    val onAddAndPaintHighlight: (urlKey: String, text: String) -> Unit,
    val onDeleteAndRepaintHighlight: (id: String, urlKey: String) -> Unit,
    val onScrollToHighlight: (text: String) -> Unit,
    val onToggleBookmark: () -> Unit,
    val onOpenBookmarksPage: () -> Unit,
    val onScanPageLinks: () -> Unit,
    val onOpenUrlInNewTab: (String) -> Unit,
    val onRefreshPageOutline: () -> Unit,
    val onJumpToOutlineHeading: (Int) -> Unit,
    val onSetFontScalePercent: (Int) -> Unit,
    val onTogglePageDark: (Boolean) -> Unit,
    val onUpdateReadingRuler: (active: Boolean, topPct: Int, heightPx: Int) -> Unit,
    val onRefreshWordCount: () -> Unit,
    val onPinPageSelectionOrSummary: (title: String, url: String) -> Unit,
    val onCreateNewTab: () -> Unit,
    val onOpenTabOverview: () -> Unit,
    val onCopyText: (String) -> Unit,
    val onPasteFromSystemClipboard: () -> Unit,
    val onToggleColorPickerArmed: (Boolean) -> Unit,
    val onPollColorPicker: () -> Unit,
    val onScrollPage: (String) -> Unit,
    val onSetPageZoomPercent: (Int) -> Unit,
    val onClearCacheAndReload: () -> Unit,
    val onToggleExternalLinkWarning: (Boolean) -> Unit,
    val onExecuteShortcutAction: (ShortcutActionType) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OverlayHubSheet(
    state: OverlayRuntimeState,
    onSelectTool: (OverlayToolId) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MonoTheme.palette
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<OverlayCategory?>(null) }

    val filtered = remember(search, selectedCategory) {
        OverlayToolId.entries.filter { tool ->
            (selectedCategory == null || tool.category == selectedCategory) &&
                (search.isBlank() ||
                    tool.title.contains(search, ignoreCase = true) ||
                    tool.subtitle.contains(search, ignoreCase = true) ||
                    tool.number.toString() == search.trim())
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSecondary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("30 Browser Overlays", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text("Offline floating browser tools · Zero bloat", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                if (state.activeTool != null) {
                    Text(
                        text = "Active: #${state.activeTool.number}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search 30 overlays (e.g. Pomodoro, QR, Color, Ruler)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("overlay_hub_search"),
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val allSelected = selectedCategory == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (allSelected) palette.accent else palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                        .clickable { selectedCategory = null }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("All (30)", style = MaterialTheme.typography.labelMedium, color = if (allSelected) palette.onAccent else palette.textPrimary)
                }
                OverlayCategory.entries.forEach { cat ->
                    val sel = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sel) palette.accent else palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("${cat.emoji} ${cat.label}", style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverlayCategory.entries.forEach { cat ->
                    val catTools = filtered.filter { it.category == cat }
                    if (catTools.isNotEmpty()) {
                        Text(
                            text = "${cat.emoji} ${cat.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            catTools.forEach { tool ->
                                val isCurrent = state.activeTool == tool
                                Column(
                                    modifier = Modifier
                                        .widthIn(min = 148.dp, max = 180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isCurrent) palette.bgElevated else palette.bgCard)
                                        .border(
                                            width = if (isCurrent) 1.5.dp else 1.dp,
                                            color = if (isCurrent) palette.accent else palette.border,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable { onSelectTool(tool) }
                                        .padding(10.dp)
                                        .testTag("overlay_tool_${tool.number}"),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = "#${tool.number} ${tool.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tool.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
fun FloatingOverlayLayer(
    state: OverlayRuntimeState,
    activeTab: BrowserTab?,
    allTabs: List<BrowserTab>,
    workspaceTabs: List<BrowserTab>,
    isBookmarked: Boolean,
    isShortcut: Boolean,
    tocHeadings: List<TocHeading>,
    pageLinks: List<PageLinkCandidate>,
    store: OverlayStore,
    callbacks: OverlayHostCallbacks,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }

        // Passive banners (Distraction Reminder #17 & Quick Alarm #19)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.activeDistractionAlertHost?.let { host ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgElevated,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth().border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Focus check: $host is on your distraction list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { store.dismissDistractionAlert() }) { Text("OK") }
                    }
                }
            }

            state.firedAlarmBanner?.let { alarm ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Reminder: ${alarm.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onAccent,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { store.dismissFiredAlarm() }) {
                            Text("Dismiss", color = palette.onAccent)
                        }
                    }
                }
            }
        }

        val activeTool = state.activeTool ?: return@BoxWithConstraints
        var offsetX by remember(activeTool) { mutableFloatStateOf(with(density) { 16.dp.toPx() }) }
        var offsetY by remember(activeTool) { mutableFloatStateOf(with(density) { 64.dp.toPx() }) }

        if (state.minimized) {
            val pillLabel = when (activeTool) {
                OverlayToolId.POMODORO_TIMER -> {
                    val m = state.pomodoroRemainingSec / 60
                    val s = state.pomodoroRemainingSec % 60
                    "🍅 ${String.format(Locale.US, "%02d:%02d", m, s)}"
                }
                OverlayToolId.COUNTDOWN -> {
                    val m = state.countdownRemainingSec / 60
                    val s = state.countdownRemainingSec % 60
                    "⏳ ${String.format(Locale.US, "%02d:%02d", m, s)}"
                }
                OverlayToolId.STOPWATCH -> {
                    val s = (state.stopwatchElapsedMs / 1000L) % 60
                    val m = (state.stopwatchElapsedMs / 60000L)
                    "⏱ ${String.format(Locale.US, "%02d:%02d", m, s)}"
                }
                else -> "#${activeTool.number} ${activeTool.title}"
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgElevated,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            offsetX.roundToInt().coerceIn(0, (maxWpx - 180f).coerceAtLeast(0f).roundToInt()),
                            offsetY.roundToInt().coerceIn(0, (maxHpx - 100f).coerceAtLeast(0f).roundToInt()),
                        )
                    }
                    .pointerInput(activeTool) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            offsetX = (offsetX + drag.x).coerceIn(0f, (maxWpx - 180f).coerceAtLeast(0f))
                            offsetY = (offsetY + drag.y).coerceIn(0f, (maxHpx - 100f).coerceAtLeast(0f))
                        }
                    }
                    .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                    .clickable { store.toggleMinimized() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.textPrimary,
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close overlay",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp).clickable { store.closeActiveOverlay() },
                    )
                }
            }
        } else {
            val cardWidth = (maxWidth - 24.dp).coerceAtMost(360.dp)
            val cardWidthPx = with(density) { cardWidth.toPx() }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.bgSecondary.copy(alpha = 0.96f),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .width(cardWidth)
                    .offset {
                        IntOffset(
                            offsetX.roundToInt().coerceIn(0, (maxWpx - cardWidthPx).coerceAtLeast(0f).roundToInt()),
                            offsetY.roundToInt().coerceIn(0, (maxHpx - 260f).coerceAtLeast(0f).roundToInt()),
                        )
                    }
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .testTag("floating_overlay_card"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Draggable title bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bgElevated)
                            .pointerInput(activeTool) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    offsetX = (offsetX + drag.x).coerceIn(0f, (maxWpx - cardWidthPx).coerceAtLeast(0f))
                                    offsetY = (offsetY + drag.y).coerceIn(0f, (maxHpx - 220f).coerceAtLeast(0f))
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.DragHandle, contentDescription = "Drag overlay", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${activeTool.category.emoji} ${activeTool.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { store.openHub() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Apps, contentDescription = "Switch overlay", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { store.toggleMinimized() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Minimize, contentDescription = "Minimize overlay", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { store.closeActiveOverlay() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close overlay", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = palette.border)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        when (activeTool.category) {
                            OverlayCategory.NOTES_READING -> NotesReadingOverlayContent(
                                tool = activeTool,
                                state = state,
                                activeTab = activeTab,
                                isBookmarked = isBookmarked,
                                isShortcut = isShortcut,
                                tocHeadings = tocHeadings,
                                pageLinks = pageLinks,
                                store = store,
                                env = callbacks,
                            )
                            OverlayCategory.TIME_FOCUS -> TimeFocusOverlayContent(
                                tool = activeTool,
                                state = state,
                                activeTab = activeTab,
                                allTabs = allTabs,
                                workspaceTabs = workspaceTabs,
                                store = store,
                                env = callbacks,
                            )
                            OverlayCategory.QUICK_UTILITIES -> UtilitiesOverlayContent(
                                tool = activeTool,
                                state = state,
                                activeTab = activeTab,
                                store = store,
                                env = callbacks,
                            )
                        }
                    }
                }
            }
        }
    }
}
