package com.example.browser.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.extensions.TocHeading
import com.example.browser.tabs.BrowserTab
import com.example.ui.theme.MonoTheme

@Composable
internal fun NotesReadingOverlayContent(
    tool: OverlayToolId,
    state: OverlayRuntimeState,
    activeTab: BrowserTab?,
    isBookmarked: Boolean,
    isShortcut: Boolean,
    tocHeadings: List<TocHeading>,
    pageLinks: List<PageLinkCandidate>,
    store: OverlayStore,
    env: OverlayHostCallbacks,
) {
    val palette = MonoTheme.palette
    val pageUrl = activeTab?.url.orEmpty()
    val pageTitle = activeTab?.title?.ifBlank { "Mono Home" } ?: "Mono Home"
    val hostOrHome = BrowserUrlUtils.extractHost(pageUrl).ifBlank { "home" }

    when (tool) {
        // 1. Quick Sticky Note
        OverlayToolId.STICKY_NOTE -> {
            var noteTitle by remember { mutableStateOf("") }
            var noteBody by remember { mutableStateOf("") }
            var selectedColor by remember { mutableIntStateOf(0) }
            val noteAccents = listOf(Color(0xFFFDE047), Color(0xFF93C5FD), Color(0xFF86EFAC), Color(0xFFFCA5A5))
            val matchingNotes = remember(state.stickyNotes, pageUrl) {
                state.stickyNotes.filter { it.urlKey == pageUrl || it.urlKey == "*" }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Page: $hostOrHome", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Note label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    label = { Text("Write a sticky note...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        noteAccents.forEachIndexed { idx, c ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selectedColor == idx) 2.5.dp else 1.dp,
                                        color = if (selectedColor == idx) palette.textPrimary else palette.border,
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedColor = idx },
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (noteBody.isNotBlank()) {
                                store.addStickyNote(pageUrl, noteTitle, noteBody, selectedColor)
                                noteTitle = ""
                                noteBody = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pin Note")
                    }
                }

                if (matchingNotes.isEmpty()) {
                    Text(
                        "No notes pinned on this page yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(matchingNotes, key = { it.id }) { n ->
                            val swatch = noteAccents.getOrElse(n.colorIndex) { noteAccents[0] }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.bgCard)
                                    .border(1.dp, swatch.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp, end = 8.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(swatch),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                                IconButton(onClick = { store.deleteStickyNote(n.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Highlights Panel
        OverlayToolId.HIGHLIGHTS_PANEL -> {
            val pageHighlights = remember(state.highlights, pageUrl) {
                state.highlights.filter { it.urlKey == pageUrl }
            }
            var manualHighlight by remember { mutableStateOf("") }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { env.onHighlightPageSelection() },
                    enabled = pageUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Highlight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Highlight Selected Text on Page")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = manualHighlight,
                        onValueChange = { manualHighlight = it },
                        label = { Text("Or enter phrase to highlight") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (manualHighlight.isNotBlank() && pageUrl.isNotBlank()) {
                                env.onAddAndPaintHighlight(pageUrl, manualHighlight)
                                manualHighlight = ""
                            }
                        },
                        enabled = manualHighlight.isNotBlank() && pageUrl.isNotBlank(),
                    ) { Text("Add") }
                }

                if (pageHighlights.isEmpty()) {
                    Text(
                        "Select text on a webpage and tap Highlight to save & mark it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(pageHighlights, key = { it.id }) { hl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.bgCard)
                                    .border(1.dp, Color(0xFFFDE047).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .clickable { env.onScrollToHighlight(hl.text) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = hl.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { env.onCopyText(hl.text) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy highlight", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                }
                                IconButton(onClick = { env.onDeleteAndRepaintHighlight(hl.id, pageUrl) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete highlight", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Bookmark Floater
        OverlayToolId.BOOKMARK_FLOATER -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(pageTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 2)
                Text(
                    text = if (pageUrl.isBlank()) "Open a webpage to bookmark it." else pageUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = env.onToggleBookmark,
                        enabled = pageUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBookmarked) "Bookmarked" else "Save Bookmark")
                    }
                    OutlinedButton(
                        onClick = env.onOpenBookmarksPage,
                    ) {
                        Text("All")
                    }
                }
                if (isBookmarked) {
                    Text(
                        text = if (isShortcut) "Also pinned to Mono Home shortcuts." else "Saved in active profile bookmarks.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        // 4. Link Bin
        OverlayToolId.LINK_BIN -> {
            var manualUrl by remember { mutableStateOf("") }
            LaunchedEffect(pageUrl) {
                if (pageUrl.isNotBlank()) env.onScanPageLinks()
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (pageUrl.isNotBlank()) store.addToLinkBin(pageTitle, pageUrl)
                        },
                        enabled = pageUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Current URL")
                    }
                    OutlinedButton(onClick = env.onScanPageLinks, enabled = pageUrl.isNotBlank()) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan links", modifier = Modifier.size(15.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = manualUrl,
                        onValueChange = { manualUrl = it },
                        label = { Text("Paste link URL") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (manualUrl.isNotBlank()) {
                                store.addToLinkBin(manualUrl, manualUrl)
                                manualUrl = ""
                            }
                        },
                        enabled = manualUrl.isNotBlank(),
                    ) { Text("Bin") }
                }

                if (pageLinks.isNotEmpty()) {
                    Text("Page Links (Tap to Save)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    LazyColumn(modifier = Modifier.heightIn(max = 95.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(pageLinks.take(8), key = { it.url }) { cand ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.bgCard)
                                    .clickable { store.addToLinkBin(cand.title, cand.url) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(cand.title, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.Add, contentDescription = "Save link", tint = palette.accent, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                Text("Saved Link Bin (${state.linkBin.size})", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                LazyColumn(modifier = Modifier.heightIn(max = 130.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(state.linkBin, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.bgCard)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable { env.onOpenUrlInNewTab(item.url) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.url, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { env.onOpenUrlInNewTab(item.url) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.OpenInNew, contentDescription = "Open link", tint = palette.accent, modifier = Modifier.size(15.dp))
                            }
                            IconButton(onClick = { store.removeFromLinkBin(item.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove link", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        // 5. Page Outline
        OverlayToolId.PAGE_OUTLINE -> {
            LaunchedEffect(pageUrl) {
                if (pageUrl.isNotBlank()) env.onRefreshPageOutline()
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${tocHeadings.size} headings found", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    OutlinedButton(onClick = env.onRefreshPageOutline, enabled = pageUrl.isNotBlank()) {
                        Text("Refresh")
                    }
                }
                if (tocHeadings.isEmpty()) {
                    Text("No H1–H3 headings detected on this page.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(tocHeadings, key = { it.index }) { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.bgCard)
                                    .clickable { env.onJumpToOutlineHeading(h.index) }
                                    .padding(
                                        start = (10 + (h.level - 1).coerceAtLeast(0) * 12).dp,
                                        end = 10.dp,
                                        top = 8.dp,
                                        bottom = 8.dp,
                                    ),
                            ) {
                                Text("H${h.level}", style = MaterialTheme.typography.labelSmall, color = palette.accent, modifier = Modifier.padding(end = 8.dp))
                                Text(h.text, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // 6. Font Resizer
        OverlayToolId.FONT_RESIZER -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.FormatSize, contentDescription = null, tint = palette.accent)
                        Text("Text Size: ${state.fontScalePercent}%", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    }
                    OutlinedButton(onClick = { env.onSetFontScalePercent(100) }) { Text("Reset") }
                }
                Slider(
                    value = state.fontScalePercent.toFloat(),
                    onValueChange = { env.onSetFontScalePercent(it.toInt()) },
                    valueRange = 75f..175f,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(85, 100, 120, 145).forEach { pct ->
                        OutlinedButton(
                            onClick = { env.onSetFontScalePercent(pct) },
                            modifier = Modifier.weight(1f),
                        ) { Text("$pct%") }
                    }
                }
            }
        }

        // 7. Dark Mode Toggle
        OverlayToolId.DARK_MODE_TOGGLE -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = palette.accent)
                    Column {
                        Text("Force Page Dark Theme", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text("Instant dark/light inversion without reloading", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                Switch(
                    checked = state.pageDarkActive,
                    onCheckedChange = { env.onTogglePageDark(it) },
                )
            }
        }

        // 8. Reading Ruler
        OverlayToolId.READING_RULER -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reading Ruler Bar", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Switch(
                        checked = state.readingRulerActive,
                        onCheckedChange = { env.onUpdateReadingRuler(it, state.readingRulerTopPercent, state.readingRulerHeightPx) },
                    )
                }
                Text("Vertical Position: ${state.readingRulerTopPercent}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Slider(
                    value = state.readingRulerTopPercent.toFloat(),
                    onValueChange = { env.onUpdateReadingRuler(true, it.toInt(), state.readingRulerHeightPx) },
                    valueRange = 12f..85f,
                )
                Text("Line Height: ${state.readingRulerHeightPx}px", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Slider(
                    value = state.readingRulerHeightPx.toFloat(),
                    onValueChange = { env.onUpdateReadingRuler(true, state.readingRulerTopPercent, it.toInt()) },
                    valueRange = 26f..100f,
                )
            }
        }

        // 9. Word Counter
        OverlayToolId.WORD_COUNTER -> {
            LaunchedEffect(pageUrl) {
                if (pageUrl.isNotBlank()) env.onRefreshWordCount()
            }
            val wc = state.wordCount
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBoxMini("Page Words", wc.pageWords.toString(), Modifier.weight(1f))
                    StatBoxMini("Characters", wc.pageChars.toString(), Modifier.weight(1f))
                    StatBoxMini("Read Time", "${wc.estimatedReadMinutes}m", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBoxMini("Selected Words", wc.selectionWords.toString(), Modifier.weight(1f))
                    StatBoxMini("Selected Chars", wc.selectionChars.toString(), Modifier.weight(1f))
                }
                Button(
                    onClick = env.onRefreshWordCount,
                    enabled = pageUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Count Page & Selection Now")
                }
            }
        }

        // 10. Pin Snippet
        OverlayToolId.PIN_SNIPPET -> {
            var manualSnippet by remember { mutableStateOf("") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { env.onPinPageSelectionOrSummary(pageTitle, pageUrl) },
                    enabled = pageUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pin Selected Text / Lead Quote")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = manualSnippet,
                        onValueChange = { manualSnippet = it },
                        label = { Text("Custom quote or snippet") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (manualSnippet.isNotBlank()) {
                                store.addPinnedSnippet(pageTitle, pageUrl, manualSnippet)
                                manualSnippet = ""
                            }
                        },
                        enabled = manualSnippet.isNotBlank(),
                    ) { Text("Pin") }
                }

                LazyColumn(modifier = Modifier.heightIn(max = 170.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.pinnedSnippets, key = { it.id }) { snip ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.bgCard)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(snip.sourceTitle, style = MaterialTheme.typography.labelSmall, color = palette.accent, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(onClick = { env.onCopyText(snip.content) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                }
                                IconButton(onClick = { store.removePinnedSnippet(snip.id) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(snip.content, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
internal fun StatBoxMini(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = MonoTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
