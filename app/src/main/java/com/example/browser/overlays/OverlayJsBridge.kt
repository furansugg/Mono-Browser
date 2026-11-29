package com.example.browser.overlays

import org.json.JSONArray
import org.json.JSONObject

data class PageLinkCandidate(
    val title: String,
    val url: String,
)

object OverlayJsBridge {

    val SCRIPT_GET_SELECTION_OR_SUMMARY: String = """
        (function() {
            try {
                var sel = window.getSelection ? window.getSelection().toString().trim() : '';
                if (sel) return sel;
                var meta = document.querySelector('meta[name="description"]');
                if (meta && meta.content) return meta.content.trim();
                var p = document.querySelector('article p, main p, p');
                return p && p.innerText ? p.innerText.trim().slice(0, 280) : (document.title || '');
            } catch (e) { return ''; }
        })();
    """.trimIndent()

    val SCRIPT_GET_SELECTION_ONLY: String = """
        (function() {
            try {
                return window.getSelection ? window.getSelection().toString().trim() : '';
            } catch (e) { return ''; }
        })();
    """.trimIndent()

    fun buildApplyHighlightsScript(texts: List<String>): String {
        val arr = JSONArray()
        texts.forEach { arr.put(it) }
        val jsonLiteral = JSONObject.quote(arr.toString())
        return """
            (function() {
                try {
                    document.querySelectorAll('mark[data-mono-hl="1"]').forEach(function(m) {
                        var parent = m.parentNode;
                        if (parent) {
                            parent.replaceChild(document.createTextNode(m.textContent || ''), m);
                            parent.normalize();
                        }
                    });
                    var list = JSON.parse($jsonLiteral);
                    if (!list.length || !document.body) return true;
                    var skip = { SCRIPT:1, STYLE:1, TEXTAREA:1, INPUT:1, CODE:1, PRE:1 };
                    list.forEach(function(needle) {
                        var q = (needle || '').trim();
                        if (q.length < 2) return;
                        var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
                        var node;
                        while ((node = walker.nextNode())) {
                            if (!node.parentElement || skip[node.parentElement.tagName]) continue;
                            var idx = node.nodeValue.indexOf(q);
                            if (idx >= 0) {
                                var range = document.createRange();
                                range.setStart(node, idx);
                                range.setEnd(node, idx + q.length);
                                var mark = document.createElement('mark');
                                mark.setAttribute('data-mono-hl', '1');
                                mark.style.backgroundColor = '#FDE047';
                                mark.style.color = '#101010';
                                mark.style.borderRadius = '3px';
                                mark.style.padding = '0 2px';
                                range.surroundContents(mark);
                                break;
                            }
                        }
                    });
                    return true;
                } catch (e) { return false; }
            })();
        """.trimIndent()
    }

    fun buildScrollToHighlightScript(text: String): String {
        val q = JSONObject.quote(text.trim())
        return """
            (function() {
                try {
                    var needle = $q;
                    var marks = document.querySelectorAll('mark[data-mono-hl="1"]');
                    for (var i = 0; i < marks.length; i++) {
                        if ((marks[i].textContent || '').indexOf(needle) >= 0) {
                            marks[i].scrollIntoView({ behavior: 'smooth', block: 'center' });
                            return true;
                        }
                    }
                    if (window.find) window.find(needle);
                    return true;
                } catch (e) { return false; }
            })();
        """.trimIndent()
    }

    val SCRIPT_EXTRACT_PAGE_LINKS: String = """
        (function() {
            try {
                var out = [];
                var seen = {};
                var links = document.querySelectorAll('a[href]');
                for (var i = 0; i < links.length && out.length < 25; i++) {
                    var href = links[i].href;
                    if (!href || (!href.startsWith('http://') && !href.startsWith('https://'))) continue;
                    if (seen[href]) continue;
                    seen[href] = true;
                    var txt = (links[i].innerText || links[i].title || href).replace(/\s+/g, ' ').trim();
                    out.push({ title: txt.slice(0, 80) || href, url: href });
                }
                return JSON.stringify(out);
            } catch (e) { return '[]'; }
        })();
    """.trimIndent()

