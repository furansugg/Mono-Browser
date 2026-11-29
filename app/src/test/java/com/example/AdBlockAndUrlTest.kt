package com.example

import com.example.browser.adblock.DefaultFilterLists
import com.example.browser.adblock.EasyListRuleParser
import com.example.browser.adblock.FilterCategory
import com.example.browser.adblock.ParsedFilterLine
import com.example.browser.adblock.ResourceType
import com.example.browser.bookmarks.BookmarkHtmlCodec
import com.example.browser.downloads.formatByteCount
import com.example.browser.extensions.AddonKind
import com.example.browser.extensions.MonoAddonRegistry
import com.example.browser.overlays.OverlayCalculatorMath
import com.example.browser.overlays.OverlayCategory
import com.example.browser.overlays.OverlayToolId
import com.example.browser.overlays.OverlayUnitConverter
import com.example.browser.overlays.UnitCategory
import com.example.browser.privacy.PrivacyUrlSanitizer
import com.example.browser.storage.BookmarkEntity
import com.example.browser.storage.SearchEnginePreset
import com.example.browser.tabs.DefaultWorkspaces
import com.example.browser.translate.TranslateLanguage
import com.example.ui.theme.BuiltInMonoThemes
import com.example.ui.theme.MonoThemeDefinition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBlockAndUrlTest {

    @Test
    fun `easylist parser parses domain anchors exceptions options and cosmetic rules`() {
        val network = EasyListRuleParser.parseLine("||doubleclick.net^", FilterCategory.AD)
        assertTrue(network is ParsedFilterLine.Network)
        assertEquals("doubleclick.net", (network as ParsedFilterLine.Network).rule.domainAnchor)

        val thirdParty = EasyListRuleParser.parseLine("||pubmatic.com^\$third-party", FilterCategory.AD)
        assertTrue((thirdParty as ParsedFilterLine.Network).rule.thirdPartyOnly)

        val scriptRule = EasyListRuleParser.parseLine("/analytics.js\$script", FilterCategory.TRACKER)
        assertTrue(ResourceType.SCRIPT in (scriptRule as ParsedFilterLine.Network).rule.resourceTypes)

        val exception = EasyListRuleParser.parseLine("@@||trusted.example.com^", FilterCategory.AD)
        assertTrue((exception as ParsedFilterLine.Network).rule.isException)

        val cosmetic = EasyListRuleParser.parseLine("##.sponsored-banner", FilterCategory.AD)
        assertTrue(cosmetic is ParsedFilterLine.Cosmetic)
        assertEquals(".sponsored-banner", (cosmetic as ParsedFilterLine.Cosmetic).rule.selector)

        val comment = EasyListRuleParser.parseLine("! EasyList comment", FilterCategory.AD)
        assertEquals(ParsedFilterLine.Ignore, comment)
    }

    @Test
    fun `built in filter lists parse cleanly with substantial coverage`() {
        val parsedAds = DefaultFilterLists.EASYLIST_RULES.count {
            EasyListRuleParser.parseLine(it, FilterCategory.AD) is ParsedFilterLine.Network
        }
        val parsedTrackers = DefaultFilterLists.EASYPRIVACY_RULES.count {
            EasyListRuleParser.parseLine(it, FilterCategory.TRACKER) is ParsedFilterLine.Network
        }
        val parsedCosmetics = DefaultFilterLists.COSMETIC_RULES.count {
            EasyListRuleParser.parseLine(it, FilterCategory.AD) is ParsedFilterLine.Cosmetic
        }
        assertTrue(parsedAds >= 100)
        assertTrue(parsedTrackers >= 90)
        assertTrue(parsedCosmetics >= 20)
    }

    @Test
    fun `download byte formatter and search presets behave accurately`() {
        assertEquals("512 B", formatByteCount(512L))
        assertEquals("1.5 KB", formatByteCount(1536L))
        assertEquals("2.0 MB", formatByteCount(2L * 1024L * 1024L))
        assertEquals(SearchEnginePreset.DUCKDUCKGO, SearchEnginePreset.fromId("duckduckgo"))
        assertEquals(SearchEnginePreset.BRAVE, SearchEnginePreset.fromId("brave"))
    }

    @Test
    fun `url sanitizer strips tracking parameters and unwraps redirects`() {
        val dirty = "https://example.com/article?id=42&utm_source=news&utm_medium=email&fbclid=abc123&gclid=xyz"
        val cleaned = PrivacyUrlSanitizer.stripTrackingParameters(dirty)
        assertEquals("https://example.com/article?id=42", cleaned.cleanedUrl)
        assertEquals(4, cleaned.strippedCount)

        val wrapped = "https://www.google.com/url?q=https%3A%2F%2Fmonobrowser.org%2Fdocs&sa=U"
        assertEquals("https://monobrowser.org/docs", PrivacyUrlSanitizer.unwrapRedirectAndAmp(wrapped))

        val amp = "https://example.com/story/amp/"
        assertEquals("https://example.com/story", PrivacyUrlSanitizer.unwrapRedirectAndAmp(amp))
    }

    @Test
    fun `bookmark html codec roundtrips netscape html bookmarks`() {
        val original = listOf(
            BookmarkEntity(url = "https://duckduckgo.com", title = "DuckDuckGo & Search", createdAt = 1700000000000L),
            BookmarkEntity(url = "https://github.com/mono", title = "Mono <Repo>", createdAt = 1700000005000L),
        )
        val html = BookmarkHtmlCodec.exportToHtml(original)
        val imported = BookmarkHtmlCodec.importFromHtml(html)
        assertEquals(2, imported.size)
        assertEquals("https://duckduckgo.com", imported[0].url)
        assertEquals("DuckDuckGo & Search", imported[0].title)
        assertEquals("https://github.com/mono", imported[1].url)
        assertEquals("Mono <Repo>", imported[1].title)
    }

    @Test
    fun `mono addon registry exposes exactly 10 plugins and 10 extensions with unique ids`() {
        assertEquals(10, MonoAddonRegistry.PLUGINS.size)
        assertEquals(10, MonoAddonRegistry.EXTENSIONS.size)
        assertTrue(MonoAddonRegistry.PLUGINS.all { it.kind == AddonKind.PLUGIN && it.permissions.isNotEmpty() })
        assertTrue(MonoAddonRegistry.EXTENSIONS.all { it.kind == AddonKind.EXTENSION && it.permissions.isNotEmpty() })

        val allIds = (MonoAddonRegistry.PLUGINS + MonoAddonRegistry.EXTENSIONS).map { it.id }
        assertEquals(20, allIds.toSet().size)
    }

    @Test
    fun `built in themes include 8 presets and derive palettes with transparency`() {
        assertEquals(8, BuiltInMonoThemes.ALL.size)
        assertEquals(8, BuiltInMonoThemes.ALL.map { it.id }.toSet().size)
        assertEquals("Mono Light", BuiltInMonoThemes.findById("preset_mono_light")?.name)
        assertEquals("Mono Emerald", BuiltInMonoThemes.findById("preset_mono_emerald")?.name)

        val custom = MonoThemeDefinition(
            id = "custom_test",
            name = "Custom Slate",
            isBuiltIn = false,
            isDark = true,
            bgColor = 0xFF121212L,
            toolbarColor = 0xFF1C1C1CL,
            buttonColor = 0xFF282828L,
            accentColor = 0xFF34D399L,
            textColor = 0xFFFFFFFFL,
            interfaceTransparency = 0.72f,
            cornerRadiusDp = 18,
            blurIntensityDp = 12,
        )
        val transparentPalette = custom.toPalette(transparentPanels = true)
        val opaquePalette = custom.toPalette(transparentPanels = false)
        assertTrue(transparentPalette.bgSecondary.alpha < 0.75f)
        assertEquals(1.0f, opaquePalette.bgSecondary.alpha, 0.001f)
    }

    @Test
    fun `translate languages expose unique codes and fallback cleanly`() {
        assertTrue(TranslateLanguage.ALL.size >= 15)
        assertEquals(TranslateLanguage.ALL.size, TranslateLanguage.ALL.map { it.code }.toSet().size)
        assertEquals("Spanish", TranslateLanguage.findByCode("es").name)
        assertEquals("English", TranslateLanguage.findByCode("unknown_code").name)
    }

    @Test
    fun `default workspaces isolate ids per browser profile`() {
        val defaultList = DefaultWorkspaces.list("default")
        val billyList = DefaultWorkspaces.list("prof_billy")
        assertEquals("personal", DefaultWorkspaces.personalIdFor("default"))
        assertEquals("prof_billy_personal", DefaultWorkspaces.personalIdFor("prof_billy"))
        assertEquals(4, defaultList.size)
        assertEquals(4, billyList.size)
        assertTrue(billyList.all { it.profileId == "prof_billy" })
        assertNotEquals(defaultList.map { it.id }.toSet(), billyList.map { it.id }.toSet())
    }

    @Test
    fun `user agent sanitizer removes webview markers for sign in compatibility`() {
        val rawWebViewUa =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.200 Mobile Safari/537.36"
        val clean = com.example.browser.engine.ChromiumWebViewSession.sanitizeMobileUserAgent(rawWebViewUa)
        assertEquals(
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.200 Mobile Safari/537.36",
            clean,
        )
        assertEquals(
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.200 Safari/537.36",
            com.example.browser.engine.ChromiumWebViewSession.buildDesktopUserAgent(clean),
        )
    }

    @Test
    fun `overlay registry defines exactly 30 unique overlays across 3 categories`() {
        val all = OverlayToolId.entries
        assertEquals(30, all.size)
        assertEquals((1..30).toSet(), all.map { it.number }.toSet())
        assertEquals(10, all.count { it.category == OverlayCategory.NOTES_READING })
        assertEquals(10, all.count { it.category == OverlayCategory.TIME_FOCUS })
        assertEquals(10, all.count { it.category == OverlayCategory.QUICK_UTILITIES })
    }

    @Test
    fun `overlay calculator math and unit converter evaluate accurately`() {
        assertEquals("14", OverlayCalculatorMath.evaluate("2 + 3 * 4"))
        assertEquals("20", OverlayCalculatorMath.evaluate("(2 + 3) * 4"))
        assertEquals("2.5", OverlayCalculatorMath.evaluate("5 ÷ 2"))
        assertEquals("Error", OverlayCalculatorMath.evaluate("10 / 0"))

        assertEquals(1000.0, OverlayUnitConverter.convert(UnitCategory.LENGTH, 1.0, "km", "m"), 0.001)
        assertEquals(212.0, OverlayUnitConverter.convert(UnitCategory.TEMPERATURE, 100.0, "°C", "°F"), 0.01)
        assertEquals(273.15, OverlayUnitConverter.convert(UnitCategory.TEMPERATURE, 0.0, "°C", "K"), 0.01)
        assertEquals(100.0, OverlayUnitConverter.convert(UnitCategory.WEIGHT, 100000.0, "g", "kg"), 0.001)
        assertTrue(OverlayUnitConverter.convert(UnitCategory.CURRENCY, 10.0, "USD", "EUR") > 0.0)
    }
}

