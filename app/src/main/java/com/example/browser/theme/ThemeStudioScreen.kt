package com.example.browser.theme

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.storage.BgImageScaleMode
import com.example.browser.storage.BrowserPreferencesState
import com.example.browser.storage.HomepageBgStyle
import com.example.ui.theme.BuiltInMonoThemes
import com.example.ui.theme.ButtonShapeStyle
import com.example.ui.theme.IconStyleMode
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.MonoThemeDefinition
import com.example.ui.theme.ToolbarAppearance
import com.example.ui.theme.UiSpacingDensity
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private val STUDIO_SWATCHES = listOf(
    0xFF000000L, 0xFF101010L, 0xFF181818L, 0xFF242424L,
    0xFFFFFFFFL, 0xFFFAFAFAL, 0xFFE5E5E5L, 0xFF0F172AL,
    0xFF1E293BL, 0xFF3B82F6L, 0xFF60A5FAL, 0xFF06B6D4L,
    0xFF10B981L, 0xFF34D399L, 0xFF8B5CF6L, 0xFFA78BFAL,
    0xFFEF4444L, 0xFFF87171L, 0xFFF59E0BL, 0xFF8C5E3CL,
)

@Composable
fun ThemeStudioScreen(
    prefs: BrowserPreferencesState,
    activeProfileName: String,
    onBack: () -> Unit,
    onSelectTheme: (MonoThemeDefinition) -> Unit,
    onSaveCustomTheme: (MonoThemeDefinition) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onDuplicateTheme: (MonoThemeDefinition) -> Unit,
    onExportThemesJson: () -> Unit,
    onImportThemesJson: () -> Unit,
    onSetHomepageBgStyle: (HomepageBgStyle) -> Unit,
    onPickBgImage: () -> Unit,
    onRemoveBgImage: () -> Unit,
    onSetBgScaleMode: (BgImageScaleMode) -> Unit,
    onSetBgOffsets: (Float, Float) -> Unit,
    onSetBgBlurDp: (Float) -> Unit,
    onSetBgDimAlpha: (Float) -> Unit,
    onSetBgOpacity: (Float) -> Unit,
    onSetBgGradientColors: (Long, Long, Long) -> Unit,
    onSetToolbarAppearance: (ToolbarAppearance) -> Unit,
    onSetIconStyle: (IconStyleMode) -> Unit,
    onSetUiFontScale: (Float) -> Unit,
    onSetButtonShape: (ButtonShapeStyle) -> Unit,
    onSetUiSpacing: (UiSpacingDensity) -> Unit,
    onSetTransparentPanels: (Boolean) -> Unit,
    onResetAppearanceToDefault: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingDraft by remember(prefs.activeThemeDefinition.id) {
        val base = prefs.activeThemeDefinition
        mutableStateOf(
            if (base.isBuiltIn) {
                base.copy(
                    id = "custom_${UUID.randomUUID().toString().take(8)}",
                    name = "${base.name} Custom",
                    isBuiltIn = false,
                )
            } else {
                base
            }
        )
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
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Column {
                        Text("Theme Studio", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text(
                            text = "Profile: $activeProfileName",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }
                }
                TextButton(onClick = onResetAppearanceToDefault) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textSecondary)
                    Text(" Reset", color = palette.textSecondary)
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = palette.bgSecondary,
                contentColor = palette.textPrimary,
            ) {
                listOf("Themes", "Creator", "Wallpaper", "Interface").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                0 -> ThemesPresetsTab(
                    prefs = prefs,
                    onSelectTheme = onSelectTheme,
                    onEditTheme = { def ->
                        editingDraft = if (def.isBuiltIn) {
                            def.copy(
                                id = "custom_${UUID.randomUUID().toString().take(8)}",
                                name = "${def.name} Remix",
                                isBuiltIn = false,
                            )
                        } else {
                            def
                        }
                        selectedTab = 1
                    },
                    onDuplicateTheme = onDuplicateTheme,
                    onDeleteCustomTheme = onDeleteCustomTheme,
                    onExportThemesJson = onExportThemesJson,
                    onImportThemesJson = onImportThemesJson,
                )

                1 -> ThemeCreatorTab(
                    draft = editingDraft,
                    onDraftChange = { editingDraft = it },
                    onSaveTheme = { saved ->
                        onSaveCustomTheme(saved)
                        selectedTab = 0
                    },
                    onExportThemesJson = onExportThemesJson,
                    onImportThemesJson = onImportThemesJson,
                )

                2 -> BackgroundsTab(
                    prefs = prefs,
                    onSetHomepageBgStyle = onSetHomepageBgStyle,
                    onPickBgImage = onPickBgImage,
                    onRemoveBgImage = onRemoveBgImage,
                    onSetBgScaleMode = onSetBgScaleMode,
                    onSetBgOffsets = onSetBgOffsets,
                    onSetBgBlurDp = onSetBgBlurDp,
                    onSetBgDimAlpha = onSetBgDimAlpha,
                    onSetBgOpacity = onSetBgOpacity,
                    onSetBgGradientColors = onSetBgGradientColors,
                )

                3 -> InterfaceTab(
                    prefs = prefs,
                    onSetToolbarAppearance = onSetToolbarAppearance,
                    onSetIconStyle = onSetIconStyle,
                    onSetUiFontScale = onSetUiFontScale,
                    onSetButtonShape = onSetButtonShape,
                    onSetUiSpacing = onSetUiSpacing,
                    onSetTransparentPanels = onSetTransparentPanels,
                    onResetAppearanceToDefault = onResetAppearanceToDefault,
                )
            }
        }
    }
}