    fun parseExtractedLinks(raw: String?): List<PageLinkCandidate> {
        if (raw.isNullOrBlank() || raw == "null") return emptyList()
        return runCatching {
            val unquoted = JSONObject("{\"v\":$raw}").getString("v")
            val arr = JSONArray(unquoted)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val url = o.optString("url", "")
                    if (url.isNotBlank()) {
                        add(PageLinkCandidate(title = o.optString("title", url), url = url))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun buildFontResizeScript(percent: Int): String {
        val safe = percent.coerceIn(70, 180)
        return """
            (function() {
                var id = 'mono-overlay-font-style';
                var el = document.getElementById(id);
                if ($safe === 100) {
                    if (el) el.remove();
                    return;
                }
                if (!el) {
                    el = document.createElement('style');
                    el.id = id;
                    (document.head || document.documentElement).appendChild(el);
                }
                el.textContent = 'html, body, p, li, span, div, article, section { font-size: ' + $safe + '% !important; }';
            })();
        """.trimIndent()
    }

    fun buildPageZoomScript(percent: Int): String {
        val safe = percent.coerceIn(50, 200)
        return """
            (function() {
                try {
                    document.documentElement.style.zoom = ($safe === 100) ? '' : ('$safe%');
                } catch(e) {}
            })();
        """.trimIndent()
    }

    fun buildPageDarkToggleScript(enabled: Boolean): String = if (enabled) {
        """
        (function() {
            var id = 'mono-overlay-dark-mode';
            var el = document.getElementById(id);
            if (!el) {
                el = document.createElement('style');
                el.id = id;
                (document.head || document.documentElement).appendChild(el);
            }
            el.textContent = 'html { filter: invert(0.92) hue-rotate(180deg) !important; background: #101010 !important; } img, video, picture, canvas, svg { filter: invert(1) hue-rotate(180deg) !important; }';
        })();
        """.trimIndent()
    } else {
        """
        (function() {
            var el = document.getElementById('mono-overlay-dark-mode');
            if (el) el.remove();
        })();
        """.trimIndent()
    }

    fun buildReadingRulerScript(enabled: Boolean, topPercent: Int, heightPx: Int): String = if (enabled) {
        val safeTop = topPercent.coerceIn(10, 88)
        val safeH = heightPx.coerceIn(24, 110)
        """
        (function() {
            var id = 'mono-reading-ruler-bar';
            var bar = document.getElementById(id);
            if (!bar) {
                bar = document.createElement('div');
                bar.id = id;
                bar.style.position = 'fixed';
                bar.style.left = '0';
                bar.style.right = '0';
                bar.style.pointerEvents = 'none';
                bar.style.zIndex = '2147483645';
                bar.style.borderTop = '2px solid rgba(255, 220, 80, 0.85)';
                bar.style.borderBottom = '2px solid rgba(255, 220, 80, 0.85)';
                bar.style.background = 'rgba(255, 235, 120, 0.14)';
                bar.style.boxShadow = '0 0 0 9999px rgba(0, 0, 0, 0.18)';
                (document.body || document.documentElement).appendChild(bar);
            }
            bar.style.top = '$safeTop%';
            bar.style.height = '${safeH}px';
            bar.style.transform = 'translateY(-50%)';
        })();
        """.trimIndent()
    } else {
        """
        (function() {
            var bar = document.getElementById('mono-reading-ruler-bar');
            if (bar) bar.remove();
        })();
        """.trimIndent()
    }

    val SCRIPT_WORD_COUNT: String = """
        (function() {
            try {
                var bodyText = (document.body && document.body.innerText) ? document.body.innerText.trim() : '';
                var pageWords = bodyText ? bodyText.split(/\s+/).filter(Boolean).length : 0;
                var selText = window.getSelection ? window.getSelection().toString().trim() : '';
                var selWords = selText ? selText.split(/\s+/).filter(Boolean).length : 0;
                return JSON.stringify({
                    pageWords: pageWords,
                    pageChars: bodyText.length,
                    selWords: selWords,
                    selChars: selText.length
                });
            } catch (e) { return null; }
        })();
    """.trimIndent()

    fun parseWordCount(raw: String?): WordCountSnapshot {
        if (raw.isNullOrBlank() || raw == "null") return WordCountSnapshot()
        return runCatching {
            val unquoted = JSONObject("{\"v\":$raw}").getString("v")
            val obj = JSONObject(unquoted)
            WordCountSnapshot(
                pageWords = obj.optInt("pageWords", 0),
                pageChars = obj.optInt("pageChars", 0),
                selectionWords = obj.optInt("selWords", 0),
                selectionChars = obj.optInt("selChars", 0),
            )
        }.getOrDefault(WordCountSnapshot())
    }

    fun buildArmColorPickerScript(arm: Boolean): String = if (arm) {
        """
        (function() {
            function toHex(rgb) {
                var m = rgb && rgb.match(/\d+/g);
                if (!m || m.length < 3) return null;
                var r = parseInt(m[0],10), g = parseInt(m[1],10), b = parseInt(m[2],10);
                if (m.length >= 4 && parseFloat(m[3]) === 0) return null;
                return '#' + [r,g,b].map(function(x){ return ('0'+x.toString(16)).slice(-2).toUpperCase(); }).join('');
            }
            if (!window.__monoColorHandler) {
                window.__monoColorHandler = function(ev) {
                    var el = ev.target;
                    var cur = el;
                    var bgHex = null;
                    var rgbRaw = '';
                    while (cur && cur.nodeType === 1) {
                        var cs = getComputedStyle(cur);
                        var h = toHex(cs.backgroundColor);
                        if (h) { bgHex = h; rgbRaw = cs.backgroundColor; break; }
                        cur = cur.parentElement;
                    }
                    if (!bgHex) {
                        var csSelf = getComputedStyle(el);
                        bgHex = toHex(csSelf.color) || '#101010';
                        rgbRaw = csSelf.color || 'rgb(16, 16, 16)';
                    }
                    window.__monoPickedColor = JSON.stringify({
                        hex: bgHex,
                        rgb: rgbRaw,
                        tag: el.tagName ? el.tagName.toLowerCase() : 'element'
                    });
                    ev.preventDefault();
                    ev.stopPropagation();
                };
            }
            document.removeEventListener('click', window.__monoColorHandler, true);
            document.addEventListener('click', window.__monoColorHandler, true);
            return true;
        })();
        """.trimIndent()
    } else {
        """
        (function() {
            if (window.__monoColorHandler) {
                document.removeEventListener('click', window.__monoColorHandler, true);
            }
            return true;
        })();
        """.trimIndent()
    }

    val SCRIPT_POLL_PICKED_COLOR_AND_PALETTE: String = """
        (function() {
            function toHex(rgb) {
                var m = rgb && rgb.match(/\d+/g);
                if (!m || m.length < 3) return null;
                var r = parseInt(m[0],10), g = parseInt(m[1],10), b = parseInt(m[2],10);
                if (m.length >= 4 && parseFloat(m[3]) === 0) return null;
                return '#' + [r,g,b].map(function(x){ return ('0'+x.toString(16)).slice(-2).toUpperCase(); }).join('');
            }
            var picked = window.__monoPickedColor ? JSON.parse(window.__monoPickedColor) : null;
            window.__monoPickedColor = null;
            var palette = [];
            var seen = {};
            var els = document.querySelectorAll('body, header, main, a, button, h1, div');
            for (var i = 0; i < els.length && palette.length < 8; i++) {
                var cs = getComputedStyle(els[i]);
                [toHex(cs.backgroundColor), toHex(cs.color)].forEach(function(h) {
                    if (h && !seen[h] && palette.length < 8) { seen[h] = true; palette.push(h); }
                });
            }
            return JSON.stringify({ picked: picked, palette: palette });
        })();
    """.trimIndent()

    fun parseColorPollResult(raw: String?): Pair<PickedColorInfo?, List<String>> {
        if (raw.isNullOrBlank() || raw == "null") return null to emptyList()
        return runCatching {
            val unquoted = JSONObject("{\"v\":$raw}").getString("v")
            val obj = JSONObject(unquoted)
            val pickedObj = obj.optJSONObject("picked")
            val picked = pickedObj?.let {
                PickedColorInfo(
                    hex = it.optString("hex", "#101010"),
                    rgb = it.optString("rgb", "rgb(16, 16, 16)"),
                    tagLabel = it.optString("tag", "element"),
                )
            }
            val palArr = obj.optJSONArray("palette") ?: JSONArray()
            val palette = buildList {
                for (i in 0 until palArr.length()) add(palArr.optString(i))
            }
            picked to palette
        }.getOrDefault(null to emptyList())
    }

    fun buildScrollScript(direction: String): String = when (direction) {
        "top" -> "window.scrollTo({ top: 0, behavior: 'smooth' });"
        "bottom" -> "window.scrollTo({ top: Math.max(document.body.scrollHeight, document.documentElement.scrollHeight), behavior: 'smooth' });"
        "up" -> "window.scrollBy({ top: -Math.round(window.innerHeight * 0.78), behavior: 'smooth' });"
        else -> "window.scrollBy({ top: Math.round(window.innerHeight * 0.78), behavior: 'smooth' });"
    }

    fun buildExternalLinkWarningScript(enabled: Boolean): String = if (enabled) {
        """
        (function() {
            if (!window.__monoExtWarnHandler) {
                window.__monoExtWarnHandler = function(ev) {
                    var a = ev.target && ev.target.closest ? ev.target.closest('a[href]') : null;
                    if (!a) return;
                    try {
                        var u = new URL(a.href, location.href);
                        if ((u.protocol === 'http:' || u.protocol === 'https:') &&
                            u.hostname.replace(/^www\./,'') !== location.hostname.replace(/^www\./,'')) {
                            if (!confirm('Leave ' + location.hostname + ' to open:\n' + u.hostname + '?')) {
                                ev.preventDefault();
                                ev.stopPropagation();
                            }
                        }
                    } catch(e) {}
                };
            }
            document.removeEventListener('click', window.__monoExtWarnHandler, true);
            document.addEventListener('click', window.__monoExtWarnHandler, true);
            return true;
        })();
        """.trimIndent()
    } else {
        """
        (function() {
            if (window.__monoExtWarnHandler) {
                document.removeEventListener('click', window.__monoExtWarnHandler, true);
            }
            return true;
        })();
        """.trimIndent()
    }
}
