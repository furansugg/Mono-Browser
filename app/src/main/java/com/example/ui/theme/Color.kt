package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Mono Ecosystem Dark Palette
val MonoBgPrimaryDark = Color(0xFF101010)
val MonoBgSecondaryDark = Color(0xFF181818)
val MonoBgCardDark = Color(0xFF222222)
val MonoBgElevatedDark = Color(0xFF292929)
val MonoTextPrimaryDark = Color(0xFFFFFFFF)
val MonoTextSecondaryDark = Color(0xFFA0A0A0)
val MonoBorderDark = Color(0xFF333333)
val MonoAccentDark = Color(0xFFFFFFFF)
val MonoOnAccentDark = Color(0xFF101010)
val MonoPrivateTintDark = Color(0xFF242228)

// Mono Ecosystem Light Palette
val MonoBgPrimaryLight = Color(0xFFFAFAFA)
val MonoBgSecondaryLight = Color(0xFFF2F2F2)
val MonoBgCardLight = Color(0xFFE9E9E9)
val MonoBgElevatedLight = Color(0xFFFFFFFF)
val MonoTextPrimaryLight = Color(0xFF101010)
val MonoTextSecondaryLight = Color(0xFF5C5C5C)
val MonoBorderLight = Color(0xFFD6D6D6)
val MonoAccentLight = Color(0xFF101010)
val MonoOnAccentLight = Color(0xFFFFFFFF)
val MonoPrivateTintLight = Color(0xFFE7E4EC)

// Subtle semantic status indicators (kept restrained for Mono aesthetic)
val MonoShieldActive = Color(0xFFE0E0E0)
val MonoWarningMuted = Color(0xFFD4A373)
val MonoErrorMuted = Color(0xFFCF6679)

@Immutable
data class MonoPalette(
    val bgPrimary: Color,
    val bgSecondary: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val privateSurface: Color,
    val isDark: Boolean,
)

val DarkMonoPalette = MonoPalette(
    bgPrimary = MonoBgPrimaryDark,
    bgSecondary = MonoBgSecondaryDark,
    bgCard = MonoBgCardDark,
    bgElevated = MonoBgElevatedDark,
    textPrimary = MonoTextPrimaryDark,
    textSecondary = MonoTextSecondaryDark,
    border = MonoBorderDark,
    accent = MonoAccentDark,
    onAccent = MonoOnAccentDark,
    privateSurface = MonoPrivateTintDark,
    isDark = true,
)

val LightMonoPalette = MonoPalette(
    bgPrimary = MonoBgPrimaryLight,
    bgSecondary = MonoBgSecondaryLight,
    bgCard = MonoBgCardLight,
    bgElevated = MonoBgElevatedLight,
    textPrimary = MonoTextPrimaryLight,
    textSecondary = MonoTextSecondaryLight,
    border = MonoBorderLight,
    accent = MonoAccentLight,
    onAccent = MonoOnAccentLight,
    privateSurface = MonoPrivateTintLight,
    isDark = false,
)