@Composable
private fun ThemesPresetsTab(
    prefs: BrowserPreferencesState,
    onSelectTheme: (MonoThemeDefinition) -> Unit,
    onEditTheme: (MonoThemeDefinition) -> Unit,
    onDuplicateTheme: (MonoThemeDefinition) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onExportThemesJson: () -> Unit,
    onImportThemesJson: () -> Unit,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Built-In Mono Themes (8)", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
        }
        items(BuiltInMonoThemes.ALL.size) { index ->
            val theme = BuiltInMonoThemes.ALL[index]
            ThemePreviewCard(
                theme = theme,
                isSelected = prefs.selectedThemeId == theme.id,
                onSelect = { onSelectTheme(theme) },
                onEdit = { onEditTheme(theme) },
                onDuplicate = { onDuplicateTheme(theme) },
                onDelete = null,
            )
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Custom Themes (${prefs.customThemes.size})", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onImportThemesJson, shape = RoundedCornerShape(corner)) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                        Text(" Import", color = palette.textPrimary)
                    }
                    OutlinedButton(onClick = onExportThemesJson, shape = RoundedCornerShape(corner)) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                        Text(" Export", color = palette.textPrimary)
                    }
                }
            }
        }

        if (prefs.customThemes.isEmpty()) {
            item {
                Text(
                    text = "No custom themes yet. Switch to the Creator tab or duplicate any preset to craft your own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        } else {
            items(prefs.customThemes.size) { idx ->
                val theme = prefs.customThemes[idx]
                ThemePreviewCard(
                    theme = theme,
                    isSelected = prefs.selectedThemeId == theme.id,
                    onSelect = { onSelectTheme(theme) },
                    onEdit = { onEditTheme(theme) },
                    onDuplicate = { onDuplicateTheme(theme) },
                    onDelete = { onDeleteCustomTheme(theme.id) },
                )
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: MonoThemeDefinition,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(if (isSelected) palette.bgElevated else palette.bgCard)
            .border(if (isSelected) 1.5.dp else 1.dp, if (isSelected) palette.accent else palette.border, RoundedCornerShape(corner))
            .clickable(onClick = onSelect)
            .padding(14.dp)
            .testTag("theme_card_${theme.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Swatch preview
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(theme.bgColor, theme.toolbarColor, theme.buttonColor, theme.accentColor).forEach { c ->
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(0.8.dp, palette.border, CircleShape),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(theme.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(
                text = "${if (theme.isDark) "Dark" else "Light"} · Corner ${theme.cornerRadiusDp}dp",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Customize theme", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate theme", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete theme", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
        if (isSelected) {
            Icon(Icons.Default.Check, contentDescription = "Active theme", tint = palette.accent)
        }
    }
}

@Composable
private fun ThemeCreatorTab(
    draft: MonoThemeDefinition,
    onDraftChange: (MonoThemeDefinition) -> Unit,
    onSaveTheme: (MonoThemeDefinition) -> Unit,
    onExportThemesJson: () -> Unit,
    onImportThemesJson: () -> Unit,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    var activeColorTarget by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Live mini preview
        item {
            val previewPalette = draft.toPalette(transparentPanels = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(draft.cornerRadiusDp.dp))
                    .background(previewPalette.bgPrimary)
                    .border(1.dp, previewPalette.border, RoundedCornerShape(draft.cornerRadiusDp.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(draft.cornerRadiusDp.dp))
                        .background(previewPalette.bgSecondary)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("monobrowser.org", style = MaterialTheme.typography.bodySmall, color = previewPalette.textPrimary)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(draft.cornerRadiusDp.dp))
                            .background(previewPalette.accent)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text("Accent", style = MaterialTheme.typography.labelSmall, color = previewPalette.onAccent)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(draft.cornerRadiusDp.dp))
                        .background(previewPalette.bgCard)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(draft.name.ifBlank { "Custom Theme" }, style = MaterialTheme.typography.titleSmall, color = previewPalette.textPrimary)
                    Text("Live Preview", style = MaterialTheme.typography.labelSmall, color = previewPalette.textSecondary)
                }
            }
        }

        item {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                label = { Text("Theme Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Dark Appearance", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Text("Controls system bars & contrast polarity", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                Switch(
                    checked = draft.isDark,
                    onCheckedChange = { onDraftChange(draft.copy(isDark = it)) },
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Colors", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                ColorFieldRow("Background Color", draft.bgColor) { activeColorTarget = "bg" }
                ColorFieldRow("Toolbar Color", draft.toolbarColor) { activeColorTarget = "toolbar" }
                ColorFieldRow("Card / Button Color", draft.buttonColor) { activeColorTarget = "button" }
                ColorFieldRow("Accent Color", draft.accentColor) { activeColorTarget = "accent" }
                ColorFieldRow("Text Color", draft.textColor) { activeColorTarget = "text" }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Interface Transparency (${(draft.interfaceTransparency * 100).roundToInt()}%)", color = palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = draft.interfaceTransparency,
                    onValueChange = { onDraftChange(draft.copy(interfaceTransparency = it)) },
                    valueRange = 0.45f..1.0f,
                )
                Text("Corner Radius (${draft.cornerRadiusDp} dp)", color = palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = draft.cornerRadiusDp.toFloat(),
                    onValueChange = { onDraftChange(draft.copy(cornerRadiusDp = it.roundToInt())) },
                    valueRange = 0f..28f,
                )
                Text("Blur Intensity (${draft.blurIntensityDp} dp)", color = palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = draft.blurIntensityDp.toFloat(),
                    onValueChange = { onDraftChange(draft.copy(blurIntensityDp = it.roundToInt())) },
                    valueRange = 0f..24f,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val finalTheme = draft.copy(
                            id = if (draft.isBuiltIn || draft.id.startsWith("preset_")) {
                                "custom_${UUID.randomUUID().toString().take(8)}"
                            } else {
                                draft.id
                            },
                            name = draft.name.trim().ifBlank { "Custom Mono" },
                            isBuiltIn = false,
                        )
                        onSaveTheme(finalTheme)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    shape = RoundedCornerShape(corner),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save & Apply Theme")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onImportThemesJson, modifier = Modifier.weight(1f), shape = RoundedCornerShape(corner)) {
                    Text("Import JSON", color = palette.textPrimary)
                }
                OutlinedButton(onClick = onExportThemesJson, modifier = Modifier.weight(1f), shape = RoundedCornerShape(corner)) {
                    Text("Export JSON", color = palette.textPrimary)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    activeColorTarget?.let { target ->
        val initial = when (target) {
            "bg" -> draft.bgColor
            "toolbar" -> draft.toolbarColor
            "button" -> draft.buttonColor
            "accent" -> draft.accentColor
            else -> draft.textColor
        }
        ColorPickerDialog(
            title = "Pick Color",
            initialColor = initial,
            onDismiss = { activeColorTarget = null },
            onConfirm = { picked ->
                onDraftChange(
                    when (target) {
                        "bg" -> draft.copy(bgColor = picked)
                        "toolbar" -> draft.copy(toolbarColor = picked)
                        "button" -> draft.copy(buttonColor = picked)
                        "accent" -> draft.copy(accentColor = picked)
                        else -> draft.copy(textColor = picked)
                    }
                )
                activeColorTarget = null
            },
        )
    }
}

@Composable
private fun BackgroundsTab(
    prefs: BrowserPreferencesState,
    onSetHomepageBgStyle: (HomepageBgStyle) -> Unit,
    onPickBgImage: () -> Unit,
    onRemoveBgImage: () -> Unit,
    onSetBgScaleMode: (BgImageScaleMode) -> Unit,
    onSetBgOffsets: (Float, Float) -> Unit,
    onSetBgBlurDp: (Float) -> Unit,
    onSetBgDimAlpha: (Float) -> Unit,
    onSetBgOpacity: (Float) -> Unit,
    onSetBgGradientColors: (Long, Long, Long) -> Unit,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    var editingGradSlot by remember { mutableStateOf<Int?>(null) }
    val bgBitmap = remember(prefs.bgImagePath) {
        prefs.bgImagePath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Live Wallpaper / Background Preview Box
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgPrimary)
                    .border(1.dp, palette.border, RoundedCornerShape(corner)),
                contentAlignment = Alignment.Center,
            ) {
                when (prefs.homepageBgStyle) {
                    HomepageBgStyle.CUSTOM_IMAGE if bgBitmap != null -> {
                        Image(
                            bitmap = bgBitmap.asImageBitmap(),
                            contentDescription = "Wallpaper preview",
                            contentScale = if (prefs.bgImageScaleMode == BgImageScaleMode.COVER) ContentScale.Crop else ContentScale.Fit,
                            alignment = BiasAlignment(prefs.bgImageOffsetX, prefs.bgImageOffsetY),
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(prefs.bgOpacity)
                                .then(if (prefs.bgBlurDp > 0.5f) Modifier.blur(prefs.bgBlurDp.dp) else Modifier),
                        )
                    }
                    HomepageBgStyle.SUBTLE_HORIZON -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(listOf(Color(prefs.bgGradColor1), Color(prefs.bgGradColor2)))
                                ),
                        )
                    }
                    HomepageBgStyle.TRI_GRADIENT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(prefs.bgGradColor1), Color(prefs.bgGradColor2), Color(prefs.bgGradColor3))
                                    )
                                ),
                        )
                    }
                    else -> Unit
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = prefs.bgDimAlpha)),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Mono Browser", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(prefs.homepageBgStyle.label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }

        item {
            Text("Background Style", style = MaterialTheme.typography.titleSmall, color = palette.textSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomepageBgStyle.entries.forEach { style ->
                    val selected = prefs.homepageBgStyle == style
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(corner))
                            .background(if (selected) palette.accent else palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(corner))
                            .clickable { onSetHomepageBgStyle(style) }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("bg_style_${style.name}"),
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) palette.onAccent else palette.textPrimary,
                        )
                    }
                }
            }
        }

        if (prefs.homepageBgStyle == HomepageBgStyle.SUBTLE_HORIZON || prefs.homepageBgStyle == HomepageBgStyle.TRI_GRADIENT) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(corner))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(corner))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Gradient Colors", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    ColorFieldRow("Gradient Stop 1", prefs.bgGradColor1) { editingGradSlot = 1 }
                    ColorFieldRow("Gradient Stop 2", prefs.bgGradColor2) { editingGradSlot = 2 }
                    if (prefs.homepageBgStyle == HomepageBgStyle.TRI_GRADIENT) {
                        ColorFieldRow("Gradient Stop 3", prefs.bgGradColor3) { editingGradSlot = 3 }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Personal Image Wallpaper", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onPickBgImage,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        shape = RoundedCornerShape(corner),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_wallpaper_button"),
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Choose Image")
                    }
                    if (prefs.bgImagePath != null) {
                        OutlinedButton(
                            onClick = onRemoveBgImage,
                            shape = RoundedCornerShape(corner),
                        ) {
                            Text("Remove", color = palette.textPrimary)
                        }
                    }
                }

                if (bgBitmap != null) {
                    Text("Scaling Mode", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BgImageScaleMode.entries.forEach { mode ->
                            val picked = prefs.bgImageScaleMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(corner))
                                    .background(if (picked) palette.accent else palette.bgSecondary)
                                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                                    .clickable { onSetBgScaleMode(mode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(mode.label, color = if (picked) palette.onAccent else palette.textPrimary)
                            }
                        }
                    }

                    Text("Horizontal Position (${(prefs.bgImageOffsetX * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    Slider(
                        value = prefs.bgImageOffsetX,
                        onValueChange = { onSetBgOffsets(it, prefs.bgImageOffsetY) },
                        valueRange = -1f..1f,
                    )
                    Text("Vertical Position (${(prefs.bgImageOffsetY * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    Slider(
                        value = prefs.bgImageOffsetY,
                        onValueChange = { onSetBgOffsets(prefs.bgImageOffsetX, it) },
                        valueRange = -1f..1f,
                    )
                }

                Text("Background Blur (${prefs.bgBlurDp.roundToInt()} dp)", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                Slider(value = prefs.bgBlurDp, onValueChange = onSetBgBlurDp, valueRange = 0f..25f)

                Text("Background Dimming (${(prefs.bgDimAlpha * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                Slider(value = prefs.bgDimAlpha, onValueChange = onSetBgDimAlpha, valueRange = 0f..0.85f)

                Text("Background Opacity (${(prefs.bgOpacity * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                Slider(value = prefs.bgOpacity, onValueChange = onSetBgOpacity, valueRange = 0.15f..1f)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    editingGradSlot?.let { slot ->
        val initial = when (slot) {
            1 -> prefs.bgGradColor1
            2 -> prefs.bgGradColor2
            else -> prefs.bgGradColor3
        }
        ColorPickerDialog(
            title = "Gradient Stop $slot",
            initialColor = initial,
            onDismiss = { editingGradSlot = null },
            onConfirm = { picked ->
                when (slot) {
                    1 -> onSetBgGradientColors(picked, prefs.bgGradColor2, prefs.bgGradColor3)
                    2 -> onSetBgGradientColors(prefs.bgGradColor1, picked, prefs.bgGradColor3)
                    else -> onSetBgGradientColors(prefs.bgGradColor1, prefs.bgGradColor2, picked)
                }
                editingGradSlot = null
            },
        )
    }
}

@Composable
private fun InterfaceTab(
    prefs: BrowserPreferencesState,
    onSetToolbarAppearance: (ToolbarAppearance) -> Unit,
    onSetIconStyle: (IconStyleMode) -> Unit,
    onSetUiFontScale: (Float) -> Unit,
    onSetButtonShape: (ButtonShapeStyle) -> Unit,
    onSetUiSpacing: (UiSpacingDensity) -> Unit,
    onSetTransparentPanels: (Boolean) -> Unit,
    onResetAppearanceToDefault: () -> Unit,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ChoiceCard(
                title = "Toolbar Appearance",
                options = ToolbarAppearance.entries.map { it.label },
                selectedIndex = ToolbarAppearance.entries.indexOf(prefs.toolbarAppearance),
                onSelect = { onSetToolbarAppearance(ToolbarAppearance.entries[it]) },
            )
        }
        item {
            ChoiceCard(
                title = "Icon Style",
                options = IconStyleMode.entries.map { it.label },
                selectedIndex = IconStyleMode.entries.indexOf(prefs.iconStyle),
                onSelect = { onSetIconStyle(IconStyleMode.entries[it]) },
            )
        }
        item {
            ChoiceCard(
                title = "Button & Card Shapes",
                options = ButtonShapeStyle.entries.map { it.label },
                selectedIndex = ButtonShapeStyle.entries.indexOf(prefs.buttonShape),
                onSelect = { onSetButtonShape(ButtonShapeStyle.entries[it]) },
            )
        }
        item {
            ChoiceCard(
                title = "Interface Spacing",
                options = UiSpacingDensity.entries.map { it.label },
                selectedIndex = UiSpacingDensity.entries.indexOf(prefs.uiSpacing),
                onSelect = { onSetUiSpacing(UiSpacingDensity.entries[it]) },
            )
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Interface Font Size (${(prefs.uiFontScale * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                )
                Slider(
                    value = prefs.uiFontScale,
                    onValueChange = onSetUiFontScale,
                    valueRange = 0.85f..1.30f,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Transparent Panels", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text("Apply translucent glass alpha to cards and toolbars", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Switch(checked = prefs.transparentPanels, onCheckedChange = onSetTransparentPanels)
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onResetAppearanceToDefault,
                shape = RoundedCornerShape(corner),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.textPrimary)
                Text(" Reset Appearance to Default Mono", color = palette.textPrimary)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChoiceCard(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(corner))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEachIndexed { idx, label ->
                val picked = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(corner))
                        .background(if (picked) palette.accent else palette.bgSecondary)
                        .border(1.dp, palette.border, RoundedCornerShape(corner))
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (picked) palette.onAccent else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorFieldRow(
    label: String,
    colorLong: Long,
    onClick: () -> Unit,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "#%06X".format(0xFFFFFF and colorLong.toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(colorLong))
                    .border(1.dp, palette.border, CircleShape),
            )
        }
    }
}

@Composable
private fun ColorPickerDialog(
    title: String,
    initialColor: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val palette = MonoTheme.palette
    val c = Color(initialColor)
    var r by remember(initialColor) { mutableStateOf((c.red * 255).roundToInt()) }
    var g by remember(initialColor) { mutableStateOf((c.green * 255).roundToInt()) }
    var b by remember(initialColor) { mutableStateOf((c.blue * 255).roundToInt()) }
    val currentColorLong = (0xFFL shl 24) or ((r.toLong() and 0xFF) shl 16) or ((g.toLong() and 0xFF) shl 8) or (b.toLong() and 0xFF)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgElevated,
        title = { Text(title, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(currentColorLong))
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#%06X".format(0xFFFFFF and currentColorLong.toInt()),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (r * 0.299 + g * 0.587 + b * 0.114 > 140) Color.Black else Color.White,
                    )
                }

                // Swatch strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    STUDIO_SWATCHES.forEach { sw ->
                        val col = Color(sw)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(1.dp, palette.border, CircleShape)
                                .clickable {
                                    r = (col.red * 255).roundToInt()
                                    g = (col.green * 255).roundToInt()
                                    b = (col.blue * 255).roundToInt()
                                },
                        )
                    }
                }

                Text("Red: $r", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Slider(value = r.toFloat(), onValueChange = { r = it.roundToInt() }, valueRange = 0f..255f)
                Text("Green: $g", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Slider(value = g.toFloat(), onValueChange = { g = it.roundToInt() }, valueRange = 0f..255f)
                Text("Blue: $b", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Slider(value = b.toFloat(), onValueChange = { b = it.roundToInt() }, valueRange = 0f..255f)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentColorLong) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        },
    )
}
