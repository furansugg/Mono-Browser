package com.example.browser.overlays

import java.util.Locale
import kotlin.math.abs

enum class OverlayCategory(val label: String, val emoji: String) {
    NOTES_READING("Notes & Reading", "📝"),
    TIME_FOCUS("Time & Focus", "⏱️"),
    QUICK_UTILITIES("Quick Utilities", "🛠️"),
}

enum class OverlayToolId(
    val number: Int,
    val title: String,
    val subtitle: String,
    val category: OverlayCategory,
) {
    // 1–10: Notes & Reading
    STICKY_NOTE(1, "Quick Sticky Note", "Write & pin notes right on the page", OverlayCategory.NOTES_READING),
    HIGHLIGHTS_PANEL(2, "Highlights Panel", "Highlight & list saved page text", OverlayCategory.NOTES_READING),
    BOOKMARK_FLOATER(3, "Bookmark Floater", "Save current page in one click", OverlayCategory.NOTES_READING),
    LINK_BIN(4, "Link Bin", "Collect & save links for later", OverlayCategory.NOTES_READING),
    PAGE_OUTLINE(5, "Page Outline", "Jump to any heading instantly", OverlayCategory.NOTES_READING),
    FONT_RESIZER(6, "Font Resizer", "Resize text without reloading", OverlayCategory.NOTES_READING),
    DARK_MODE_TOGGLE(7, "Dark Mode Toggle", "Switch page dark/light anytime", OverlayCategory.NOTES_READING),
    READING_RULER(8, "Reading Ruler", "Highlight one line at a time", OverlayCategory.NOTES_READING),
    WORD_COUNTER(9, "Word Counter", "Count words on page or selection", OverlayCategory.NOTES_READING),
    PIN_SNIPPET(10, "Pin Snippet", "Save text quotes from the page", OverlayCategory.NOTES_READING),

    // 11–20: Time & Focus
    POMODORO_TIMER(11, "Pomodoro Timer", "25m work / 5m break timer", OverlayCategory.TIME_FOCUS),
    STOPWATCH(12, "Stopwatch", "Floating stopwatch with laps", OverlayCategory.TIME_FOCUS),
    COUNTDOWN(13, "Countdown", "Deadline timer with presets", OverlayCategory.TIME_FOCUS),
    TIME_TRACKER(14, "Time Tracker", "Log time spent per website", OverlayCategory.TIME_FOCUS),
    DATE_AND_DAY(15, "Date & Day", "Quick floating calendar", OverlayCategory.TIME_FOCUS),
    SESSION_COUNTER(16, "Session Counter", "Track tabs & pages opened", OverlayCategory.TIME_FOCUS),
    DISTRACTION_REMINDER(17, "Distraction Reminder", "Gentle note on distracting sites", OverlayCategory.TIME_FOCUS),
    TAB_COUNTER(18, "Tab Counter", "Open tab counts & quick jump", OverlayCategory.TIME_FOCUS),
    QUICK_ALARM(19, "Quick Alarm", "Set a quick reminder alert", OverlayCategory.TIME_FOCUS),
    PROGRESS_TRACKER(20, "Progress Tracker", "Manual checklist for finished tasks", OverlayCategory.TIME_FOCUS),

    // 21–30: Quick Utilities
    FLOATING_CALCULATOR(21, "Floating Calculator", "Basic math anywhere", OverlayCategory.QUICK_UTILITIES),
    UNIT_CONVERTER(22, "Unit Converter", "Length, weight, temp, currency", OverlayCategory.QUICK_UTILITIES),
    COLOR_PICKER(23, "Color Picker", "Tap any spot for Hex & RGB", OverlayCategory.QUICK_UTILITIES),
    QR_GENERATOR(24, "QR Generator", "Turn current URL into QR code", OverlayCategory.QUICK_UTILITIES),
    CLIPBOARD_PAD(25, "Clipboard Pad", "Save text snippets copied often", OverlayCategory.QUICK_UTILITIES),
    SCROLL_CONTROLS(26, "Scroll To Top/Bottom", "One-click floating scroll pills", OverlayCategory.QUICK_UTILITIES),
    PAGE_ZOOM(27, "Page Zoom Slider", "Zoom page smoothly 50%–200%", OverlayCategory.QUICK_UTILITIES),
    CLEAR_CACHE(28, "Clear Cache Button", "Quick refresh & clean page", OverlayCategory.QUICK_UTILITIES),
    EXTERNAL_LINK_WARNING(29, "External Link Warning", "Warn before leaving current site", OverlayCategory.QUICK_UTILITIES),
    CUSTOM_SHORTCUTS(30, "Custom Shortcuts", "Quick-key actions overlay", OverlayCategory.QUICK_UTILITIES),
}

