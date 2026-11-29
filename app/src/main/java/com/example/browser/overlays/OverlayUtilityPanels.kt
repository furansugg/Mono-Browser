package com.example.browser.overlays

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.privacy.OfflineQrGenerator
import com.example.browser.tabs.BrowserTab
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoTheme
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UtilitiesOverlayContent(
    tool: OverlayToolId,
    state: OverlayRuntimeState,
    activeTab: BrowserTab?,
    store: OverlayStore,
    env: OverlayHostCallbacks,
) {
    val palette = MonoTheme.palette
    val pageUrl = activeTab?.url.orEmpty()

    when (tool) {
        // 21. Floating Calculator
        OverlayToolId.FLOATING_CALCULATOR -> {
            var expression by remember { mutableStateOf("") }
            var result by remember { mutableStateOf("0") }
            val keyRows = listOf(
                listOf("C", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "⌫", "="),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = expression.ifBlank { "0" },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { env.onCopyText(result) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy result", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = result,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
                keyRows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { k ->
                            val isEq = k == "="
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isEq) palette.accent else palette.bgCard)
                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                    .clickable {
                                        when (k) {
                                            "C" -> {
                                                expression = ""
                                                result = "0"
                                            }
                                            "⌫" -> {
                                                if (expression.isNotEmpty()) {
                                                    expression = expression.dropLast(1)
                                                    result = if (expression.isBlank()) "0" else OverlayCalculatorMath.evaluate(expression)
                                                }
                                            }
                                            "=" -> {
                                                val evaluated = OverlayCalculatorMath.evaluate(expression)
                                                result = evaluated
                                                if (evaluated != "Error") expression = evaluated
                                            }
                                            else -> {
                                                expression += k
                                                val preview = OverlayCalculatorMath.evaluate(expression)
                                                if (preview != "Error") result = preview
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = k,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isEq) palette.onAccent else palette.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 22. Unit Converter
        OverlayToolId.UNIT_CONVERTER -> {
            var category by remember { mutableStateOf(UnitCategory.LENGTH) }
            val units = remember(category) { OverlayUnitConverter.unitsFor(category) }
            var fromUnit by remember(category) { mutableStateOf(units.first()) }
            var toUnit by remember(category) { mutableStateOf(units.getOrElse(1) { units.first() }) }
            var inputText by remember { mutableStateOf("1") }
            var fromMenuOpen by remember { mutableStateOf(false) }
            var toMenuOpen by remember { mutableStateOf(false) }

            val converted = remember(category, inputText, fromUnit, toUnit) {
                val v = inputText.toDoubleOrNull() ?: 0.0
                val res = OverlayUnitConverter.convert(category, v, fromUnit, toUnit)
                String.format(Locale.US, "%.4f", res).trimEnd('0').trimEnd('.')
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    UnitCategory.entries.forEach { cat ->
                        val active = cat == category
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) palette.accent else palette.bgCard)
                                .clickable { category = cat }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cat.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) palette.onAccent else palette.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { fromMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("From: $fromUnit")
                        }
                        DropdownMenu(expanded = fromMenuOpen, onDismissRequest = { fromMenuOpen = false }) {
                            units.forEach { u ->
                                DropdownMenuItem(text = { Text(u) }, onClick = { fromUnit = u; fromMenuOpen = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { toMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("To: $toUnit")
                        }
                        DropdownMenu(expanded = toMenuOpen, onDismissRequest = { toMenuOpen = false }) {
                            units.forEach { u ->
                                DropdownMenuItem(text = { Text(u) }, onClick = { toUnit = u; toMenuOpen = false })
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.bgCard).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("$converted $toUnit", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = palette.accent)
                    IconButton(onClick = { env.onCopyText(converted) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy result", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // 23. Color Picker
        OverlayToolId.COLOR_PICKER -> {
            LaunchedEffect(state.colorPickerArmed, pageUrl) {
                if (pageUrl.isNotBlank()) {
                    env.onPollColorPicker()
                    while (state.colorPickerArmed) {
                        delay(350L)
                        env.onPollColorPicker()
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { env.onToggleColorPickerArmed(!state.colorPickerArmed) },
                    enabled = pageUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.colorPickerArmed) palette.accent else palette.bgCard,
                        contentColor = if (state.colorPickerArmed) palette.onAccent else palette.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Colorize, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.colorPickerArmed) "Eyedropper Armed — Tap Page!" else "Pick Color from Page")
                }

                state.pickedColor?.let { picked ->
                    val parsedColor = runCatching {
                        Color(android.graphics.Color.parseColor(picked.hex))
                    }.getOrDefault(palette.accent)
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.bgCard).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(parsedColor).border(1.dp, palette.border, CircleShape))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${picked.hex} (${picked.tagLabel})", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textPrimary)
                            Text(picked.rgb, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        IconButton(onClick = { env.onCopyText(picked.hex) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Hex", tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (state.pagePaletteHex.isNotEmpty()) {
                    Text("Page Swatches (Tap to Copy)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.pagePaletteHex.forEach { hex ->
                            val sw = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(palette.bgCard)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.bgCard)
                                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                    .clickable { env.onCopyText(hex) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(sw))
                                Spacer(Modifier.width(5.dp))
                                Text(hex, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // 24. QR Generator
        OverlayToolId.QR_GENERATOR -> {
            var qrContent by remember(pageUrl) { mutableStateOf(pageUrl.ifBlank { "https://monobrowser.org" }) }
            val qrBmp = remember(qrContent) { OfflineQrGenerator.generateMonoQrBitmap(qrContent, sizePx = 380) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                OutlinedTextField(
                    value = qrContent,
                    onValueChange = { qrContent = it },
                    label = { Text("URL or text for QR") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (qrBmp != null) {
                    Image(
                        bitmap = qrBmp.asImageBitmap(),
                        contentDescription = "Offline QR Code",
                        modifier = Modifier.size(160.dp).clip(RoundedCornerShape(10.dp)).background(Color.White).padding(6.dp),
                    )
                }
            }
        }

        // 25. Clipboard Pad
        OverlayToolId.CLIPBOARD_PAD -> {
            var manualClip by remember { mutableStateOf("") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = env.onPasteFromSystemClipboard,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Capture System Clipboard")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = manualClip,
                        onValueChange = { manualClip = it },
                        label = { Text("Save reusable snippet") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = {
                        if (manualClip.isNotBlank()) {
                            store.addClipboardItem(manualClip)
                            manualClip = ""
                        }
                    }) { Text("Save") }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 160.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(state.clipboardPad, key = { it }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.bgCard)
                                .clickable { env.onCopyText(item) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { env.onCopyText(item) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = palette.accent, modifier = Modifier.size(14.dp))
                            }
                            IconButton(onClick = { store.removeClipboardItem(item) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // 26. Scroll To Top / Bottom
        OverlayToolId.SCROLL_CONTROLS -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { env.onScrollPage("top") },
                        enabled = pageUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Top")
                    }
                    Button(
                        onClick = { env.onScrollPage("bottom") },
                        enabled = pageUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bottom")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { env.onScrollPage("up") }, enabled = pageUrl.isNotBlank(), modifier = Modifier.weight(1f)) {
                        Text("Page Up")
                    }
                    OutlinedButton(onClick = { env.onScrollPage("down") }, enabled = pageUrl.isNotBlank(), modifier = Modifier.weight(1f)) {
                        Text("Page Down")
                    }
                }
            }
        }

        // 27. Page Zoom Slider
        OverlayToolId.PAGE_ZOOM -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Page Zoom: ${state.pageZoomPercent}%", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    OutlinedButton(onClick = { env.onSetPageZoomPercent(100) }) { Text("100%") }
                }
                Slider(
                    value = state.pageZoomPercent.toFloat(),
                    onValueChange = { env.onSetPageZoomPercent(it.toInt()) },
                    valueRange = 50f..200f,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(75, 100, 125, 150).forEach { z ->
                        OutlinedButton(onClick = { env.onSetPageZoomPercent(z) }, modifier = Modifier.weight(1f)) {
                            Text("$z%")
                        }
                    }
                }
            }
        }

        // 28. Clear Cache Button
        OverlayToolId.CLEAR_CACHE -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Clears cached WebView assets for this profile and performs a clean reload of the current tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Button(
                    onClick = env.onClearCacheAndReload,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Cache & Reload")
                }
            }
        }

        // 29. External Link Warning
        OverlayToolId.EXTERNAL_LINK_WARNING -> {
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
                    Icon(Icons.Default.Security, contentDescription = null, tint = palette.accent)
                    Column {
                        Text("External Link Confirmation", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text("Show a confirmation prompt before leaving the current domain", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                Switch(
                    checked = state.externalLinkWarningActive,
                    onCheckedChange = { env.onToggleExternalLinkWarning(it) },
                )
            }
        }

        // 30. Custom Keyboard Shortcuts
        OverlayToolId.CUSTOM_SHORTCUTS -> {
            var keyText by remember { mutableStateOf("") }
            var selectedAction by remember { mutableStateOf(ShortcutActionType.NEW_TAB) }
            var actionDropdownOpen by remember { mutableStateOf(false) }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tap any shortcut key to trigger its browser action instantly:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.customShortcuts.forEach { sc ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.bgCard)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .clickable { env.onExecuteShortcutAction(sc.action) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Keyboard, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${sc.keyCombo} · ${sc.action.label}", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "×",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = palette.textSecondary,
                                modifier = Modifier.clickable { store.removeCustomShortcut(sc.id) }.padding(horizontal = 2.dp),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = keyText,
                        onValueChange = { keyText = it },
                        label = { Text("Key (e.g. Alt+K)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        OutlinedButton(onClick = { actionDropdownOpen = true }) {
                            Text(selectedAction.label, maxLines = 1)
                        }
                        DropdownMenu(expanded = actionDropdownOpen, onDismissRequest = { actionDropdownOpen = false }) {
                            ShortcutActionType.entries.forEach { act ->
                                DropdownMenuItem(text = { Text(act.label) }, onClick = {
                                    selectedAction = act
                                    actionDropdownOpen = false
                                })
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (keyText.isNotBlank()) {
                                store.addCustomShortcut(keyText, selectedAction)
                                keyText = ""
                            }
                        },
                        enabled = keyText.isNotBlank(),
                    ) { Text("Add") }
                }
            }
        }

        else -> Unit
    }
}
