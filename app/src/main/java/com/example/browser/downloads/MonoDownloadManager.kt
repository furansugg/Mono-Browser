package com.example.browser.downloads

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import com.example.browser.engine.EngineDownloadRequest
import com.example.browser.storage.DownloadDao
import com.example.browser.storage.DownloadEntity
import com.example.browser.storage.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class MonoDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadsDir = File(context.filesDir, "downloads").apply { mkdirs() }
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val downloadsFlow: Flow<List<DownloadEntity>> = downloadDao.observeAll()

    fun enqueueDownload(req: EngineDownloadRequest): String {
        val id = UUID.randomUUID().toString()
        val guessedName = URLUtil.guessFileName(req.url, req.contentDisposition, req.mimeType)
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "download_${System.currentTimeMillis()}" }
        val uniqueFile = resolveUniqueFile(guessedName)
        val mime = req.mimeType?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(uniqueFile.extension.lowercase())
            ?: "application/octet-stream"

        val entity = DownloadEntity(
            id = id,
            url = req.url,
            fileName = uniqueFile.name,
            mimeType = mime,
            localPath = uniqueFile.absolutePath,
            totalBytes = req.contentLength,
            downloadedBytes = 0L,
            status = DownloadStatus.QUEUED.name,
        )

        scope.launch {
            downloadDao.upsert(entity)
            startOrResumeInternal(entity, req.userAgent)
        }
        return id
    }

    fun pauseDownload(id: String) {
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            if (current.status == DownloadStatus.DOWNLOADING.name || current.status == DownloadStatus.QUEUED.name) {
                downloadDao.upsert(current.copy(status = DownloadStatus.PAUSED.name))
            }
        }
    }

    fun resumeDownload(id: String) {
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            if (current.status == DownloadStatus.PAUSED.name || current.status == DownloadStatus.FAILED.name) {
                startOrResumeInternal(current, "MonoBrowser/1.0")
            }
        }
    }

    fun cancelDownload(id: String) {
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            runCatching { File(current.localPath).delete() }
            downloadDao.upsert(current.copy(status = DownloadStatus.CANCELLED.name))
        }
    }

    fun deleteDownload(entity: DownloadEntity) {
        activeJobs.remove(entity.id)?.cancel()
        scope.launch {
            runCatching { File(entity.localPath).delete() }
            downloadDao.deleteById(entity.id)
        }
    }

    fun clearFinished() {
        scope.launch {
            downloadDao.clearFinished()
        }
    }

    fun openDownloadedFile(entity: DownloadEntity): Result<Unit> = runCatching {
        val file = File(entity.localPath)
        require(file.exists()) { "Downloaded file no longer exists on disk." }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, entity.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open ${entity.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareDownloadedFile(entity: DownloadEntity): Result<Unit> = runCatching {
        val file = File(entity.localPath)
        require(file.exists()) { "Downloaded file no longer exists on disk." }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = entity.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${entity.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    suspend fun exportToPublicDownloads(entity: DownloadEntity): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(entity.localPath)
            require(sourceFile.exists()) { "File not found" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, entity.fileName)
                    put(MediaStore.Downloads.MIME_TYPE, entity.mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MonoBrowser")
                }
                val resolver = context.contentResolver
                val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create public download entry")
                resolver.openOutputStream(destUri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Could not write to public downloads")
                destUri
            } else {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", sourceFile)
            }
        }
    }

    private fun startOrResumeInternal(entity: DownloadEntity, userAgent: String) {
        activeJobs[entity.id]?.cancel()
        val job = scope.launch {
            val targetFile = File(entity.localPath)
            val existingBytes = if (targetFile.exists()) targetFile.length() else 0L
            try {
                downloadDao.upsert(
                    entity.copy(
                        downloadedBytes = existingBytes,
                        status = DownloadStatus.DOWNLOADING.name,
                        errorMessage = null,
                    )
                )

                val requestBuilder = Request.Builder()
                    .url(entity.url)
                    .header("User-Agent", userAgent)
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        error("Server returned HTTP ${response.code}")
                    }
                    val body = response.body ?: error("Empty response body")
                    val isResumed = response.code == 206 && existingBytes > 0L
                    val acceptsRange = response.header("Accept-Ranges")?.contains("bytes", true) == true ||
                        response.code == 206
                    val contentLength = body.contentLength()
                    val totalSize = if (contentLength > 0L) {
                        if (isResumed) existingBytes + contentLength else contentLength
                    } else {
                        entity.totalBytes
                    }

                    if (!isResumed && targetFile.exists()) {
                        targetFile.delete()
                    }

                    var downloaded = if (isResumed) existingBytes else 0L
                    var lastReportTime = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile, isResumed).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastReportTime > 250L) {
                                    lastReportTime = now
                                    downloadDao.upsert(
                                        entity.copy(
                                            totalBytes = totalSize,
                                            downloadedBytes = downloaded,
                                            status = DownloadStatus.DOWNLOADING.name,
                                            supportsRange = acceptsRange,
                                        )
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    downloadDao.upsert(
                        entity.copy(
                            totalBytes = if (totalSize > 0L) totalSize else downloaded,
                            downloadedBytes = downloaded,
                            status = DownloadStatus.COMPLETED.name,
                            supportsRange = acceptsRange,
                        )
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                downloadDao.upsert(
                    entity.copy(
                        downloadedBytes = if (targetFile.exists()) targetFile.length() else entity.downloadedBytes,
                        status = DownloadStatus.FAILED.name,
                        errorMessage = t.message ?: "Download failed",
                    )
                )
            } finally {
                activeJobs.remove(entity.id)
            }
        }
        activeJobs[entity.id] = job
    }

    private fun resolveUniqueFile(baseName: String): File {
        var candidate = File(downloadsDir, baseName)
        if (!candidate.exists()) return candidate
        val dotIdx = baseName.lastIndexOf('.')
        val stem = if (dotIdx > 0) baseName.substring(0, dotIdx) else baseName
        val ext = if (dotIdx > 0) baseName.substring(dotIdx) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(downloadsDir, "${stem}_$counter$ext")
            counter++
        }
        return candidate
    }
}

fun formatByteCount(bytes: Long): String {
    if (bytes < 0L) return "Unknown size"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}