data class StickyNoteItem(
    val id: String,
    val urlKey: String,
    val title: String,
    val body: String,
    val colorIndex: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class HighlightItem(
    val id: String,
    val urlKey: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class LinkBinItem(
    val id: String,
    val title: String,
    val url: String,
    val addedAt: Long = System.currentTimeMillis(),
)

data class PinnedSnippetItem(
    val id: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val content: String,
    val pinnedAt: Long = System.currentTimeMillis(),
)

data class TaskChecklistItem(
    val id: String,
    val text: String,
    val done: Boolean = false,
)

enum class ShortcutActionType(val label: String) {
    NEW_TAB("New Tab"),
    RELOAD("Reload Page"),
    GO_BACK("Go Back"),
    SCROLL_TOP("Scroll Top"),
    SCROLL_BOTTOM("Scroll Bottom"),
    TOGGLE_PAGE_DARK("Page Dark Mode"),
    OPEN_READER("Reader Mode"),
    CLEAR_CACHE("Clean Reload"),
}

data class CustomKeyShortcut(
    val id: String,
    val keyCombo: String,
    val action: ShortcutActionType,
)

data class QuickAlarmItem(
    val id: String,
    val label: String,
    val triggerAtMillis: Long,
    val fired: Boolean = false,
)

data class WordCountSnapshot(
    val pageWords: Int = 0,
    val pageChars: Int = 0,
    val selectionWords: Int = 0,
    val selectionChars: Int = 0,
) {
    val estimatedReadMinutes: Int get() = ((pageWords + 199) / 200).coerceAtLeast(if (pageWords > 0) 1 else 0)
}

data class PickedColorInfo(
    val hex: String,
    val rgb: String,
    val tagLabel: String = "Element",
)

data class OverlayRuntimeState(
    val hubOpen: Boolean = false,
    val activeTool: OverlayToolId? = null,
    val minimized: Boolean = false,
    val stickyNotes: List<StickyNoteItem> = emptyList(),
    val highlights: List<HighlightItem> = emptyList(),
    val linkBin: List<LinkBinItem> = emptyList(),
    val pinnedSnippets: List<PinnedSnippetItem> = emptyList(),
    val clipboardPad: List<String> = emptyList(),
    val tasks: List<TaskChecklistItem> = emptyList(),
    val distractionHosts: Set<String> = setOf("youtube.com", "reddit.com", "tiktok.com", "instagram.com", "x.com"),
    val activeDistractionAlertHost: String? = null,
    val siteSecondsMap: Map<String, Long> = emptyMap(),
    val sessionTabsOpened: Int = 0,
    val sessionPagesVisited: Int = 0,
    // Active page cosmetic tool state
    val fontScalePercent: Int = 100,
    val pageZoomPercent: Int = 100,
    val pageDarkActive: Boolean = false,
    val readingRulerActive: Boolean = false,
    val readingRulerTopPercent: Int = 45,
    val readingRulerHeightPx: Int = 44,
    val externalLinkWarningActive: Boolean = false,
    val wordCount: WordCountSnapshot = WordCountSnapshot(),
    val pickedColor: PickedColorInfo? = null,
    val pagePaletteHex: List<String> = emptyList(),
    val colorPickerArmed: Boolean = false,
    // Timers
    val pomodoroWorkMode: Boolean = true,
    val pomodoroRemainingSec: Int = 25 * 60,
    val pomodoroRunning: Boolean = false,
    val pomodoroCompletedCount: Int = 0,
    val stopwatchElapsedMs: Long = 0L,
    val stopwatchRunning: Boolean = false,
    val stopwatchLaps: List<Long> = emptyList(),
    val countdownTotalSec: Int = 5 * 60,
    val countdownRemainingSec: Int = 5 * 60,
    val countdownRunning: Boolean = false,
    val countdownFinishedAlert: Boolean = false,
    val alarms: List<QuickAlarmItem> = emptyList(),
    val firedAlarmBanner: QuickAlarmItem? = null,
    val customShortcuts: List<CustomKeyShortcut> = defaultShortcuts(),
) {
    companion object {
        fun defaultShortcuts(): List<CustomKeyShortcut> = listOf(
            CustomKeyShortcut("sc_1", "Alt + N", ShortcutActionType.NEW_TAB),
            CustomKeyShortcut("sc_2", "Alt + R", ShortcutActionType.RELOAD),
            CustomKeyShortcut("sc_3", "Alt + Left", ShortcutActionType.GO_BACK),
            CustomKeyShortcut("sc_4", "Alt + Up", ShortcutActionType.SCROLL_TOP),
            CustomKeyShortcut("sc_5", "Alt + D", ShortcutActionType.TOGGLE_PAGE_DARK),
            CustomKeyShortcut("sc_6", "Alt + M", ShortcutActionType.OPEN_READER),
        )
    }
}

object OverlayCalculatorMath {
    fun evaluate(raw: String): String {
        val cleaned = raw.trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace(" ", "")
        if (cleaned.isEmpty()) return "0"
        return runCatching {
            val parser = object {
                var pos = -1
                var ch = 0
                fun nextChar() {
                    pos++
                    ch = if (pos < cleaned.length) cleaned[pos].code else -1
                }
                fun eat(charToEat: Int): Boolean {
                    while (ch == ' '.code) nextChar()
                    if (ch == charToEat) {
                        nextChar()
                        return true
                    }
                    return false
                }
                fun parse(): Double {
                    nextChar()
                    val x = parseExpression()
                    if (pos < cleaned.length) error("Unexpected char")
                    return x
                }
                fun parseExpression(): Double {
                    var x = parseTerm()
                    while (true) {
                        x = when {
                            eat('+'.code) -> x + parseTerm()
                            eat('-'.code) -> x - parseTerm()
                            else -> return x
                        }
                    }
                }
                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        x = when {
                            eat('*'.code) -> x * parseFactor()
                            eat('/'.code) -> {
                                val d = parseFactor()
                                if (d == 0.0) error("Divide by zero")
                                x / d
                            }
                            eat('%'.code) -> x % parseFactor()
                            else -> return x
                        }
                    }
                }
                fun parseFactor(): Double {
                    if (eat('+'.code)) return parseFactor()
                    if (eat('-'.code)) return -parseFactor()
                    val startPos = pos
                    val x: Double
                    if (eat('('.code)) {
                        x = parseExpression()
                        if (!eat(')'.code)) error("Missing )")
                    } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                        while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                        x = cleaned.substring(startPos, pos).toDouble()
                    } else {
                        error("Unexpected")
                    }
                    return x
                }
            }
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) return "Error"
            if (abs(value - value.toLong().toDouble()) < 1e-10) {
                value.toLong().toString()
            } else {
                String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
            }
        }.getOrDefault("Error")
    }
}

