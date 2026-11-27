package com.example.browser.extensions

import com.example.browser.storage.BrowserPreferencesState

enum class AddonKind {
    PLUGIN,
    EXTENSION,
}

enum class AddonPermission(val label: String) {
    DOM_READ("Read Page DOM"),
    DOM_STYLE("Inject CSS / Modify Layout"),
    NETWORK_HEADERS("Filter Request Headers"),
    ENGINE_POLICY("Override Engine Policy"),
    LOCAL_TELEMETRY("Local Page Timing Only"),
}

data class MonoAddonDescriptor(
    val id: String,
    val kind: AddonKind,
    val name: String,
    val category: String,
    val description: String,
    val permissions: List<AddonPermission>,
    val version: String = "1.0",
)

data class TocHeading(
    val level: Int,
    val text: String,
    val index: Int,
)

object MonoAddonRegistry {

    // 10 Built-in Optional Mono Plugins (Engine & Protocol Level)
    val PLUGINS: List<MonoAddonDescriptor> = listOf(
        MonoAddonDescriptor(
            id = "plugin_cookie_banner",
            kind = AddonKind.PLUGIN,
            name = "Cookie Banner Auto-Dismiss",
            category = "Privacy",
            description = "Clicks 'Reject All' / 'Necessary Only' on common GDPR banners and hides lingering consent overlays.",
            permissions = listOf(AddonPermission.DOM_READ, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "plugin_amp_declutter",
            kind = AddonKind.PLUGIN,
            name = "AMP & Redirect De-Clutterer",
            category = "Clean Web",
            description = "Unwraps Google/Facebook/Reddit redirect wrappers and normalizes /amp URLs to canonical pages.",
            permissions = listOf(AddonPermission.ENGINE_POLICY),
        ),
        MonoAddonDescriptor(
            id = "plugin_referrer_stripper",
            kind = AddonKind.PLUGIN,
            name = "Referrer Stripper",
            category = "Privacy",
            description = "Omits Referer headers on outbound navigations and enforces no-referrer meta policy.",
            permissions = listOf(AddonPermission.NETWORK_HEADERS, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "plugin_webrtc_guard",
            kind = AddonKind.PLUGIN,
            name = "WebRTC IP Leak Guard",
            category = "Security",
            description = "Disables RTCPeerConnection and RTCDataChannel in JS to block local/VPN IP leaks.",
            permissions = listOf(AddonPermission.ENGINE_POLICY),
        ),
        MonoAddonDescriptor(
            id = "plugin_auto_reader_hint",
            kind = AddonKind.PLUGIN,
            name = "Auto-Reader Detector",
            category = "Reading",
            description = "Detects long-form articles (>400 words) and surfaces a one-tap Reader Mode pill.",
            permissions = listOf(AddonPermission.DOM_READ),
        ),
        MonoAddonDescriptor(
            id = "plugin_external_app_block",
            kind = AddonKind.PLUGIN,
            name = "Strict External App Blocker",
            category = "Control",
            description = "Silently blocks intent://, market://, and app-handoff prompts without leaving Mono.",
            permissions = listOf(AddonPermission.ENGINE_POLICY),
        ),
        MonoAddonDescriptor(
            id = "plugin_autoplay_blocker",
            kind = AddonKind.PLUGIN,
            name = "Media Autoplay Blocker",
            category = "Performance",
            description = "Pauses auto-playing video and audio streams until you tap play.",
            permissions = listOf(AddonPermission.ENGINE_POLICY, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "plugin_perf_hud",
            kind = AddonKind.PLUGIN,
            name = "Page Load & Request Meter",
            category = "Diagnostics",
            description = "Measures local page load milliseconds and subresource request counts per tab.",
            permissions = listOf(AddonPermission.LOCAL_TELEMETRY),
        ),
        MonoAddonDescriptor(
            id = "plugin_scroll_top_pill",
            kind = AddonKind.PLUGIN,
            name = "Floating Scroll-to-Top Pill",
            category = "Ergonomics",
            description = "Adds a minimal monochrome ↑ button on long pages for instant top jump.",
            permissions = listOf(AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "plugin_strict_mixed_content",
            kind = AddonKind.PLUGIN,
            name = "Strict Mixed-Content Blocker",
            category = "Security",
            description = "Hardens HTTPS pages by strictly refusing insecure HTTP subresources.",
            permissions = listOf(AddonPermission.ENGINE_POLICY),
        ),
    )

    // 10 Built-in Optional Mono Extensions (Sandboxed WebExtension Content Modules)
    val EXTENSIONS: List<MonoAddonDescriptor> = listOf(
        MonoAddonDescriptor(
            id = "ext_oled_dark",
            kind = AddonKind.EXTENSION,
            name = "Mono OLED Dark Reader",
            category = "Appearance",
            description = "Adapts bright pages into a high-contrast #101010 monochrome dark palette while preserving photos.",
            permissions = listOf(AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_reading_time",
            kind = AddonKind.EXTENSION,
            name = "Reading Time & Word Counter",
            category = "Reading",
            description = "Displays an unobtrusive word count and estimated reading time badge on pages.",
            permissions = listOf(AddonPermission.DOM_READ, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_focus_reading",
            kind = AddonKind.EXTENSION,
            name = "Bionic Focus Reading Aid",
            category = "Accessibility",
            description = "Emphasizes initial word stems in article paragraphs to guide faster eye scanning.",
            permissions = listOf(AddonPermission.DOM_READ, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_copy_unlock",
            kind = AddonKind.EXTENSION,
            name = "Copy-Lock & Context Unlocker",
            category = "Utility",
            description = "Restores text selection, copy/paste, and right-click on sites that disable them.",
            permissions = listOf(AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_sticky_killer",
            kind = AddonKind.EXTENSION,
            name = "Sticky Banner & Modal Killer",
            category = "Clean Web",
            description = "Removes fixed-position nag banners and unlocks scroll-blocked modal overlays.",
            permissions = listOf(AddonPermission.DOM_READ, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_toc_drawer",
            kind = AddonKind.EXTENSION,
            name = "Page Table of Contents",
            category = "Navigation",
            description = "Extracts page H1–H3 headings into a quick-jump outline accessible from the browser menu.",
            permissions = listOf(AddonPermission.DOM_READ),
        ),
        MonoAddonDescriptor(
            id = "ext_custom_css",
            kind = AddonKind.EXTENSION,
            name = "Custom User-CSS Styler",
            category = "Customization",
            description = "Applies your custom CSS snippet across visited pages for bespoke typography or layout tweaks.",
            permissions = listOf(AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_image_inspector",
            kind = AddonKind.EXTENSION,
            name = "Image Alt & Size Overlay",
            category = "Developer",
            description = "Annotates images with natural dimensions and alt-text availability badges.",
            permissions = listOf(AddonPermission.DOM_READ, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_external_links",
            kind = AddonKind.EXTENSION,
            name = "Outbound Link Indicator",
            category = "Security",
            description = "Marks external domain links with ↗ and enforces noopener noreferrer safety.",
            permissions = listOf(AddonPermission.DOM_READ, AddonPermission.DOM_STYLE),
        ),
        MonoAddonDescriptor(
            id = "ext_dyslexia_font",
            kind = AddonKind.EXTENSION,
            name = "High-Legibility Spacing",
            category = "Accessibility",
            description = "Increases letter-spacing, word-spacing, and line height for comfortable low-fatigue reading.",
            permissions = listOf(AddonPermission.DOM_STYLE),
        ),
    )

    fun buildPageInjectionScript(prefs: BrowserPreferencesState): String? {
        val parts = mutableListOf<String>()

        // Plugins with DOM scripts
        if ("plugin_cookie_banner" in prefs.enabledPluginIds) {
            parts.add(SCRIPT_COOKIE_BANNER_DISMISS)
        }
        if ("plugin_referrer_stripper" in prefs.enabledPluginIds) {
            parts.add(SCRIPT_REFERRER_META)
        }
        if ("plugin_webrtc_guard" in prefs.enabledPluginIds) {
            parts.add(SCRIPT_WEBRTC_GUARD)
        }
        if ("plugin_autoplay_blocker" in prefs.enabledPluginIds) {
            parts.add(SCRIPT_AUTOPLAY_BLOCKER)
        }
        if ("plugin_scroll_top_pill" in prefs.enabledPluginIds) {
            parts.add(SCRIPT_SCROLL_TOP_PILL)
        }

        // Extensions with DOM scripts
        if ("ext_oled_dark" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_OLED_DARK)
        }
        if ("ext_reading_time" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_READING_TIME)
        }
        if ("ext_focus_reading" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_BIONIC_FOCUS)
        }
        if ("ext_copy_unlock" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_COPY_UNLOCK)
        }
        if ("ext_sticky_killer" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_STICKY_KILLER)
        }
        if ("ext_custom_css" in prefs.enabledExtensionIds && prefs.customCssSnippet.isNotBlank()) {
            val escapedCss = prefs.customCssSnippet
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", " ")
            parts.add(
                """
                (function(){
                    var s = document.getElementById('mono-ext-custom-css');
                    if(!s){ s=document.createElement('style'); s.id='mono-ext-custom-css'; document.head.appendChild(s); }
                    s.textContent = '$escapedCss';
                })();
                """.trimIndent()
            )
        }
        if ("ext_image_inspector" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_IMAGE_INSPECTOR)
        }
        if ("ext_external_links" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_EXTERNAL_LINKS)
        }
        if ("ext_dyslexia_font" in prefs.enabledExtensionIds) {
            parts.add(SCRIPT_DYSLEXIA_SPACING)
        }

        if (parts.isEmpty()) return null
        return "(function(){try{${parts.joinToString("\n")}}catch(e){}})();"
    }

    const val SCRIPT_DETECT_ARTICLE = """
        (function(){
            try {
                var root = document.querySelector('article') || document.querySelector('main') || document.body;
                if(!root) return false;
                var words = (root.innerText || '').trim().split(/\s+/).length;
                return words >= 380 && document.querySelectorAll('p').length >= 4;
            } catch(e) { return false; }
        })();
    """

    const val SCRIPT_EXTRACT_TOC = """
        (function(){
            try {
                var hs = document.querySelectorAll('h1, h2, h3');
                var out = [];
                for (var i = 0; i < hs.length && out.length < 60; i++) {
                    var txt = (hs[i].innerText || '').trim().replace(/\s+/g, ' ');
                    if (txt.length > 1) {
                        hs[i].setAttribute('data-mono-toc-idx', String(i));
                        out.push({ level: parseInt(hs[i].tagName.substring(1)), text: txt, index: i });
                    }
                }
                return JSON.stringify(out);
            } catch(e) { return '[]'; }
        })();
    """

    fun scriptScrollToTocIndex(index: Int): String = """
        (function(){
            var el = document.querySelector('[data-mono-toc-idx="$index"]');
            if(el) el.scrollIntoView({ behavior: 'smooth', block: 'start' });
        })();
    """.trimIndent()

    private const val SCRIPT_COOKIE_BANNER_DISMISS = """
        (function(){
            var sels = [
                'button[id*="reject" i]','button[class*="reject" i]','a[id*="reject" i]',
                '#onetrust-reject-all-handler','.ot-pc-refuse-all-handler',
                'button[aria-label*="reject" i]','button[title*="reject" i]',
                '[data-testid="GDPR-reject"]','.qc-cmp2-summary-buttons button:first-child'
            ];
            for (var i=0; i<sels.length; i++){
                var btn = document.querySelector(sels[i]);
                if(btn && btn.offsetParent !== null){ btn.click(); break; }
            }
            var st = document.createElement('style');
            st.textContent = '#onetrust-banner-sdk,.qc-cmp2-container,.cc-window,[id*="cookie-banner" i]{display:none!important;}';
            (document.head||document.documentElement).appendChild(st);
        })();
    """

    private const val SCRIPT_REFERRER_META = """
        (function(){
            var m = document.querySelector('meta[name="referrer"]');
            if(!m){ m=document.createElement('meta'); m.name='referrer'; document.head.appendChild(m); }
            m.content = 'no-referrer';
        })();
    """

    private const val SCRIPT_WEBRTC_GUARD = """
        (function(){
            var noop = function(){ throw new Error('Blocked by Mono WebRTC Guard'); };
            try { window.RTCPeerConnection = noop; } catch(e){}
            try { window.webkitRTCPeerConnection = noop; } catch(e){}
            try { window.RTCDataChannel = noop; } catch(e){}
        })();
    """

    private const val SCRIPT_AUTOPLAY_BLOCKER = """
        (function(){
            document.querySelectorAll('video, audio').forEach(function(m){
                m.autoplay = false;
                if(!m.paused && m.muted === true) { m.pause(); }
            });
        })();
    """

    private const val SCRIPT_SCROLL_TOP_PILL = """
        (function(){
            if(document.getElementById('mono-scroll-top-btn')) return;
            var b = document.createElement('button');
            b.id = 'mono-scroll-top-btn';
            b.textContent = '↑';
            b.style.cssText = 'position:fixed;right:14px;bottom:18px;z-index:2147483647;width:40px;height:40px;border-radius:20px;border:1px solid #444;background:#181818;color:#fff;font-size:18px;display:none;box-shadow:0 2px 8px rgba(0,0,0,0.4);';
            b.onclick = function(){ window.scrollTo({top:0, behavior:'smooth'}); };
            document.body.appendChild(b);
            window.addEventListener('scroll', function(){
                b.style.display = window.scrollY > 420 ? 'block' : 'none';
            }, {passive:true});
        })();
    """

    private const val SCRIPT_OLED_DARK = """
        (function(){
            if(document.getElementById('mono-ext-oled')) return;
            var s = document.createElement('style');
            s.id = 'mono-ext-oled';
            s.textContent = 'html{filter:invert(0.92) hue-rotate(180deg)!important;background:#101010!important;} img,video,picture,canvas,svg,[style*="background-image"]{filter:invert(1) hue-rotate(180deg)!important;}';
            (document.head||document.documentElement).appendChild(s);
        })();
    """

    private const val SCRIPT_READING_TIME = """
        (function(){
            if(document.getElementById('mono-ext-rtime')) return;
            var txt = (document.body.innerText || '').trim();
            var words = txt ? txt.split(/\s+/).length : 0;
            if(words < 80) return;
            var mins = Math.max(1, Math.ceil(words / 220));
            var d = document.createElement('div');
            d.id = 'mono-ext-rtime';
            d.textContent = mins + ' min read · ' + words + ' words';
            d.style.cssText = 'position:fixed;top:10px;right:10px;z-index:2147483646;padding:4px 9px;border-radius:10px;background:rgba(16,16,16,0.86);color:#fff;border:1px solid #333;font:11px/1.3 sans-serif;pointer-events:none;';
            document.body.appendChild(d);
        })();
    """

    private const val SCRIPT_BIONIC_FOCUS = """
        (function(){
            if(document.documentElement.dataset.monoBionic) return;
            document.documentElement.dataset.monoBionic = '1';
            var ps = document.querySelectorAll('article p, main p, p');
            for(var i=0; i<ps.length && i<80; i++){
                var p = ps[i];
                if(p.children.length > 0) continue;
                var words = (p.textContent || '').split(/(\s+)/);
                var html = words.map(function(w){
                    if(w.trim().length <= 1) return w;
                    var cut = Math.max(1, Math.ceil(w.length * 0.42));
                    return '<b style="font-weight:700">' + w.slice(0, cut).replace(/</g,'&lt;') + '</b>' + w.slice(cut).replace(/</g,'&lt;');
                }).join('');
                p.innerHTML = html;
            }
        })();
    """

    private const val SCRIPT_COPY_UNLOCK = """
        (function(){
            var st = document.createElement('style');
            st.textContent = '*{user-select:text!important;-webkit-user-select:text!important;}';
            (document.head||document.documentElement).appendChild(st);
            ['copy','cut','paste','contextmenu','selectstart'].forEach(function(ev){
                document.addEventListener(ev, function(e){ e.stopPropagation(); }, true);
            });
        })();
    """

    private const val SCRIPT_STICKY_KILLER = """
        (function(){
            document.documentElement.style.setProperty('overflow', 'auto', 'important');
            document.body.style.setProperty('overflow', 'auto', 'important');
            var all = document.querySelectorAll('div, section, aside, header');
            for(var i=0; i<all.length && i<250; i++){
                var cs = getComputedStyle(all[i]);
                if(cs.position === 'fixed' && all[i].id !== 'mono-scroll-top-btn' && all[i].id !== 'mono-ext-rtime'){
                    var rect = all[i].getBoundingClientRect();
                    if(rect.height > 48 && rect.height < window.innerHeight * 0.45 && rect.width > window.innerWidth * 0.6){
                        all[i].style.display = 'none';
                    }
                }
            }
        })();
    """

    private const val SCRIPT_IMAGE_INSPECTOR = """
        (function(){
            document.querySelectorAll('img').forEach(function(img){
                if(img.dataset.monoInspected) return;
                img.dataset.monoInspected = '1';
                var alt = img.alt ? 'alt: ok' : 'no alt';
                img.title = (img.naturalWidth || img.width) + 'x' + (img.naturalHeight || img.height) + ' · ' + alt;
                img.style.outline = img.alt ? '1px dashed #666' : '1px dashed #cf6679';
            });
        })();
    """

    private const val SCRIPT_EXTERNAL_LINKS = """
        (function(){
            var host = location.hostname;
            document.querySelectorAll('a[href^="http"]').forEach(function(a){
                try {
                    var u = new URL(a.href);
                    if(u.hostname && u.hostname !== host && !a.dataset.monoExtMarked){
                        a.dataset.monoExtMarked = '1';
                        a.rel = 'noopener noreferrer';
                        a.textContent = a.textContent + ' ↗';
                    }
                } catch(e){}
            });
        })();
    """

    private const val SCRIPT_DYSLEXIA_SPACING = """
        (function(){
            if(document.getElementById('mono-ext-dyslexia')) return;
            var s = document.createElement('style');
            s.id = 'mono-ext-dyslexia';
            s.textContent = 'body, p, li, article { letter-spacing: 0.045em !important; word-spacing: 0.12em !important; line-height: 1.75 !important; font-family: system-ui, -apple-system, sans-serif !important; }';
            (document.head||document.documentElement).appendChild(s);
        })();
    """
}
