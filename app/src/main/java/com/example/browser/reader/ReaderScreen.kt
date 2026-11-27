package com.example.browser.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.engine.ReaderArticle
import com.example.browser.storage.ReaderThemeMode
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun ReaderModeScreen(
    article: ReaderArticle?,
    isLoading: Boolean,
    fontSizeSp: Int,
    readerTheme: ReaderThemeMode,
    onChangeFontSize: (Int) -> Unit,
    onChangeTheme: (ReaderThemeMode) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val (bgColor, fgColor, mutedColor) = when (readerTheme) {
        ReaderThemeMode.OBSIDIAN -> Triple(Color(0xFF101010), Color(0xFFF2F2F2), Color(0xFF9A9A9A))
        ReaderThemeMode.DARK -> Triple(Color(0xFF1C1C1E), Color(0xFFEAEAEA), Color(0xFFA0A0A0))
        ReaderThemeMode.LIGHT -> Triple(Color(0xFFFAFAFA), Color(0xFF141414), Color(0xFF606060))
        ReaderThemeMode.SEPIA -> Triple(Color(0xFFF4ECD8), Color(0xFF2B2216), Color(0xFF6E5D48))
    }

    Scaffold(
        containerColor = bgColor,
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit Reader Mode", tint = fgColor)
                    }
                    Text("Reader Mode", style = MaterialTheme.typography.titleMedium, color = fgColor)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = { onChangeFontSize((fontSizeSp - 2).coerceAtLeast(14)) }) {
                        Icon(Icons.Default.TextDecrease, contentDescription = "Decrease text size", tint = fgColor)
                    }
                    Text("${fontSizeSp}sp", style = MaterialTheme.typography.labelMedium, color = mutedColor)
                    IconButton(onClick = { onChangeFontSize((fontSizeSp + 2).coerceAtMost(28)) }) {
                        Icon(Icons.Default.TextIncrease, contentDescription = "Increase text size", tint = fgColor)
                    }
                }
            }

            // Theme selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReaderThemeMode.entries.forEach { mode ->
                    val selected = mode == readerTheme
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) fgColor.copy(alpha = 0.14f) else Color.Transparent)
                            .border(1.dp, mutedColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable { onChangeTheme(mode) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelLarge,
                            color = fgColor,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = mutedColor.copy(alpha = 0.3f))

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = fgColor)
                    }
                }
                article == null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No readable article layout could be extracted from this page.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = mutedColor,
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                text = article.title,
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = (fontSizeSp + 8).sp,
                                lineHeight = (fontSizeSp + 14).sp,
                                color = fgColor,
                            )
                            val meta = listOfNotNull(
                                article.siteName.takeIf { it.isNotBlank() },
                                article.byline.takeIf { it.isNotBlank() },
                                "${article.estimatedMinutes} min read",
                            ).joinToString(" · ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedColor,
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = mutedColor.copy(alpha = 0.3f))
                            article.paragraphs.forEach { para ->
                                Text(
                                    text = para,
                                    fontFamily = InterFontFamily,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.55f).sp,
                                    color = fgColor,
                                )
                            }
                            Spacer(Modifier.height(32.dp))
                        }
                    }
                }
            }
        }
    }
}
