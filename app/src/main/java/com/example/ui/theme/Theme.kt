package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

private val MonoDarkColorScheme = darkColorScheme(
    primary = MonoAccentDark,
    onPrimary = MonoOnAccentDark,
    primaryContainer = MonoBgElevatedDark,
    onPrimaryContainer = MonoTextPrimaryDark,
    secondary = MonoTextSecondaryDark,
    onSecondary = MonoBgPrimaryDark,
    secondaryContainer = MonoBgCardDark,
    onSecondaryContainer = MonoTextPrimaryDark,
    tertiary = MonoTextSecondaryDark,
    background = MonoBgPrimaryDark,
    onBackground = MonoTextPrimaryDark,
    surface = MonoBgSecondaryDark,
    onSurface = MonoTextPrimaryDark,
    surfaceVariant = MonoBgCardDark,
    onSurfaceVariant = MonoTextSecondaryDark,
    surfaceContainerLowest = MonoBgPrimaryDark,
    surfaceContainerLow = MonoBgSecondaryDark,
    surfaceContainer = MonoBgCardDark,
    surfaceContainerHigh = MonoBgElevatedDark,
    surfaceContainerHighest = MonoBgElevatedDark,
    outline = MonoBorderDark,
    outlineVariant = MonoBorderDark,
    error = MonoErrorMuted,
)

private val MonoLightColorScheme = lightColorScheme(
    primary = MonoAccentLight,
    onPrimary = MonoOnAccentLight,
    primaryContainer = MonoBgCardLight,
    onPrimaryContainer = MonoTextPrimaryLight,
    secondary = MonoTextSecondaryLight,
    onSecondary = MonoBgPrimaryLight,
    secondaryContainer = MonoBgSecondaryLight,
    onSecondaryContainer = MonoTextPrimaryLight,
    tertiary = MonoTextSecondaryLight,
    background = MonoBgPrimaryLight,
    onBackground = MonoTextPrimaryLight,
    surface = MonoBgSecondaryLight,
    onSurface = MonoTextPrimaryLight,
    surfaceVariant = MonoBgCardLight,
    onSurfaceVariant = MonoTextSecondaryLight,
    surfaceContainerLowest = MonoBgPrimaryLight,
    surfaceContainerLow = MonoBgSecondaryLight,
    surfaceContainer = MonoBgCardLight,
    surfaceContainerHigh = MonoBgElevatedLight,
    surfaceContainerHighest = MonoBgElevatedLight,
    outline = MonoBorderLight,
    outlineVariant = MonoBorderLight,
    error = MonoErrorMuted,
)

val MonoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

val LocalMonoPalette = staticCompositionLocalOf { DarkMonoPalette }

object MonoTheme {
    val palette: MonoPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalMonoPalette.current
}

@Composable
fun MonoBrowserTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkMonoPalette else LightMonoPalette
    val colorScheme = if (useDark) MonoDarkColorScheme else MonoLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalMonoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MonoTypography,
            shapes = MonoShapes,
            content = content,
        )
    }
}
