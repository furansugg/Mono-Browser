package com.example.browser.translate

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class TranslateLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
) {
    companion object {
        val ALL: List<TranslateLanguage> = listOf(
            TranslateLanguage("en", "English", "English"),
            TranslateLanguage("es", "Spanish", "Español"),
            TranslateLanguage("fr", "French", "Français"),
            TranslateLanguage("de", "German", "Deutsch"),
            TranslateLanguage("it", "Italian", "Italiano"),
            TranslateLanguage("pt", "Portuguese", "Português"),
            TranslateLanguage("nl", "Dutch", "Nederlands"),
            TranslateLanguage("ru", "Russian", "Русский"),
            TranslateLanguage("ja", "Japanese", "日本語"),
            TranslateLanguage("ko", "Korean", "한국어"),
            TranslateLanguage("zh-CN", "Chinese (Simplified)", "简体中文"),
            TranslateLanguage("zh-TW", "Chinese (Traditional)", "繁體中文"),
            TranslateLanguage("ar", "Arabic", "العربية"),
            TranslateLanguage("hi", "Hindi", "हिन्दी"),
            TranslateLanguage("tr", "Turkish", "Türkçe"),
            TranslateLanguage("pl", "Polish", "Polski"),
            TranslateLanguage("vi", "Vietnamese", "Tiếng Việt"),
            TranslateLanguage("id", "Indonesian", "Bahasa Indonesia"),
            TranslateLanguage("th", "Thai", "ไทย"),
            TranslateLanguage("sv", "Swedish", "Svenska"),
        )

        fun findByCode(code: String): TranslateLanguage =
            ALL.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL.first()
    }
}

data class ExtractedPageText(
    val pageLang: String,
    val segments: List<String>,
)