enum class UnitCategory(val label: String) {
    LENGTH("Length"),
    WEIGHT("Weight"),
    TEMPERATURE("Temp"),
    CURRENCY("Currency (Offline Ref)"),
}

object OverlayUnitConverter {
    val lengthUnits = mapOf(
        "m" to 1.0,
        "km" to 1000.0,
        "cm" to 0.01,
        "mm" to 0.001,
        "mi" to 1609.344,
        "yd" to 0.9144,
        "ft" to 0.3048,
        "in" to 0.0254,
    )

    val weightUnits = mapOf(
        "kg" to 1.0,
        "g" to 0.001,
        "mg" to 0.000001,
        "lb" to 0.45359237,
        "oz" to 0.028349523125,
    )

    val tempUnits = listOf("°C", "°F", "K")

    // Offline reference exchange rates relative to 1 USD
    val currencyRatesUsdBase = mapOf(
        "USD" to 1.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "JPY" to 153.5,
        "CAD" to 1.39,
        "AUD" to 1.53,
        "INR" to 84.4,
        "KRW" to 1395.0,
        "CNY" to 7.24,
    )

    fun unitsFor(category: UnitCategory): List<String> = when (category) {
        UnitCategory.LENGTH -> lengthUnits.keys.toList()
        UnitCategory.WEIGHT -> weightUnits.keys.toList()
        UnitCategory.TEMPERATURE -> tempUnits
        UnitCategory.CURRENCY -> currencyRatesUsdBase.keys.toList()
    }

    fun convert(category: UnitCategory, value: Double, from: String, to: String): Double {
        return when (category) {
            UnitCategory.LENGTH -> {
                val baseMeters = value * (lengthUnits[from] ?: 1.0)
                baseMeters / (lengthUnits[to] ?: 1.0)
            }
            UnitCategory.WEIGHT -> {
                val baseKg = value * (weightUnits[from] ?: 1.0)
                baseKg / (weightUnits[to] ?: 1.0)
            }
            UnitCategory.TEMPERATURE -> {
                val celsius = when (from) {
                    "°F" -> (value - 32.0) * 5.0 / 9.0
                    "K" -> value - 273.15
                    else -> value
                }
                when (to) {
                    "°F" -> celsius * 9.0 / 5.0 + 32.0
                    "K" -> celsius + 273.15
                    else -> celsius
                }
            }
            UnitCategory.CURRENCY -> {
                val usd = value / (currencyRatesUsdBase[from] ?: 1.0)
                usd * (currencyRatesUsdBase[to] ?: 1.0)
            }
        }
    }
}
