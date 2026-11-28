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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

enum class ToolbarAppearance(val label: String) {
    SOLID("Solid"),
    TRANSLUCENT("Translucent"),
    FLOATING_PILL("Floating Pill"),
}

enum class IconStyleMode(val label: String) {
    MONOCHROME("Monochrome"),
    COLORED("Colored Accent"),
}

enum class ButtonShapeStyle(val label: String, val cornerDp: Int) {
    SHARP("Sharp", 4),
    ROUNDED("Rounded", 12),
    PILL("Pill", 24),
}

enum class UiSpacingDensity(val label: String, val scale: Float) {
    COMPACT("Compact", 0.85f),
    BALANCED("Balanced", 1.0f),
    SPACIOUS("Spacious", 1.2f),
}

@Immutable
data class MonoUiConfig(
    val toolbarAppearance: ToolbarAppearance = ToolbarAppearance.SOLID,
    val iconStyle: IconStyleMode = IconStyleMode.MONOCHROME,
    val fontScale: Float = 1.0f,
    val buttonShape: ButtonShapeStyle = ButtonShapeStyle.ROUNDED,
    val spacingDensity: UiSpacingDensity = UiSpacingDensity.BALANCED,
    val transparentPanels: Boolean = false,
    val interfaceTransparency: Float = 1.0f,
    val cornerRadiusDp: Int = 14,
    val blurIntensityDp: Int = 0,
) {
    val effectiveCornerDp: Dp
        get() = when (buttonShape) {
            ButtonShapeStyle.SHARP -> 4.dp
            ButtonShapeStyle.PILL -> 24.dp
            ButtonShapeStyle.ROUNDED -> cornerRadiusDp.coerceIn(0, 28).dp
        }
}

val LocalMonoPalette = staticCompositionLocalOf { DarkMonoPalette }
val LocalMonoUiConfig = staticCompositionLocalOf { MonoUiConfig() }

object MonoTheme {
    val palette: MonoPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalMonoPalette.current

    val uiConfig: MonoUiConfig
        @Composable
        @ReadOnlyComposable
        get() = LocalMonoUiConfig.current

    @Composable
    @ReadOnlyComposable
    fun iconTint(isPrimary: Boolean = true): Color {
        val p = palette
        return if (uiConfig.iconStyle == IconStyleMode.COLORED && isPrimary) {
            p.accent
        } else if (isPrimary) {
            p.textPrimary
        } else {
            p.textSecondary
        }
    }
}

@Composable
fun MonoBrowserTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    activeTheme: MonoThemeDefinition? = null,
    uiConfig: MonoUiConfig = MonoUiConfig(),
    content: @Composable () -> Unit,
) {
    val resolvedTheme = activeTheme ?: when (themeMode) {
        ThemeMode.LIGHT -> BuiltInMonoThemes.findById("preset_mono_light")!!
        ThemeMode.DARK -> BuiltInMonoThemes.DEFAULT
        ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) BuiltInMonoThemes.DEFAULT else BuiltInMonoThemes.findById("preset_mono_light")!!
    }

    val useDark = when {
        activeTheme != null && activeTheme.id != "preset_mono_black" && activeTheme.id != "preset_mono_light" -> resolvedTheme.isDark
        themeMode == ThemeMode.LIGHT -> false
        themeMode == ThemeMode.DARK -> resolvedTheme.isDark
        else -> !isSystemInDarkTheme()
    }
    // Wait: if activeTheme is explicitly chosen (e.g., Mono Light or Mono Black or custom), honor resolvedTheme.isDark!
    // Only let SYSTEM override default Mono Black <-> Mono Light when using the system mode with default theme.
    val finalTheme = if (themeMode == ThemeMode.SYSTEM &&
        (resolvedTheme.id == "preset_mono_black" || resolvedTheme.id == "preset_mono_light")
    ) {
        if (isSystemInDarkTheme()) BuiltInMonoThemes.DEFAULT else BuiltInMonoThemes.findById("preset_mono_light")!!
    } else {
        resolvedTheme
    }

    val finalDark = finalTheme.isDark
    val effectiveUiConfig = uiConfig.copy(
        interfaceTransparency = finalTheme.interfaceTransparency,
        cornerRadiusDp = finalTheme.cornerRadiusDp,
        blurIntensityDp = finalTheme.blurIntensityDp,
    )
    val palette = finalTheme.toPalette(transparentPanels = effectiveUiConfig.transparentPanels)

    val colorScheme = if (finalDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.bgElevated,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.textSecondary,
            onSecondary = palette.bgPrimary,
            secondaryContainer = palette.bgCard,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.accent,
            background = palette.bgPrimary,
            onBackground = palette.textPrimary,
            surface = palette.bgSecondary,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgCard,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.bgPrimary,
            surfaceContainerLow = palette.bgSecondary,
            surfaceContainer = palette.bgCard,
            surfaceContainerHigh = palette.bgElevated,
            surfaceContainerHighest = palette.bgElevated,
            outline = palette.border,
            outlineVariant = palette.border,
            error = MonoErrorMuted,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.bgCard,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.textSecondary,
            onSecondary = palette.bgPrimary,
            secondaryContainer = palette.bgSecondary,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.accent,
            background = palette.bgPrimary,
            onBackground = palette.textPrimary,
            surface = palette.bgSecondary,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgCard,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.bgPrimary,
            surfaceContainerLow = palette.bgSecondary,
            surfaceContainer = palette.bgCard,
            surfaceContainerHigh = palette.bgElevated,
            surfaceContainerHighest = palette.bgElevated,
            outline = palette.border,
            outlineVariant = palette.border,
            error = MonoErrorMuted,
        )
    }

    val baseRadius = effectiveUiConfig.effectiveCornerDp.value
    val dynamicShapes = Shapes(
        extraSmall = RoundedCornerShape((baseRadius * 0.45f).dp),
        small = RoundedCornerShape((baseRadius * 0.72f).dp),
        medium = RoundedCornerShape(baseRadius.dp),
        large = RoundedCornerShape((baseRadius * 1.4f).coerceAtMost(28f).dp),
        extraLarge = RoundedCornerShape((baseRadius * 1.8f).coerceAtMost(32f).dp),
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !finalDark
                    isAppearanceLightNavigationBars = !finalDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalMonoPalette provides palette,
        LocalMonoUiConfig provides effectiveUiConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledMonoTypography(effectiveUiConfig.fontScale),
            shapes = dynamicShapes,
            content = content,
        )
    }
}
