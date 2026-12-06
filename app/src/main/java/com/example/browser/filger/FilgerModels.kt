package com.example.browser.filger

import com.example.browser.engine.EngineDownloadRequest
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.Locale

enum class FilgerMediaCategory(val label: String) {
    STREAM("Stream"),
    VIDEO("Video"),
    AUDIO("Audio"),
    SUBTITLE("Subtitle"),
}

data class FilgerSettings(
    val serverUrl: String = "",
    val apiToken: String = "",
    val defaultMountId: String = "",
    val defaultTargetDir: String = "/",
    val autoPairSubtitles: Boolean = true,
    val includeCookies: Boolean = false,
    val filterSegments: Boolean = true,
    val showFloatingPill: Boolean = true,
    val interceptDownloadsToServer: Boolean = true,
    val connectedUsername: String = "",
    val connectedRole: String = "",
) {
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && apiToken.isNotBlank()

    val serverHost: String
        get() = runCatching {
            val uri = URI(FilgerUrlNormalizer.normalizeServerUrl(serverUrl))
            val host = uri.host.orEmpty()
            if (uri.port > 0) "$host:${uri.port}" else host
        }.getOrDefault(serverUrl)
}

data class FilgerMount(
    val id: String,
    val name: String,
    val rootPath: String = "",
    val readOnly: Boolean = false,
    val canWrite: Boolean = true,
    val freeBytes: Long = 0L,
    val totalBytes: Long = 0L,
) {
    val isWritable: Boolean
        get() = !readOnly && canWrite
}

data class FilgerDirNode(
    val name: String,
    val path: String,
    val hasChildren: Boolean = false,
)

data class FilgerServerStatus(
    val enabled: Boolean = true,
    val httpReady: Boolean = true,
    val ffmpegReady: Boolean = false,
    val ffmpegVersion: String = "",
    val ytdlpReady: Boolean = false,
    val ytdlpVersion: String = "",
    val maxConcurrent: Int = 2,
)

data class FilgerConnectionInfo(
    val username: String,
    val displayName: String,
    val role: String,
    val mounts: List<FilgerMount>,
    val status: FilgerServerStatus,
)

data class FilgerSubtitleTarget(
    val lang: String,
    val url: String,
    val ext: String = "",
)

data class FilgerQualityVariant(
    val id: String,
    val label: String,
    val width: Int = 0,
    val height: Int = 0,
    val fps: Double = 0.0,
    val bitrateBps: Long = 0L,
    val codec: String = "",
    val audioCodec: String = "",
    val sizeBytes: Long = 0L,
    val url: String = "",
)

data class FilgerProbeSubtitle(
    val lang: String,
    val label: String,
    val formats: List<String> = emptyList(),
    val auto: Boolean = false,
    val url: String = "",
)

data class FilgerProbeResult(
    val url: String,
    val kind: String,
    val engine: String,
    val engineReady: Boolean,
    val engineHint: String = "",
    val title: String = "",
    val filename: String = "",
    val totalBytes: Long = 0L,
    val durationSec: Double = 0.0,
    val width: Int = 0,
    val height: Int = 0,
    val fps: Double = 0.0,
    val bitrateBps: Long = 0L,
    val videoCodec: String = "",
    val audioCodec: String = "",
    val extractor: String = "",
    val qualities: List<FilgerQualityVariant> = emptyList(),
    val subtitles: List<FilgerProbeSubtitle> = emptyList(),
)

data class FilgerProbeState(
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val cookieHeader: String = "",
    val loading: Boolean = true,
    val error: String? = null,
    val result: FilgerProbeResult? = null,
    val selectedQualityId: String = "best",
    val includeSubtitles: Boolean = true,
)

data class FilgerDownloadTask(
    val id: String,
    val mountId: String,
    val mountName: String,
    val targetDir: String,
    val url: String,
    val engine: String,
    val resolvedEngine: String,
    val filename: String,
    val status: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBps: Long,
    val etaSec: Long,
    val progress: Int,
    val resumable: Boolean,
    val error: String,
    val createdAt: String,
) {
    val isActive: Boolean
        get() = status == "queued" || status == "running"
}

data class CapturedMediaItem(
    val id: String,
    val key: String,
    val url: String,
    val category: FilgerMediaCategory,
    val format: String,
    val ext: String,
    val filename: String,
    val suggestedName: String,
    val lang: String = "",
    val quality: String = "",
    val engine: String = "auto",
    val headers: Map<String, String> = emptyMap(),
    val cookieHeader: String = "",
    val source: String = "network",
    val capturedAt: Long = System.currentTimeMillis(),
    val width: Int = 0,
    val height: Int = 0,
    val fps: Double = 0.0,
    val bitrateBps: Long = 0L,
    val videoCodec: String = "",
    val audioCodec: String = "",
    val durationSec: Int = 0,
    val estSizeBytes: Long = 0L,
    val variants: List<FilgerQualityVariant> = emptyList(),
    val manifestParsed: Boolean = false,
)

data class PendingFilgerDownloadChoice(
    val request: EngineDownloadRequest,
    val pageUrl: String,
    val pageTitle: String,
    val cookieHeader: String,
)

data class QuickConnectPayload(
    val url: String,
    val token: String,
    val mount: String = "",
    val dir: String = "/",
)

object FilgerUrlNormalizer {
    private val LOCAL_HOST_PREFIXES = listOf("localhost", "127.0.0.1", "10.", "192.168.", "172.16.", "172.17.", "172.18.", "172.19.", "172.2", "172.3")