class PageTranslator(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    fun parseExtractedPayload(rawJsResult: String?): ExtractedPageText? {
        if (rawJsResult.isNullOrBlank() || rawJsResult == "null") return null
        return runCatching {
            val unquoted = JSONObject("{\"v\":$rawJsResult}").getString("v")
            val obj = JSONObject(unquoted)
            val lang = obj.optString("lang", "").trim()
            val arr = obj.optJSONArray("segments") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    add(arr.optString(i, ""))
                }
            }
            ExtractedPageText(pageLang = lang, segments = list)
        }.getOrNull()
    }

    suspend fun translateSegments(
        segments: List<String>,
        targetLang: String,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            if (segments.isEmpty()) return@runCatching emptyList()
            val result = MutableList(segments.size) { segments[it] }
            val maxSegments = segments.size.coerceAtMost(220)

            // Batch segments with a numeric marker unlikely to be altered across translations
            var idx = 0
            while (idx < maxSegments) {
                val batchIndices = mutableListOf<Int>()
                val batchBuilder = StringBuilder()
                while (idx < maxSegments && batchBuilder.length < 1300 && batchIndices.size < 18) {
                    val seg = segments[idx].trim()
                    if (seg.isNotEmpty()) {
                        val marker = if (batchIndices.isEmpty()) "" else "\n@@${batchIndices.size}@@\n"
                        batchBuilder.append(marker).append(seg)
                        batchIndices.add(idx)
                    }
                    idx++
                }
                if (batchIndices.isEmpty()) continue

                if (batchIndices.size == 1) {
                    val i0 = batchIndices[0]
                    result[i0] = translateSingleText(segments[i0], targetLang)
                } else {
                    val translatedCombined = translateSingleText(batchBuilder.toString(), targetLang)
                    val splitParts = splitBatchTranslation(translatedCombined, batchIndices.size)
                    if (splitParts != null && splitParts.size == batchIndices.size) {
                        batchIndices.forEachIndexed { pos, origIndex ->
                            result[origIndex] = preserveEdgeWhitespace(segments[origIndex], splitParts[pos])
                        }
                    } else {
                        // Reliable per-segment fallback if a batch delimiter was altered by MT
                        batchIndices.forEach { origIndex ->
                            val translatedOne = translateSingleText(segments[origIndex].trim(), targetLang)
                            result[origIndex] = preserveEdgeWhitespace(segments[origIndex], translatedOne)
                        }
                    }
                }
            }
            result
        }
    }

    private fun splitBatchTranslation(combined: String, expectedCount: Int): List<String>? {
        val parts = mutableListOf<String>()
        var cursor = 0
        for (k in 1 until expectedCount) {
            val tokenRegex = Regex("\\s*@@\\s*$k\\s*@@\\s*")
            val match = tokenRegex.find(combined, cursor) ?: return null
            parts.add(combined.substring(cursor, match.range.first).trim())
            cursor = match.range.last + 1
        }
        parts.add(combined.substring(cursor).trim())
        return parts
    }

    private fun preserveEdgeWhitespace(original: String, translatedTrimmed: String): String {
        val leading = original.takeWhile { it.isWhitespace() }
        val trailing = original.takeLastWhile { it.isWhitespace() }
        return "$leading${translatedTrimmed.trim()}$trailing"
    }

    private fun translateSingleText(text: String, targetLang: String): String {
        val clean = text.trim()
        if (clean.isEmpty()) return text
        val url = "https://translate.googleapis.com/translate_a/single".toHttpUrl().newBuilder()
            .addQueryParameter("client", "gtx")
            .addQueryParameter("sl", "auto")
            .addQueryParameter("tl", targetLang)
            .addQueryParameter("dt", "t")
            .addQueryParameter("q", clean)
            .build()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("Translation service returned HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty()
            val root = JSONArray(body)
            val sentences = root.optJSONArray(0) ?: return text
            val sb = StringBuilder()
            for (i in 0 until sentences.length()) {
                val part = sentences.optJSONArray(i)?.optString(0).orEmpty()
                sb.append(part)
            }
            return sb.toString().ifBlank { text }
        }
    }

    companion object {
        val SCRIPT_EXTRACT_TEXT_NODES: String = """
            (function() {
                try {
                    if (!document.body) return null;
                    if (!window.__monoTransNodes || window.__monoTransUrl !== location.href) {
                        var skipTags = { SCRIPT:1, STYLE:1, NOSCRIPT:1, CODE:1, PRE:1, TEXTAREA:1, SVG:1, IFRAME:1 };
                        var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
                        var records = [];
                        var node;
                        while ((node = walker.nextNode())) {
                            var parent = node.parentElement;
                            if (!parent || skipTags[parent.tagName]) continue;
                            if (parent.closest && parent.closest('script,style,noscript,code,pre,textarea,[translate="no"]')) continue;
                            var val = node.nodeValue;
                            if (!val) continue;
                            var trimmed = val.trim();
                            if (trimmed.length < 2 || /^[\d\s\W_]+$/.test(trimmed)) continue;
                            records.push({ node: node, orig: val });
                            if (records.length >= 220) break;
                        }
                        window.__monoTransNodes = records;
                        window.__monoTransUrl = location.href;
                    }
                    var segs = window.__monoTransNodes.map(function(r) { return r.orig; });
                    var lang = (document.documentElement && document.documentElement.lang) ? document.documentElement.lang : '';
                    return JSON.stringify({ lang: lang, segments: segs });
                } catch (e) {
                    return null;
                }
            })();
        """.trimIndent()

        fun buildApplyTranslationsScript(translatedSegments: List<String>): String {
            val arr = JSONArray()
            translatedSegments.forEach { arr.put(it) }
            val jsonLiteral = JSONObject.quote(arr.toString())
            return """
                (function() {
                    try {
                        var records = window.__monoTransNodes || [];
                        var items = JSON.parse($jsonLiteral);
                        var limit = Math.min(records.length, items.length);
                        for (var i = 0; i < limit; i++) {
                            if (records[i] && records[i].node) {
                                records[i].node.nodeValue = items[i];
                            }
                        }
                        return true;
                    } catch (e) {
                        return false;
                    }
                })();
            """.trimIndent()
        }

        val SCRIPT_RESTORE_ORIGINAL: String = """
            (function() {
                try {
                    var records = window.__monoTransNodes || [];
                    for (var i = 0; i < records.length; i++) {
                        if (records[i] && records[i].node) {
                            records[i].node.nodeValue = records[i].orig;
                        }
                    }
                    return true;
                } catch (e) {
                    return false;
                }
            })();
        """.trimIndent()
    }
}
