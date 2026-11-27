package com.example.browser.privacy

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

data class CleanUrlResult(
    val cleanedUrl: String,
    val strippedCount: Int,
)

object PrivacyUrlSanitizer {

    private val TRACKING_PARAM_EXACT = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid",
        "mc_cid", "mc_eid", "igshid", "igsh", "_hsenc", "_hsmi",
        "yclid", "ttclid", "twclid", "li_fat_id", "vero_id",
        "oly_anon_id", "oly_enc_id", "rb_clickid", "s_cid",
        "spm", "scm", "si", "ref_src", "ref_url", "mkt_tok",
        "wickedid", "zanpid", "irclickid", "ef_id", "cmpid",
    )

    private val TRACKING_PARAM_PREFIXES = listOf(
        "utm_", "hsa_", "pk_", "mtm_", "matomo_", "ga_", "stm_",
    )

    fun stripTrackingParameters(rawUrl: String): CleanUrlResult {
        if (!rawUrl.startsWith("http://", ignoreCase = true) &&
            !rawUrl.startsWith("https://", ignoreCase = true)
        ) {
            return CleanUrlResult(rawUrl, 0)
        }
        return runCatching {
            val uri = URI(rawUrl)
            val query = uri.rawQuery ?: return CleanUrlResult(rawUrl, 0)
            val pairs = query.split("&").filter { it.isNotEmpty() }
            val kept = mutableListOf<String>()
            var stripped = 0
            for (pair in pairs) {
                val keyRaw = pair.substringBefore("=")
                val key = runCatching { URLDecoder.decode(keyRaw, "UTF-8") }.getOrDefault(keyRaw).lowercase()
                val isTracker = key in TRACKING_PARAM_EXACT ||
                    TRACKING_PARAM_PREFIXES.any { key.startsWith(it) }
                if (isTracker) {
                    stripped++
                } else {
                    kept.add(pair)
                }
            }
            if (stripped == 0) return CleanUrlResult(rawUrl, 0)

            val rebuiltQuery = if (kept.isEmpty()) null else kept.joinToString("&")
            val rebuilt = URI(
                uri.scheme,
                uri.rawAuthority,
                uri.rawPath,
                rebuiltQuery,
                uri.rawFragment,
            ).toString()
            CleanUrlResult(rebuilt, stripped)
        }.getOrDefault(CleanUrlResult(rawUrl, 0))
    }

    fun unwrapRedirectAndAmp(rawUrl: String): String {
        if (!rawUrl.startsWith("http://", true) && !rawUrl.startsWith("https://", true)) {
            return rawUrl
        }
        return runCatching {
            val uri = URI(rawUrl)
            val host = uri.host?.lowercase().orEmpty()
            val path = uri.rawPath.orEmpty()
            val queryParams = parseQueryParams(uri.rawQuery)

            // Unwrap Google /url?q=... or /url?url=...
            if ((host.contains("google.") && path == "/url") ||
                (host == "l.facebook.com" || host == "lm.facebook.com") ||
                host == "out.reddit.com"
            ) {
                val target = queryParams["q"] ?: queryParams["url"] ?: queryParams["u"]
                if (!target.isNullOrBlank() && (target.startsWith("http://") || target.startsWith("https://"))) {
                    return target
                }
            }

            // Strip simple AMP query/suffix
            var clean = rawUrl
            if (clean.endsWith("/amp", ignoreCase = true) || clean.endsWith("/amp/", ignoreCase = true)) {
                clean = clean.removeSuffix("/").removeSuffix("/amp").removeSuffix("/AMP")
            }
            if (queryParams.containsKey("amp")) {
                val filtered = (uri.rawQuery ?: "")
                    .split("&")
                    .filter { it.isNotEmpty() && !it.substringBefore("=").equals("amp", ignoreCase = true) }
                val newQuery = if (filtered.isEmpty()) null else filtered.joinToString("&")
                clean = URI(uri.scheme, uri.rawAuthority, uri.rawPath, newQuery, uri.rawFragment).toString()
            }
            clean
        }.getOrDefault(rawUrl)
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        for (pair in rawQuery.split("&")) {
            if (pair.isEmpty()) continue
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) pair.substring(0, idx) else pair
            val valRaw = if (idx >= 0) pair.substring(idx + 1) else ""
            val decodedKey = runCatching { URLDecoder.decode(key, "UTF-8") }.getOrDefault(key)
            val decodedVal = runCatching { URLDecoder.decode(valRaw, "UTF-8") }.getOrDefault(valRaw)
            map[decodedKey] = decodedVal
        }
        return map
    }
}

object OfflineQrGenerator {
    fun generateMonoQrBitmap(
        content: String,
        sizePx: Int = 512,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
    ): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) foregroundColor else backgroundColor
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        }.getOrNull()
    }
}