    fun normalizeServerUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            val lower = trimmed.lowercase(Locale.ROOT)
            val isLocal = LOCAL_HOST_PREFIXES.any { lower.startsWith(it) }
            if (isLocal) "http://$trimmed" else "https://$trimmed"
        }
        return runCatching {
            val uri = URI(withScheme)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return withScheme.trimEnd('/')
            val host = uri.host ?: return withScheme.trimEnd('/')
            val portPart = if (uri.port > 0 && !((scheme == "http" && uri.port == 80) || (scheme == "https" && uri.port == 443))) {
                ":${uri.port}"
            } else {
                ""
            }
            var path = uri.rawPath.orEmpty().trimEnd('/')
            val apiIdx = path.indexOf("/api/")
            if (apiIdx >= 0) {
                path = path.substring(0, apiIdx)
            } else if (path == "/api" || path == "/downloads") {
                path = ""
            }
            "$scheme://$host$portPart$path"
        }.getOrDefault(withScheme.trimEnd('/'))
    }

    fun originOf(rawUrl: String): String {
        if (rawUrl.isBlank()) return ""
        return runCatching {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return ""
            val host = uri.host?.lowercase(Locale.ROOT) ?: return ""
            val portPart = if (uri.port > 0 && !((scheme == "http" && uri.port == 80) || (scheme == "https" && uri.port == 443))) {
                ":${uri.port}"
            } else {
                ""
            }
            "$scheme://$host$portPart"
        }.getOrDefault("")
    }

    fun ensureRefererUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            return ""
        }
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme ?: return trimmed
            val authority = uri.rawAuthority ?: return trimmed
            val path = uri.rawPath.takeUnless { it.isNullOrEmpty() } ?: "/"
            val query = uri.rawQuery?.let { "?$it" }.orEmpty()
            "$scheme://$authority$path$query"
        }.getOrDefault(trimmed)
    }

    fun extractUrlFromSharedText(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val match = Regex("https?://[^\\s<>\"'\\])]+", RegexOption.IGNORE_CASE).find(rawText)
        return match?.value?.trimEnd('.', ',', ';', ':', '!', ')', ']', '}')
    }
}

object FilgerQuickConnect {
    fun decode(rawInput: String): Result<QuickConnectPayload> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Quick-Connect code is empty"))
        }
        val jsonText = when {
            trimmed.startsWith("{") -> trimmed
            trimmed.startsWith("filger-connect:", ignoreCase = true) -> {
                val encoded = trimmed.substringAfter(":").trim()
                decodeBase64UrlToUtf8(encoded)
                    ?: return Result.failure(IllegalArgumentException("Invalid filger-connect code encoding"))
            }
            else -> {
                decodeBase64UrlToUtf8(trimmed)
                    ?: return Result.failure(IllegalArgumentException("Unrecognized Quick-Connect code format"))
            }
        }
        return runCatching {
            val obj = JSONObject(jsonText)
            val url = FilgerUrlNormalizer.normalizeServerUrl(obj.optString("url", ""))
            val token = obj.optString("token", "").trim()
            if (url.isBlank() || token.isBlank()) {
                throw IllegalArgumentException("Quick-Connect code is missing server URL or API token")
            }
            val mount = obj.optString("mount", "").trim()
            val dir = obj.optString("dir", "/").trim().ifBlank { "/" }
            QuickConnectPayload(url = url, token = token, mount = mount, dir = dir)
        }
    }

    /** Pure-Kotlin RFC 4648 Base64/Base64URL decoder compatible with Android API 24+ and JVM tests. */
    internal fun decodeBase64UrlToUtf8(encoded: String): String? {
        val clean = encoded.trim().replace("\r", "").replace("\n", "").replace(" ", "")
        if (clean.isEmpty()) return null
        val out = ByteArrayOutputStream((clean.length * 3) / 4 + 4)
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            if (ch == '=') break
            val value = when (ch) {
                in 'A'..'Z' -> ch.code - 'A'.code
                in 'a'..'z' -> ch.code - 'a'.code + 26
                in '0'..'9' -> ch.code - '0'.code + 52
                '+', '-' -> 62
                '/', '_' -> 63
                else -> return null
            }
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
            }
        }
        val bytes = out.toByteArray()
        if (bytes.isEmpty()) return null
        return String(bytes, Charsets.UTF_8)
    }
}

fun formatFilgerBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var idx = 0
    while (value >= 1024.0 && idx < units.lastIndex) {
        value /= 1024.0
        idx++
    }
    return if (idx == 0) "${bytes} B" else String.format(Locale.US, "%.1f %s", value, units[idx])
}

fun formatFilgerSpeed(bps: Long): String {
    if (bps <= 0L) return ""
    return "${formatFilgerBytes(bps)}/s"
}

fun formatFilgerEta(etaSec: Long): String {
    if (etaSec <= 0L) return ""
    val h = etaSec / 3600
    val m = (etaSec % 3600) / 60
    val s = etaSec % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}

fun formatFilgerBitrate(bps: Long): String {
    if (bps <= 0L) return ""
    return if (bps >= 1_000_000L) {
        String.format(Locale.US, "%.1f Mbps", bps / 1_000_000.0)
    } else {
        "${bps / 1000L} kbps"
    }
}

fun formatFilgerDuration(totalSeconds: Int): String {
    if (totalSeconds <= 0) return ""
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

fun shortFilgerQualityLabel(id: String): String = when (id.lowercase(Locale.ROOT)) {
    "2160p", "4k" -> "4K"
    "1440p" -> "1440p"
    "1080p" -> "1080p"
    "720p" -> "720p"
    "480p" -> "480p"
    "360p" -> "360p"
    "audio-mp3" -> "MP3"
    "audio-m4a" -> "M4A"
    else -> "Best"
}
