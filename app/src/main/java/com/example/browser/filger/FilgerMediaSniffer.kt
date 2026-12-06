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
    ): CapturedMediaItem? {
        val settings = getSettings()
        if (isFilgerOwnUrl(requestUrl, settings.serverUrl) || isFilgerOwnUrl(pageUrl, settings.serverUrl)) {
            return null
        }
        val classified = classifyMediaUrl(
            url = requestUrl,
            filterSegments = settings.filterSegments,
        ) ?: return null

        val safeHeaders = extractSafeHeaders(requestHeaders, pageUrl)
        return addItem(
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

    private fun addItem(tabId: String, item: CapturedMediaItem): CapturedMediaItem {
        val bucket = tabBuckets.computeIfAbsent(tabId) { mutableListOf() }
        synchronized(bucket) {
            val idx = bucket.indexOfFirst { it.key == item.key }
            val resultItem: CapturedMediaItem
            if (idx >= 0) {
                val prev = bucket[idx]
                val mergedHeaders = prev.headers.toMutableMap().apply { putAll(item.headers) }
                resultItem = prev.copy(
                    headers = mergedHeaders,
                    cookieHeader = item.cookieHeader.ifBlank { prev.cookieHeader },
                    quality = prev.quality.ifBlank { item.quality },
                    lang = item.lang.ifBlank { prev.lang },
                    capturedAt = item.capturedAt,
                )
                bucket[idx] = resultItem
            } else {
                resultItem = item
                bucket.add(0, item)
                if (bucket.size > MAX_ITEMS_PER_TAB) {
                    bucket.subList(MAX_ITEMS_PER_TAB, bucket.size).clear()
                }
            }
            val snapshot = bucket.toList()
            _mediaByTab.update { current -> current + (tabId to snapshot) }
            return resultItem
        }
    }

    fun applyManifestMetadata(
        tabId: String,
        itemId: String,
        variants: List<FilgerQualityVariant>,
        durationSec: Int,
    ) {
        val bucket = tabBuckets[tabId] ?: return
        synchronized(bucket) {
            val idx = bucket.indexOfFirst { it.id == itemId }
            if (idx < 0) return
            val cur = bucket[idx]
            val withSizes = variants.map { v ->
                val est = if (v.sizeBytes > 0L) {
                    v.sizeBytes
                } else if (durationSec > 0 && v.bitrateBps > 0L) {
                    ((durationSec.toLong() * v.bitrateBps) / 8L)
                } else {
                    0L
                }
                v.copy(sizeBytes = est)
            }
            val top = withSizes.firstOrNull()
            val qualityBadge = when {
                top != null && top.height > 0 -> formatQualityBadge(top.height, top.fps)
                else -> cur.quality
            }
            bucket[idx] = cur.copy(
                manifestParsed = true,
                variants = withSizes,
                durationSec = if (durationSec > 0) durationSec else cur.durationSec,
                width = top?.width?.takeIf { it > 0 } ?: cur.width,
                height = top?.height?.takeIf { it > 0 } ?: cur.height,
                fps = top?.fps?.takeIf { it > 0.0 } ?: cur.fps,
                bitrateBps = top?.bitrateBps?.takeIf { it > 0L } ?: cur.bitrateBps,
                videoCodec = top?.codec?.ifBlank { cur.videoCodec } ?: cur.videoCodec,
                audioCodec = top?.audioCodec?.ifBlank { cur.audioCodec } ?: cur.audioCodec,
                estSizeBytes = top?.sizeBytes?.takeIf { it > 0L } ?: cur.estSizeBytes,
                quality = qualityBadge,
            )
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

        private val HLS_ATTR_RE = Regex("""([A-Z0-9-]+)=("([^"]*)"|([^,]*))""")
        private val DASH_REP_RE = Regex("""<Representation\b([^>]+)>""", RegexOption.IGNORE_CASE)

        fun friendlyCodecName(raw: String): String {
            val s = raw.trim().lowercase(Locale.ROOT)
            if (s.isEmpty() || s == "none") return ""
            return when {
                s.startsWith("avc1") || s.startsWith("h264") || s.contains("avc") -> "H.264"
                s.startsWith("hev1") || s.startsWith("hvc1") || s.startsWith("hevc") || s.contains("h265") -> "HEVC"
                s.startsWith("vp09") || s.startsWith("vp9") -> "VP9"
                s.startsWith("vp08") || s.startsWith("vp8") -> "VP8"
                s.startsWith("av01") || s.startsWith("av1") -> "AV1"
                s.startsWith("mp4a") || s.startsWith("aac") -> "AAC"
                s.startsWith("opus") -> "Opus"
                s.startsWith("vorbis") -> "Vorbis"
                s.startsWith("mp3") -> "MP3"
                s.startsWith("ac-3") || s.startsWith("ec-3") || s.startsWith("ac3") -> "AC3"
                else -> s.substringBefore('.').uppercase(Locale.ROOT)
            }
        }

        fun parseCodecPair(codecsAttr: String): Pair<String, String> {
            var video = ""
            var audio = ""
            for (part in codecsAttr.split(',')) {
                val name = friendlyCodecName(part)
                when (name) {
                    "H.264", "HEVC", "VP9", "VP8", "AV1" -> if (video.isEmpty()) video = name
                    "AAC", "Opus", "Vorbis", "MP3", "AC3" -> if (audio.isEmpty()) audio = name
                }
            }
            return video to audio
        }

        fun parseFrameRate(raw: String): Double {
            val s = raw.trim()
            if (s.isEmpty()) return 0.0
            if (s.contains('/')) {
                val parts = s.split('/')
                val a = parts.getOrNull(0)?.toDoubleOrNull() ?: return 0.0
                val b = parts.getOrNull(1)?.toDoubleOrNull() ?: return 0.0
                if (b <= 0.0) return 0.0
                val v = a / b
                return if (v in 1.0..240.0) v else 0.0
            }
            val v = s.toDoubleOrNull() ?: return 0.0
            return if (v in 1.0..240.0) v else 0.0
        }

        fun parseIsoDurationSec(iso: String): Int {
            val m = Regex("PT(?:(\\d+(?:\\.\\d+)?)H)?(?:(\\d+(?:\\.\\d+)?)M)?(?:(\\d+(?:\\.\\d+)?)S)?", RegexOption.IGNORE_CASE)
                .find(iso) ?: return 0
            val h = m.groupValues[1].toDoubleOrNull() ?: 0.0
            val min = m.groupValues[2].toDoubleOrNull() ?: 0.0
            val s = m.groupValues[3].toDoubleOrNull() ?: 0.0
            return (h * 3600.0 + min * 60.0 + s).toInt()
        }

        fun formatQualityBadge(height: Int, fps: Double): String {
            if (height <= 0) return ""
            val base = if (height >= 2160) "4K" else "${height}p"
            return if (fps >= 50.0) "$base · ${fps.toInt()}fps" else base
        }

        fun bestDetectedQualityBadge(items: List<CapturedMediaItem>): String {
            val videos = items.filter { it.category != FilgerMediaCategory.SUBTITLE }
            val topByHeight = videos.filter { it.height > 0 }.maxByOrNull { it.height }
            if (topByHeight != null) {
                val base = if (topByHeight.height >= 2160) "4K" else "${topByHeight.height}p"
                return if (topByHeight.fps >= 50.0) "${base}${topByHeight.fps.toInt()}" else base
            }
            return videos.firstOrNull { it.quality.isNotBlank() }?.quality.orEmpty()
        }

        fun resolveRelativeUrl(baseUrl: String, ref: String): String {
            val trimmed = ref.trim()
            if (trimmed.isEmpty()) return ""
            return runCatching { URI(baseUrl).resolve(trimmed).toString() }.getOrDefault(trimmed)
        }

        fun parseHlsPlaylistMetadata(text: String, baseUrl: String): Pair<List<FilgerQualityVariant>, Int> {
            val lines = text.lines()
            val variants = mutableListOf<FilgerQualityVariant>()
            var durationSec = 0.0
            var pending: FilgerQualityVariant? = null

            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue
                if (line.startsWith("#EXTINF:")) {
                    val v = line.removePrefix("#EXTINF:").substringBefore(',').trim().toDoubleOrNull()
                    if (v != null && v > 0.0) durationSec += v
                    continue
                }
                if (line.startsWith("#EXT-X-STREAM-INF:")) {
                    val attrStr = line.removePrefix("#EXT-X-STREAM-INF:")
                    val attrs = mutableMapOf<String, String>()
                    for (m in HLS_ATTR_RE.findAll(attrStr)) {
                        val value = m.groupValues[3].ifEmpty { m.groupValues[4] }
                        attrs[m.groupValues[1]] = value
                    }
                    var w = 0
                    var h = 0
                    val res = attrs["RESOLUTION"].orEmpty().lowercase(Locale.ROOT)
                    if (res.contains('x')) {
                        val parts = res.split('x')
                        w = parts.getOrNull(0)?.toIntOrNull() ?: 0
                        h = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    }
                    val bw = attrs["AVERAGE-BANDWIDTH"]?.toLongOrNull()
                        ?: attrs["BANDWIDTH"]?.toLongOrNull()
                        ?: 0L
                    val fps = parseFrameRate(attrs["FRAME-RATE"].orEmpty())
                    val (vc, ac) = parseCodecPair(attrs["CODECS"].orEmpty())
                    val label = when {
                        h >= 2160 && fps >= 50.0 -> "4K 2160p · ${fps.toInt()}fps"
                        h >= 2160 -> "4K 2160p"
                        h > 0 && fps >= 50.0 -> "${h}p · ${fps.toInt()}fps"
                        h > 0 -> "${h}p"
                        bw > 0L -> formatFilgerBitrate(bw)
                        else -> "Stream"
                    }
                    pending = FilgerQualityVariant(
                        id = if (h > 0) "${h}p" else "v${variants.size + 1}",
                        label = label,
                        width = w,
                        height = h,
                        fps = fps,
                        bitrateBps = bw,
                        codec = vc,
                        audioCodec = ac,
                    )
                    continue
                }
                if (line.startsWith("#")) continue
                if (pending != null) {
                    variants.add(pending.copy(url = resolveRelativeUrl(baseUrl, line)))
                    pending = null
                }
            }

            val sorted = variants.sortedWith(compareByDescending<FilgerQualityVariant> { it.height }.thenByDescending { it.bitrateBps })
            val deduped = mutableListOf<FilgerQualityVariant>()
            val seen = mutableSetOf<String>()
            for (v in sorted) {
                val k = "${v.height}-${v.bitrateBps / 150000L}-${v.codec}"
                if (seen.add(k)) deduped.add(v)
            }
            return deduped to durationSec.toInt()
        }

        fun parseDashManifestMetadata(text: String): Pair<List<FilgerQualityVariant>, Int> {
            val durMatch = Regex("""mediaPresentationDuration="([^"]+)"""", RegexOption.IGNORE_CASE).find(text)
            val durationSec = durMatch?.groupValues?.getOrNull(1)?.let { parseIsoDurationSec(it) } ?: 0
            val variants = mutableListOf<FilgerQualityVariant>()
            val seen = mutableSetOf<String>()
            for (m in DASH_REP_RE.findAll(text)) {
                val attrs = m.groupValues[1]
                fun getAttr(name: String): String =
                    Regex("""$name="([^"]*)"""", RegexOption.IGNORE_CASE).find(attrs)?.groupValues?.getOrNull(1).orEmpty()

                val h = getAttr("height").toIntOrNull() ?: 0
                val w = getAttr("width").toIntOrNull() ?: 0
                if (h <= 0) continue
                val bw = getAttr("bandwidth").toLongOrNull() ?: 0L
                val fps = parseFrameRate(getAttr("frameRate"))
                val (vc, ac) = parseCodecPair(getAttr("codecs"))
                val k = "$h-${bw / 150000L}-$vc"
                if (!seen.add(k)) continue
                val estSize = if (durationSec > 0 && bw > 0L) (durationSec.toLong() * bw) / 8L else 0L
                val label = when {
                    h >= 2160 && fps >= 50.0 -> "4K 2160p · ${fps.toInt()}fps"
                    h >= 2160 -> "4K 2160p"
                    fps >= 50.0 -> "${h}p · ${fps.toInt()}fps"
                    else -> "${h}p"
                }
                variants.add(
                    FilgerQualityVariant(
                        id = "${h}p",
                        label = label,
                        width = w,
                        height = h,
                        fps = fps,
                        bitrateBps = bw,
                        codec = vc,
                        audioCodec = ac,
                        sizeBytes = estSize,
                    )
                )
            }
            val sorted = variants.sortedWith(compareByDescending<FilgerQualityVariant> { it.height }.thenByDescending { it.bitrateBps })
            return sorted to durationSec
        }
    }
}
