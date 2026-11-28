package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.json.JSONArray
import org.json.JSONObject

// Mono Ecosystem Dark Palette Defaults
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

// Mono Ecosystem Light Palette Defaults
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

// Subtle semantic status indicators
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

data class MonoThemeDefinition(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = false,
    val isDark: Boolean = true,
    val bgColor: Long = 0xFF101010L,
    val toolbarColor: Long = 0xFF181818L,
    val buttonColor: Long = 0xFF222222L,
    val accentColor: Long = 0xFFFFFFFFL,
    val textColor: Long = 0xFFFFFFFFL,
    val interfaceTransparency: Float = 1.0f,
    val cornerRadiusDp: Int = 14,
    val blurIntensityDp: Int = 0,
) {
    fun toPalette(transparentPanels: Boolean): MonoPalette {
        val bg = Color(bgColor)
        val toolbar = Color(toolbarColor)
        val card = Color(buttonColor)
        val accent = Color(accentColor)
        val text = Color(textColor)
        val alpha = if (transparentPanels) interfaceTransparency.coerceIn(0.45f, 1.0f) else 1.0f

        val elevated = if (isDark) {
            Color(
                red = (card.red + 0.05f).coerceAtMost(1f),
                green = (card.green + 0.05f).coerceAtMost(1f),
                blue = (card.blue + 0.05f).coerceAtMost(1f),
                alpha = alpha,
            )
        } else {
            Color(
                red = (card.red + 0.06f).coerceAtMost(1f),
                green = (card.green + 0.06f).coerceAtMost(1f),
                blue = (card.blue + 0.06f).coerceAtMost(1f),
                alpha = alpha,
            )
        }
        val secondaryText = text.copy(alpha = if (isDark) 0.68f else 0.65f)
        val borderColor = if (isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.Black.copy(alpha = 0.14f)
        }
        val onAccentColor = if (accent.luminance() > 0.5f) Color(0xFF101010) else Color(0xFFFFFFFF)
        val privateBg = if (isDark) Color(0xFF211E28) else Color(0xFFE7E4EC)

        return MonoPalette(
            bgPrimary = bg,
            bgSecondary = toolbar.copy(alpha = alpha),
            bgCard = card.copy(alpha = alpha),
            bgElevated = elevated,
            textPrimary = text,
            textSecondary = secondaryText,
            border = borderColor,
            accent = accent,
            onAccent = onAccentColor,
            privateSurface = privateBg,
            isDark = isDark,
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("isBuiltIn", isBuiltIn)
        put("isDark", isDark)
        put("bgColor", bgColor)
        put("toolbarColor", toolbarColor)
        put("buttonColor", buttonColor)
        put("accentColor", accentColor)
        put("textColor", textColor)
        put("interfaceTransparency", interfaceTransparency.toDouble())
        put("cornerRadiusDp", cornerRadiusDp)
        put("blurIntensityDp", blurIntensityDp)
    }

    companion object {
        fun fromJson(obj: JSONObject): MonoThemeDefinition = MonoThemeDefinition(
            id = obj.optString("id", "custom_${System.currentTimeMillis()}"),
            name = obj.optString("name", "Custom Theme"),
            isBuiltIn = obj.optBoolean("isBuiltIn", false),
            isDark = obj.optBoolean("isDark", true),
            bgColor = obj.optLong("bgColor", 0xFF101010L),
            toolbarColor = obj.optLong("toolbarColor", 0xFF181818L),
            buttonColor = obj.optLong("buttonColor", 0xFF222222L),
            accentColor = obj.optLong("accentColor", 0xFFFFFFFFL),
            textColor = obj.optLong("textColor", 0xFFFFFFFFL),
            interfaceTransparency = obj.optDouble("interfaceTransparency", 1.0).toFloat().coerceIn(0.45f, 1.0f),
            cornerRadiusDp = obj.optInt("cornerRadiusDp", 14).coerceIn(0, 28),
            blurIntensityDp = obj.optInt("blurIntensityDp", 0).coerceIn(0, 24),
        )

        fun listToJsonString(list: List<MonoThemeDefinition>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJsonString(raw: String?): List<MonoThemeDefinition> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        add(fromJson(arr.getJSONObject(i)))
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

object BuiltInMonoThemes {
    val ALL: List<MonoThemeDefinition> = listOf(
        MonoThemeDefinition(
            id = "preset_mono_black",
            name = "Mono Black",
            isBuiltIn = true,
            isDark = true,
            bgColor = 0xFF000000L,
            toolbarColor = 0xFF101010L,
            buttonColor = 0xFF1B1B1BL,
            accentColor = 0xFFFFFFFFL,
            textColor = 0xFFFFFFFFL,
        ),
        MonoThemeDefinition(
            id = "preset_mono_graphite",
            name = "Mono Graphite",
            isBuiltIn = true,
            isDark = true,
            bgColor = 0xFF141416L,
            toolbarColor = 0xFF1D1D20L,
            buttonColor = 0xFF27272BL,
            accentColor = 0xFFD4D4D8L,
            textColor = 0xFFF4F4F5L,
        ),
        MonoThemeDefinition(
            id = "preset_mono_light",
            name = "Mono Light",
            isBuiltIn = true,
            isDark = false,
            bgColor = 0xFFFAFAFAL,
            toolbarColor = 0xFFF2F2F2L,
            buttonColor = 0xFFE6E6E6L,
            accentColor = 0xFF101010L,
            textColor = 0xFF101010L,
        ),
        MonoThemeDefinition(
            id = "preset_mono_midnight",
            name = "Mono Midnight",
            isBuiltIn = true,
            isDark = true,
            bgColor = 0xFF0A0F1CL,
            toolbarColor = 0xFF111A2EL,
            buttonColor = 0xFF1A2642L,
            accentColor = 0xFF60A5FAL,
            textColor = 0xFFF1F5F9L,
        ),
        MonoThemeDefinition(
            id = "preset_mono_emerald",
            name = "Mono Emerald",
            isBuiltIn = true,
            isDark = true,
            bgColor = 0xFF080D0BL,
            toolbarColor = 0xFF101A15L,
            buttonColor = 0xFF182720L,
            accentColor = 0xFF34D399L,
            textColor = 0xFFECFDF5L,
        ),
        MonoThemeDefinition(
            id = "preset_mono_violet",
            name = "Mono Violet",
            isBuiltIn = true,
            isDark = true,
            bgColor = 0xFF0F0C17L,
            toolbarColor = 0xFF181326L,
            buttonColor = 0xFF231C36L,
            accentColor = 0xFFA78BFAL,
            textColor = 0xFFF5F3FFL,
        ),
        MonoThemeDefinition(
            id = "preset_mono_crimson",
            name = "Mono Crimson",
            isBuiltIn = true,
            isDark = true,
            bgColor = 0xFF140D0FL,
            toolbarColor = 0xFF1F1418L,
            buttonColor = 0xFF2B1C21L,
            accentColor = 0xFFF87171L,
            textColor = 0xFFFEF2F2L,
        ),
        MonoThemeDefinition(
            id = "preset_mono_sandstone",
            name = "Mono Sandstone",
            isBuiltIn = true,
            isDark = false,
            bgColor = 0xFFF5EFE6L,
            toolbarColor = 0xFFECE2D3L,
            buttonColor = 0xFFE2D4C0L,
            accentColor = 0xFF8C5E3CL,
            textColor = 0xFF2E2218L,
        ),
    )

    val DEFAULT = ALL.first()

    fun findById(id: String): MonoThemeDefinition? = ALL.firstOrNull { it.id == id }
}
