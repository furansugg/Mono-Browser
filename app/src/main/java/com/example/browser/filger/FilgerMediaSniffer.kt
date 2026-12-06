package com.example.browser.filger

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.URI
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Passive per-tab media & subtitle sniffer matching Filger's desktop extension rules.
 * Never downloads media bytes locally; captures stream/video/subtitle metadata and safe
 * request headers so the Filger server performs 100% of the download.
 */
class FilgerMediaSniffer(
    private val getSettings: () -> FilgerSettings,
) {
    private val tabBuckets = ConcurrentHashMap<String, MutableList<CapturedMediaItem>>()
    private val _mediaByTab = MutableStateFlow<Map<String, List<CapturedMediaItem>>>(emptyMap())
    val mediaByTab: StateFlow<Map<String, List<CapturedMediaItem>>> = _mediaByTab.asStateFlow()

    fun observeNetworkRequest(
        tabId: String,
        requestUrl: String,
        requestHeaders: Map<String, String>?,
        pageUrl: String,
        pageTitle: String,
        cookieHeader: String = "",
    ) {
        val settings = getSettings()
        if (isFilgerOwnUrl(requestUrl, settings.serverUrl) || isFilgerOwnUrl(pageUrl, settings.serverUrl)) {
            return
        }
        val classified = classifyMediaUrl(
            url = requestUrl,
            filterSegments = settings.filterSegments,
        ) ?: return

        val safeHeaders = extractSafeHeaders(requestHeaders, pageUrl)
        addItem(
            tabId = tabId,
            item = classified.copy(
                suggestedName = suggestFilename(
                    rawFilename = classified.filename,
                    ext = classified.ext,
                    category = classified.category,
                    pageTitle = pageTitle,
                ),
                headers = safeHeaders,
                cookieHeader = cookieHeader,
                source = "network",
            ),
        )
    }

    fun observeDomDiscovered(
        tabId: String,
        url: String,
        categoryHint: String?,
        langHint: String?,
        labelHint: String?,
        pageUrl: String,
        pageTitle: String,
        userAgent: String,
        cookieHeader: String = "",
    ) {
        val settings = getSettings()
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            return
        }
        if (isFilgerOwnUrl(url, settings.serverUrl) || isFilgerOwnUrl(pageUrl, settings.serverUrl)) {
            return
        }

        val classified = classifyMediaUrl(url, settings.filterSegments) ?: when (categoryHint?.lowercase(Locale.ROOT)) {
            "subtitle" -> {
                val ext = extractExtension(url).ifBlank { "vtt" }
                CapturedMediaItem(
                    id = UUID.randomUUID().toString(),
                    key = dedupeKey(url),
                    url = url,
                    category = FilgerMediaCategory.SUBTITLE,
                    format = ext.uppercase(Locale.ROOT),
                    ext = ext,
                    filename = labelHint.orEmpty().ifBlank { extractFilename(url) },
                    suggestedName = "",
                    lang = langHint?.takeIf { it.isNotBlank() } ?: detectSubtitleLang(url, labelHint.orEmpty()),
                    engine = "http",
                )
            }
            "video" -> {
                val ext = extractExtension(url).ifBlank { "mp4" }
                CapturedMediaItem(
                    id = UUID.randomUUID().toString(),
                    key = dedupeKey(url),
                    url = url,
                    category = if (ext == "m3u8" || ext == "mpd") FilgerMediaCategory.STREAM else FilgerMediaCategory.VIDEO,
                    format = if (ext == "m3u8") "HLS" else if (ext == "mpd") "DASH" else ext.uppercase(Locale.ROOT),
                    ext = ext,
                    filename = extractFilename(url),
                    suggestedName = "",
                    quality = detectQualityHint(url),
                    engine = "auto",
                )
            }
            "audio" -> {
                val ext = extractExtension(url).ifBlank { "mp3" }
                CapturedMediaItem(
                    id = UUID.randomUUID().toString(),
                    key = dedupeKey(url),
                    url = url,
                    category = FilgerMediaCategory.AUDIO,
                    format = ext.uppercase(Locale.ROOT),
                    ext = ext,
                    filename = extractFilename(url),
                    suggestedName = "",
                    engine = "auto",
                )
            }
            else -> null
        } ?: return

        val resolvedLang = if (classified.category == FilgerMediaCategory.SUBTITLE && classified.lang.isBlank()) {
            langHint?.takeIf { it.isNotBlank() } ?: detectSubtitleLang(url, labelHint.orEmpty())
        } else {
            classified.lang
        }

        val headers = buildMap {
            val ref = FilgerUrlNormalizer.ensureRefererUrl(pageUrl)
            if (ref.isNotBlank()) {
                put("Referer", ref)
                val origin = FilgerUrlNormalizer.originOf(ref)
                if (origin.isNotBlank()) put("Origin", origin)
            }
            if (userAgent.isNotBlank()) put("User-Agent", userAgent)
        }

        addItem(
            tabId = tabId,
            item = classified.copy(
                lang = resolvedLang,
                suggestedName = suggestFilename(
                    rawFilename = classified.filename,
                    ext = classified.ext,
                    category = classified.category,
                    pageTitle = pageTitle,
                ),
                headers = headers,
                cookieHeader = cookieHeader,
                source = "dom",
            ),
        )
    }

    private fun addItem(tabId: String, item: CapturedMediaItem) {
        val bucket = tabBuckets.computeIfAbsent(tabId) { mutableListOf() }
        synchronized(bucket) {
            val idx = bucket.indexOfFirst { it.key == item.key }
            if (idx >= 0) {
                val prev = bucket[idx]
                val mergedHeaders = prev.headers.toMutableMap().apply { putAll(item.headers) }
                bucket[idx] = prev.copy(
                    headers = mergedHeaders,
                    cookieHeader = item.cookieHeader.ifBlank { prev.cookieHeader },
                    quality = item.quality.ifBlank { prev.quality },
                    lang = item.lang.ifBlank { prev.lang },
                    capturedAt = item.capturedAt,
                )
            } else {
                bucket.add(0, item)
                if (bucket.size > MAX_ITEMS_PER_TAB) {
                    bucket.subList(MAX_ITEMS_PER_TAB, bucket.size).clear()
                }
            }
            val snapshot = bucket.toList()
            _mediaByTab.update { current -> current + (tabId to snapshot) }
        }
    }

    fun getItemsForTab(tabId: String): List<CapturedMediaItem> {
        return _mediaByTab.value[tabId].orEmpty()
    }

    fun clearTab(tabId: String) {
        tabBuckets.remove(tabId)
        _mediaByTab.update { current -> current - tabId }
    }

    fun clearAll() {
        tabBuckets.clear()
        _mediaByTab.value = emptyMap()
    }

    companion object {
        private const val MAX_ITEMS_PER_TAB = 80

        private val STREAM_EXTS = setOf("m3u8", "mpd")
        private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "mov", "m4v", "flv", "avi", "ogv", "ts")
        private val AUDIO_EXTS = setOf("mp3", "m4a", "flac", "ogg", "opus", "aac", "wav")
        private val SUB_EXTS = setOf("ass", "ssa", "vtt", "srt")
        private val SEGMENT_EXTS = setOf("m4s", "m4f", "cmfv", "cmfa", "f4f", "chk", "key")

        private val GENERIC_STEMS = setOf(
            "master", "index", "playlist", "manifest", "stream", "video", "media",
            "play", "chunklist", "prog_index", "dash", "hls", "main", "source",
            "file", "download", "get", "watch", "embed", "player", "v", "s",
        )

        private val YTDLP_FRIENDLY_HOSTS = setOf(
            "youtube.com", "youtu.be", "music.youtube.com",
            "bilibili.com", "bilibili.tv",
            "tiktok.com", "twitter.com", "x.com",
            "vimeo.com", "twitch.tv", "dailymotion.com",
            "facebook.com", "fb.watch", "instagram.com",
            "reddit.com", "soundcloud.com", "nicovideo.jp",
            "rumble.com", "odysee.com", "kick.com",
        )

        private val KNOWN_LANGS = listOf(
            "indonesian" to "id", "bahasa" to "id", "indo" to "id", "ind" to "id", "id" to "id",
            "english" to "en", "eng" to "en", "en" to "en",
            "japanese" to "ja", "jpn" to "ja", "jap" to "ja", "ja" to "ja",
            "chinese" to "zh", "zho" to "zh", "chi" to "zh", "zh" to "zh",
            "korean" to "ko", "kor" to "ko", "ko" to "ko",
            "malay" to "ms", "msa" to "ms", "may" to "ms", "ms" to "ms",
            "spanish" to "es", "spa" to "es", "es" to "es",
            "french" to "fr", "fra" to "fr", "fre" to "fr", "fr" to "fr",
            "german" to "de", "deu" to "de", "ger" to "de", "de" to "de",
            "arabic" to "ar", "ara" to "ar", "ar" to "ar",
            "portuguese" to "pt", "por" to "pt", "pt" to "pt",
            "russian" to "ru", "rus" to "ru", "ru" to "ru",
            "vietnamese" to "vi", "vie" to "vi", "vi" to "vi",
            "thai" to "th", "tha" to "th", "th" to "th",
        )

        private val TS_SEGMENT_PATTERN = Regex(
            "(^|[/._-])(seg|segment|chunk|frag|part|media|hls|ts|slice|out|v|a|index)[-_]?\\d+\\.ts$",
            RegexOption.IGNORE_CASE,
        )
        private val PURE_NUM_TS_PATTERN = Regex("(^|/)\\d{1,8}\\.ts$", RegexOption.IGNORE_CASE)
        private val STORYBOARD_PATTERN = Regex(
            "(sprite|thumb|thumbnail|storyboard|trickplay|preview|bif|seek|mosaic|scrub)",
            RegexOption.IGNORE_CASE,
        )
        private val SAFE_HEADER_NAMES = mapOf(
            "referer" to "Referer",
            "origin" to "Origin",
            "user-agent" to "User-Agent",
            "accept" to "Accept",
            "accept-language" to "Accept-Language",
            "authorization" to "Authorization",
        )

        /** Read-only JS snippet to scan active DOM <video>, <source>, <audio>, and <track> elements. */
        val DOM_MEDIA_SCAN_SCRIPT: String = """
            (function(){
              try {
                var out = [];
                var seen = {};
                function push(url, category, lang, label) {
                  if (!url || typeof url !== 'string') return;
                  if (url.indexOf('http://') !== 0 && url.indexOf('https://') !== 0) return;
                  if (seen[url]) return;
                  seen[url] = true;
                  out.push({ url: url, category: category, lang: lang || '', label: label || '' });
                }
                var videos = document.querySelectorAll('video');
                for (var i = 0; i < videos.length; i++) {
                  var v = videos[i];
                  push(v.currentSrc || v.src, 'video', '', '');
                  var sources = v.querySelectorAll('source');
                  for (var j = 0; j < sources.length; j++) {
                    push(sources[j].src, 'video', '', '');
                  }
                  var tracks = v.querySelectorAll('track');
                  for (var k = 0; k < tracks.length; k++) {
                    push(tracks[k].src, 'subtitle', tracks[k].srclang || '', tracks[k].label || '');
                  }
                }
                var audios = document.querySelectorAll('audio');
                for (var a = 0; a < audios.length; a++) {
                  push(audios[a].currentSrc || audios[a].src, 'audio', '', '');
                }
                return JSON.stringify(out.slice(0, 40));
              } catch (e) {
                return '[]';
              }
            })();
        """.trimIndent()

        fun isFilgerOwnUrl(url: String, filgerServerUrl: String): Boolean {
            if (url.isBlank() || filgerServerUrl.isBlank()) return false
            val targetOrigin = FilgerUrlNormalizer.originOf(url)
            val serverOrigin = FilgerUrlNormalizer.originOf(FilgerUrlNormalizer.normalizeServerUrl(filgerServerUrl))
            return targetOrigin.isNotBlank() && targetOrigin == serverOrigin
        }

        fun isYtdlpFriendlyHost(url: String): Boolean {
            val host = runCatching { URI(url).host?.lowercase(Locale.ROOT).orEmpty() }.getOrDefault("")
            if (host.isBlank()) return false
            val clean = host.removePrefix("www.").removePrefix("m.")
            return YTDLP_FRIENDLY_HOSTS.any { clean == it || clean.endsWith(".$it") }
        }

        fun classifyMediaUrl(url: String, filterSegments: Boolean = true): CapturedMediaItem? {
            if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
                return null
            }
            val lowerUrl = url.lowercase(Locale.ROOT)
            val path = extractPath(url)
            val lowerPath = path.lowercase(Locale.ROOT)
            val ext = extractExtension(url)

            if (ext in SEGMENT_EXTS) return null

            // Ignore tiny static/web assets immediately
            if (ext in setOf("js", "css", "png", "jpg", "jpeg", "webp", "gif", "svg", "ico", "woff", "woff2", "ttf", "otf", "json", "html", "htm", "php")) {
                return null
            }

            // Detect extension-less HLS/DASH query hints (e.g. ?format=m3u8 or /hls/manifest)
            val inferredExt = when {
                ext.isNotBlank() -> ext
                lowerUrl.contains(".m3u8") || lowerUrl.contains("format=m3u8") || lowerPath.endsWith("/master.m3u8") -> "m3u8"
                lowerUrl.contains(".mpd") || lowerUrl.contains("format=mpd") -> "mpd"
                else -> ""
            }

            if (inferredExt.isBlank()) return null

            // Filter HLS .ts media segments
            if (inferredExt == "ts" && filterSegments) {
                if (TS_SEGMENT_PATTERN.containsMatchIn(lowerPath) || PURE_NUM_TS_PATTERN.containsMatchIn(lowerPath)) {
                    return null
                }
            }

            // Filter storyboard/thumbnail VTT files
            if (inferredExt == "vtt" && STORYBOARD_PATTERN.containsMatchIn(lowerUrl)) {
                return null
            }

            val filename = extractFilename(url)
            val category: FilgerMediaCategory
            val format: String
            val engine: String

            when (inferredExt) {
                in STREAM_EXTS -> {
                    category = FilgerMediaCategory.STREAM
                    format = if (inferredExt == "m3u8") "HLS" else "DASH"
                    engine = "auto"
                }
                in VIDEO_EXTS -> {
                    category = FilgerMediaCategory.VIDEO
                    format = inferredExt.uppercase(Locale.ROOT)
                    engine = "auto"
                }
                in AUDIO_EXTS -> {
                    category = FilgerMediaCategory.AUDIO
                    format = inferredExt.uppercase(Locale.ROOT)
                    engine = "auto"
                }
                in SUB_EXTS -> {
                    category = FilgerMediaCategory.SUBTITLE
                    format = inferredExt.uppercase(Locale.ROOT)
                    engine = "http"
                }
                else -> return null
            }

            val lang = if (category == FilgerMediaCategory.SUBTITLE) detectSubtitleLang(url, filename) else ""
            val quality = if (category == FilgerMediaCategory.STREAM || category == FilgerMediaCategory.VIDEO) {
                detectQualityHint(url)
            } else {
                ""
            }

            return CapturedMediaItem(
                id = UUID.randomUUID().toString(),
                key = dedupeKey(url),
                url = url,
                category = category,
                format = format,
                ext = inferredExt,
                filename = filename,
                suggestedName = filename,
                lang = lang,
                quality = quality,
                engine = engine,
            )
        }

        fun extractSafeHeaders(requestHeaders: Map<String, String>?, pageUrl: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            requestHeaders?.forEach { (k, v) ->
                val canonical = SAFE_HEADER_NAMES[k.lowercase(Locale.ROOT)] ?: return@forEach
                val trimmed = v.trim()
                if (trimmed.isNotEmpty() && !trimmed.contains('\r') && !trimmed.contains('\n')) {
                    out[canonical] = trimmed
                }
            }
            if (out["Referer"].isNullOrBlank()) {
                val fallbackRef = FilgerUrlNormalizer.ensureRefererUrl(pageUrl)
                if (fallbackRef.isNotBlank()) {
                    out["Referer"] = fallbackRef
                }
            } else {
                out["Referer"] = FilgerUrlNormalizer.ensureRefererUrl(out["Referer"].orEmpty())
            }
            if (out["Origin"].isNullOrBlank()) {
                val refOrigin = FilgerUrlNormalizer.originOf(out["Referer"].orEmpty())
                if (refOrigin.isNotBlank()) {
                    out["Origin"] = refOrigin
                }
            }
            return out
        }

        fun extractPath(url: String): String {
            return runCatching { URI(url).path.orEmpty() }
                .getOrDefault(url.substringBefore('?').substringBefore('#'))
        }

        fun extractFilename(url: String): String {
            val path = extractPath(url)
            val segment = path.substringAfterLast('/')
            if (segment.isBlank()) return ""
            return runCatching { URLDecoder.decode(segment, "UTF-8") }.getOrDefault(segment)
        }

        fun extractExtension(url: String): String {
            val path = extractPath(url)
            val lastSeg = path.substringAfterLast('/')
            val dot = lastSeg.lastIndexOf('.')
            if (dot <= 0 || dot == lastSeg.lastIndex) return ""
            val ext = lastSeg.substring(dot + 1).lowercase(Locale.ROOT)
            return if (ext.length in 1..6 && ext.all { it.isLetterOrDigit() }) ext else ""
        }

        fun dedupeKey(url: String): String {
            return url.trim().substringBefore('#')
        }

        fun detectSubtitleLang(url: String, label: String = ""): String {
            val combined = "$label ${extractFilename(url)} $url".lowercase(Locale.ROOT)
            val tokens = combined.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
            for ((needle, code) in KNOWN_LANGS) {
                if (needle in tokens) return code
            }
            return "und"
        }

        fun detectQualityHint(url: String): String {
            val lower = url.lowercase(Locale.ROOT)
            return when {
                Regex("(^|[^0-9])(2160p|4k)([^0-9]|$)").containsMatchIn(lower) -> "4K"
                Regex("(^|[^0-9])1440p([^0-9]|$)").containsMatchIn(lower) -> "1440p"
                Regex("(^|[^0-9])1080p([^0-9]|$)").containsMatchIn(lower) -> "1080p"
                Regex("(^|[^0-9])720p([^0-9]|$)").containsMatchIn(lower) -> "720p"
                Regex("(^|[^0-9])480p([^0-9]|$)").containsMatchIn(lower) -> "480p"
                Regex("(^|[^0-9])360p([^0-9]|$)").containsMatchIn(lower) -> "360p"
                else -> ""
            }
        }

        fun suggestFilename(
            rawFilename: String,
            ext: String,
            category: FilgerMediaCategory,
            pageTitle: String,
        ): String {
            val cleanExt = when {
                category == FilgerMediaCategory.STREAM -> "mp4"
                ext.isNotBlank() -> ext.lowercase(Locale.ROOT)
                category == FilgerMediaCategory.SUBTITLE -> "vtt"
                category == FilgerMediaCategory.AUDIO -> "mp3"
                else -> "mp4"
            }
            val rawStem = rawFilename.substringBeforeLast('.', rawFilename).trim()
            val isGeneric = rawStem.isBlank() ||
                rawStem.lowercase(Locale.ROOT) in GENERIC_STEMS ||
                Regex("^[a-f0-9_-]{24,}$", RegexOption.IGNORE_CASE).matches(rawStem)

            val base = if (!isGeneric && rawStem.length >= 3) {
                rawStem
            } else {
                pageTitle
                    .replace(Regex("\\s*[-|•·–—]\\s*(Watch|Stream|Free|Online|HD|Sub|Dub).*$", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .ifBlank { "filger_${category.name.lowercase(Locale.ROOT)}" }
            }
            val sanitized = base
                .replace(Regex("[\\\\/:*?\"<>|]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(96)
                .ifBlank { "video" }

            return "$sanitized.$cleanExt"
        }
    }
}
