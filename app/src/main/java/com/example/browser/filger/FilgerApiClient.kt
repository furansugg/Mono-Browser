package com.example.browser.filger

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Pure Filger Server API client.
 * Sends download requests, media URLs, headers, and subtitles to the user's self-hosted Filger server
 * so 100% of downloading executes on the server rather than on the phone.
 */
class FilgerApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(serverUrl: String, apiToken: String): Result<FilgerConnectionInfo> = withContext(Dispatchers.IO) {
        val base = FilgerUrlNormalizer.normalizeServerUrl(serverUrl)
        val token = apiToken.trim()
        if (base.isBlank()) return@withContext Result.failure(IllegalArgumentException("Filger server URL is required"))
        if (token.isBlank()) return@withContext Result.failure(IllegalArgumentException("Filger API token is required"))

        runCatching {
            coroutineScope {
                val meDef = async { getJson(base, token, "/api/v1/auth/me") }
                val mountsDef = async { getJson(base, token, "/api/v1/mounts") }
                val statusDef = async { getJson(base, token, "/api/v1/downloads/status") }

                val meJson = meDef.await()
                val mountsJson = mountsDef.await()
                val statusJson = statusDef.await()

                val userObj = meJson.optJSONObject("user")
                    ?: throw IOException("Server did not return a valid Filger user profile")
                val username = userObj.optString("username", "")
                val displayName = userObj.optString("displayName", username).ifBlank { username }
                val role = userObj.optString("role", "user")

                val mounts = parseMounts(mountsJson.optJSONArray("mounts"))
                val status = parseStatus(statusJson.optJSONObject("status"))

                FilgerConnectionInfo(
                    username = username,
                    displayName = displayName,
                    role = role,
                    mounts = mounts,
                    status = status,
                )
            }
        }
    }

    suspend fun listMounts(settings: FilgerSettings): Result<List<FilgerMount>> = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) return@withContext Result.failure(IllegalStateException("Filger server not configured"))
        runCatching {
            val base = FilgerUrlNormalizer.normalizeServerUrl(settings.serverUrl)
            val json = getJson(base, settings.apiToken, "/api/v1/mounts")
            parseMounts(json.optJSONArray("mounts"))
        }
    }

    suspend fun listDirectories(
        settings: FilgerSettings,
        mountId: String,
        dirPath: String,
    ): Result<List<FilgerDirNode>> = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) return@withContext Result.failure(IllegalStateException("Filger server not configured"))
        if (mountId.isBlank()) return@withContext Result.success(emptyList())
        runCatching {
            val base = FilgerUrlNormalizer.normalizeServerUrl(settings.serverUrl)
            val encMount = URLEncoder.encode(mountId, "UTF-8")
            val encPath = URLEncoder.encode(dirPath.ifBlank { "/" }, "UTF-8")
            val json = getJson(base, settings.apiToken, "/api/v1/fs/tree?mount=$encMount&path=$encPath")
            val nodes = json.optJSONArray("nodes") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until nodes.length()) {
                    val obj = nodes.optJSONObject(i) ?: continue
                    add(
                        FilgerDirNode(
                            name = obj.optString("name", ""),
                            path = obj.optString("path", "/"),
                            hasChildren = obj.optBoolean("hasChildren", false),
                        )
                    )
                }
            }
        }
    }

    suspend fun sendDownload(
        settings: FilgerSettings,
        mountId: String,
        targetDir: String,
        url: String,
        engine: String = "auto",
        filename: String = "",
        quality: String = "",
        audioOnly: Boolean = false,
        subtitleLangs: String = "",
        subtitleAuto: Boolean = false,
        headers: Map<String, String> = emptyMap(),
        cookieHeader: String = "",
        includeCookies: Boolean = settings.includeCookies,
        subtitleTargets: List<FilgerSubtitleTarget> = emptyList(),
    ): Result<FilgerDownloadTask> = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Connect to your Filger server first"))
        }
        val base = FilgerUrlNormalizer.normalizeServerUrl(settings.serverUrl)
        runCatching {
            var resolvedMount = mountId.trim()
            if (resolvedMount.isBlank()) {
                val mounts = parseMounts(getJson(base, settings.apiToken, "/api/v1/mounts").optJSONArray("mounts"))
                resolvedMount = mounts.firstOrNull { it.isWritable }?.id
                    ?: throw IOException("No writable mount available on Filger server")
            }

            val headersObj = JSONObject()
            headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank() && !k.equals("Cookie", ignoreCase = true)) {
                    headersObj.put(k, v)
                }
            }
            if (includeCookies && cookieHeader.isNotBlank()) {
                headersObj.put("Cookie", cookieHeader.trim())
            }

            val bodyJson = JSONObject().apply {
                put("mount", resolvedMount)
                put("targetDir", targetDir.trim().ifBlank { "/" })
                put("url", url.trim())
                put("engine", engine.ifBlank { "auto" })
                if (filename.isNotBlank()) put("filename", filename.trim())
                if (quality.isNotBlank()) put("quality", quality.trim())
                if (audioOnly) put("audioOnly", true)
                if (subtitleLangs.isNotBlank()) put("subtitleLangs", subtitleLangs.trim())
                if (subtitleAuto) put("subtitleAuto", true)
                if (headersObj.length() > 0) put("headers", headersObj)
                if (subtitleTargets.isNotEmpty()) {
                    val subsArr = JSONArray()
                    subtitleTargets.take(6).forEach { sub ->
                        val extWithDot = when {
                            sub.ext.isBlank() -> ""
                            sub.ext.startsWith(".") -> sub.ext
                            else -> ".${sub.ext}"
                        }
                        subsArr.put(
                            JSONObject().apply {
                                put("lang", sub.lang.ifBlank { "und" })
                                put("url", sub.url)
                                if (extWithDot.isNotBlank()) put("ext", extWithDot)
                            }
                        )
                    }
                    put("subtitleTargets", subsArr)
                }
            }

            val respJson = postJson(base, settings.apiToken, "/api/v1/downloads", bodyJson)
            val taskObj = respJson.optJSONObject("download")
                ?: respJson.optJSONArray("downloads")?.optJSONObject(0)
                ?: throw IOException("Filger server accepted request but returned no task payload")
            parseTask(taskObj)
        }
    }

    suspend fun probeUrl(
        settings: FilgerSettings,
        url: String,
        headers: Map<String, String> = emptyMap(),
        cookieHeader: String = "",
        includeCookies: Boolean = settings.includeCookies,
    ): Result<FilgerProbeResult> = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Connect to your Filger server first"))
        }
        val base = FilgerUrlNormalizer.normalizeServerUrl(settings.serverUrl)
        runCatching {
            val headersObj = JSONObject()
            headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank() && !k.equals("Cookie", ignoreCase = true)) {
                    headersObj.put(k, v)
                }
            }
            if (includeCookies && cookieHeader.isNotBlank()) {
                headersObj.put("Cookie", cookieHeader.trim())
            }
            val bodyJson = JSONObject().apply {
                put("url", url.trim())
                if (headersObj.length() > 0) put("headers", headersObj)
            }
            val respJson = postJson(base, settings.apiToken, "/api/v1/downloads/probe", bodyJson)
            val probeObj = respJson.optJSONObject("probe")
                ?: throw IOException("Filger server probe returned empty metadata")
            parseProbeResult(probeObj)
        }
    }

    /** Lightweight text fetch of HLS (.m3u8) / DASH (.mpd) manifests (capped at 512 KB, never fetches video chunks). */
    suspend fun fetchManifestText(
        url: String,
        headers: Map<String, String> = emptyMap(),
        cookieHeader: String = "",
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val reqBuilder = Request.Builder().url(url).get()
            headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank() && !k.equals("Cookie", ignoreCase = true)) {
                    reqBuilder.header(k, v)
                }
            }
            if (cookieHeader.isNotBlank()) {
                reqBuilder.header("Cookie", cookieHeader)
            }
            val shortClient = httpClient.newBuilder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .build()
            shortClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val text = resp.peekBody(512L * 1024L).string()
                resp.request.url.toString() to text
            }
        }
    }

    suspend fun listDownloads(settings: FilgerSettings): Result<Pair<List<FilgerDownloadTask>, FilgerServerStatus>> =
        withContext(Dispatchers.IO) {
            if (!settings.isConfigured) {
                return@withContext Result.failure(IllegalStateException("Filger server not configured"))
            }
            runCatching {
                val base = FilgerUrlNormalizer.normalizeServerUrl(settings.serverUrl)
                val json = getJson(base, settings.apiToken, "/api/v1/downloads")
                val arr = json.optJSONArray("downloads")
                val tasks = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            arr.optJSONObject(i)?.let { add(parseTask(it)) }
                        }
                    }
                }
                val status = parseStatus(json.optJSONObject("status"))
                tasks to status
            }
        }

    suspend fun controlDownload(
        settings: FilgerSettings,
        taskId: String,
        action: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Filger server not configured"))
        }
        runCatching {
            val base = FilgerUrlNormalizer.normalizeServerUrl(settings.serverUrl)
            val safeId = URLEncoder.encode(taskId, "UTF-8")
            if (action == "delete") {
                deleteRequest(base, settings.apiToken, "/api/v1/downloads/$safeId")
            } else {
                val safeAction = URLEncoder.encode(action, "UTF-8")
                postJson(base, settings.apiToken, "/api/v1/downloads/$safeId/$safeAction", JSONObject())
            }
            Unit
        }
    }

    private fun getJson(baseUrl: String, token: String, path: String): JSONObject {
        val req = Request.Builder()
            .url("$baseUrl$path")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get()
            .build()
        return executeJson(req)
    }

    private fun postJson(baseUrl: String, token: String, path: String, body: JSONObject): JSONObject {
        val reqBody = body.toString().toRequestBody(jsonMediaType)
        val req = Request.Builder()
            .url("$baseUrl$path")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .post(reqBody)
            .build()
        return executeJson(req)
    }

    private fun deleteRequest(baseUrl: String, token: String, path: String): JSONObject {
        val req = Request.Builder()
            .url("$baseUrl$path")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .delete()
            .build()
        return executeJson(req)
    }

    private fun executeJson(request: Request): JSONObject {
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            val parsed = runCatching {
                if (raw.isNotBlank()) JSONObject(raw) else JSONObject()
            }.getOrNull()

            if (!resp.isSuccessful) {
                val serverErr = parsed?.optString("error").orEmpty()
                val msg = when {
                    serverErr.isNotBlank() -> serverErr
                    resp.code == 401 -> "Unauthorized (401): API token invalid or revoked"
                    resp.code == 403 -> "Forbidden (403): insufficient permissions on Filger server"
                    resp.code == 404 -> "Not Found (404): verify Filger server URL"
                    else -> "HTTP ${resp.code}: ${resp.message.ifBlank { "Request failed" }}"
                }
                throw IOException(msg)
            }
            return parsed ?: JSONObject()
        }
    }

    companion object {
        internal fun parseMounts(arr: JSONArray?): List<FilgerMount> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val disk = obj.optJSONObject("disk")
                    val perms = obj.optJSONObject("permissions")
                    val readOnly = obj.optBoolean("readOnly", false)
                    val canWrite = perms?.optBoolean("write", true) ?: true
                    add(
                        FilgerMount(
                            id = obj.optString("id", ""),
                            name = obj.optString("name", obj.optString("id", "Mount")),
                            rootPath = obj.optString("rootPath", ""),
                            readOnly = readOnly,
                            canWrite = canWrite,
                            freeBytes = disk?.optLong("freeBytes", 0L) ?: 0L,
                            totalBytes = disk?.optLong("totalBytes", 0L) ?: 0L,
                        )
                    )
                }
            }.filter { it.id.isNotBlank() }
        }

        internal fun parseStatus(obj: JSONObject?): FilgerServerStatus {
            if (obj == null) return FilgerServerStatus()
            return FilgerServerStatus(
                enabled = obj.optBoolean("enabled", true),
                httpReady = obj.optBoolean("httpReady", true),
                ffmpegReady = obj.optBoolean("ffmpegReady", false),
                ffmpegVersion = obj.optString("ffmpegVersion", ""),
                ytdlpReady = obj.optBoolean("ytdlpReady", false),
                ytdlpVersion = obj.optString("ytdlpVersion", ""),
                maxConcurrent = obj.optInt("maxConcurrent", 2),
            )
        }

        internal fun parseTask(obj: JSONObject): FilgerDownloadTask {
            return FilgerDownloadTask(
                id = obj.optString("id", ""),
                mountId = obj.optString("mountId", ""),
                mountName = obj.optString("mountName", ""),
                targetDir = obj.optString("targetDir", "/"),
                url = obj.optString("url", ""),
                engine = obj.optString("engine", "auto"),
                resolvedEngine = obj.optString("resolvedEngine", ""),
                filename = obj.optString("filename", "").ifBlank { obj.optString("url", "") },
                status = obj.optString("status", "queued"),
                downloadedBytes = obj.optLong("downloadedBytes", 0L),
                totalBytes = obj.optLong("totalBytes", 0L),
                speedBps = obj.optLong("speedBps", 0L),
                etaSec = obj.optLong("etaSec", 0L),
                progress = obj.optInt("progress", 0),
                resumable = obj.optBoolean("resumable", false),
                error = obj.optString("error", ""),
                createdAt = obj.optString("createdAt", ""),
            )
        }

        internal fun parseProbeResult(obj: JSONObject): FilgerProbeResult {
            val qArr = obj.optJSONArray("qualities")
            val qualities = buildList {
                if (qArr != null) {
                    for (i in 0 until qArr.length()) {
                        val q = qArr.optJSONObject(i) ?: continue
                        add(
                            FilgerQualityVariant(
                                id = q.optString("id", "best"),
                                label = q.optString("label", q.optString("id", "Best")),
                                width = q.optInt("width", 0),
                                height = q.optInt("height", 0),
                                fps = q.optDouble("fps", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                                bitrateBps = q.optLong("bitrateBps", 0L),
                                codec = q.optString("codec", ""),
                                audioCodec = q.optString("audioCodec", ""),
                                sizeBytes = q.optLong("sizeBytes", 0L),
                                url = q.optString("url", ""),
                            )
                        )
                    }
                }
            }
            val sArr = obj.optJSONArray("subtitles")
            val subs = buildList {
                if (sArr != null) {
                    for (i in 0 until sArr.length()) {
                        val s = sArr.optJSONObject(i) ?: continue
                        val fmtsArr = s.optJSONArray("formats")
                        val fmts = buildList {
                            if (fmtsArr != null) {
                                for (j in 0 until fmtsArr.length()) {
                                    val f = fmtsArr.optString(j, "")
                                    if (f.isNotBlank()) add(f)
                                }
                            }
                        }
                        add(
                            FilgerProbeSubtitle(
                                lang = s.optString("lang", "und"),
                                label = s.optString("label", ""),
                                formats = fmts,
                                auto = s.optBoolean("auto", false),
                                url = s.optString("url", ""),
                            )
                        )
                    }
                }
            }
            return FilgerProbeResult(
                url = obj.optString("url", ""),
                kind = obj.optString("kind", "direct"),
                engine = obj.optString("engine", "auto"),
                engineReady = obj.optBoolean("engineReady", true),
                engineHint = obj.optString("engineHint", ""),
                title = obj.optString("title", ""),
                filename = obj.optString("filename", ""),
                totalBytes = obj.optLong("totalBytes", 0L),
                durationSec = obj.optDouble("durationSec", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                width = obj.optInt("width", 0),
                height = obj.optInt("height", 0),
                fps = obj.optDouble("fps", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                bitrateBps = obj.optLong("bitrateBps", 0L),
                videoCodec = obj.optString("videoCodec", ""),
                audioCodec = obj.optString("audioCodec", ""),
                extractor = obj.optString("extractor", ""),
                qualities = qualities,
                subtitles = subs,
            )
        }
    }
}
