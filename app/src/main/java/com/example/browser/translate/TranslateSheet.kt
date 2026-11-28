package com.example.browser.translate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.browser.tabs.BrowserTab
import com.example.ui.theme.MonoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslateSheet(
    activeTab: BrowserTab?,
    targetLangCode: String,
    autoTranslateEnabled: Boolean,
    onSelectTargetLang: (String) -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
    onTranslateNow: (String) -> Unit,
    onRestoreOriginal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    var selectedCode by remember(targetLangCode) { mutableStateOf(targetLangCode) }
    val selectedLang = TranslateLanguage.findByCode(selectedCode)
    val isTranslating = activeTab?.isTranslating == true
    val isTranslated = activeTab?.isTranslated == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSecondary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = null,
                    tint = MonoTheme.iconTint(),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Page Translator", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        text = when {
                            isTranslating -> "Translating page layout..."
                            isTranslated -> "Translated to ${TranslateLanguage.findByCode(activeTab?.translatedLanguage ?: selectedCode).name}"
                            else -> activeTab?.title?.ifBlank { "Current Page" } ?: "Current Page"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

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
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("Auto-Translate Pages", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Text(
                        text = "Automatically translate foreign-language pages for this profile",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                Switch(
                    checked = autoTranslateEnabled,
                    onCheckedChange = onToggleAutoTranslate,
                )
            }

            Text(
                text = "Target Language",
                style = MaterialTheme.typography.titleSmall,
                color = palette.textSecondary,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .clip(RoundedCornerShape(corner))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(corner)),
            ) {
                items(TranslateLanguage.ALL, key = { it.code }) { lang ->
                    val isSelected = lang.code.equals(selectedCode, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedCode = lang.code
                                onSelectTargetLang(lang.code)
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lang.name, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            Text(lang.nativeName, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected language",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.border)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isTranslated) {
                    OutlinedButton(
                        onClick = {
                            onRestoreOriginal()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(corner),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("translate_restore_button"),
                    ) {
                        Text("Show Original", color = palette.textPrimary)
                    }
                }
                Button(
                    onClick = {
                        onSelectTargetLang(selectedLang.code)
                        onTranslateNow(selectedLang.code)
                        onDismiss()
                    },
                    enabled = !isTranslating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    shape = RoundedCornerShape(corner),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("translate_apply_button"),
                ) {
                    if (isTranslating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.onAccent,
                        )
                    } else {
                        Text(if (isTranslated) "Re-Translate (${selectedLang.code.uppercase()})" else "Translate to ${selectedLang.name}")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
