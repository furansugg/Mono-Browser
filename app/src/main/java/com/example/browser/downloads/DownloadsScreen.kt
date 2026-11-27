package com.example.browser.downloads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.storage.DownloadEntity
import com.example.browser.storage.DownloadStatus
import com.example.ui.theme.MonoTheme

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    onBack: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (DownloadEntity) -> Unit,
    onOpen: (DownloadEntity) -> Unit,
    onShare: (DownloadEntity) -> Unit,
    onExportToDevice: (DownloadEntity) -> Unit,
    onClearFinished: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette

    Scaffold(
        containerColor = palette.bgPrimary,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Text("Downloads", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                }
                if (downloads.isNotEmpty()) {
                    IconButton(onClick = onClearFinished) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear finished", tint = palette.textSecondary)
                    }
                }
            }

            if (downloads.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No Downloads", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Files you download appear here with pause, resume, and share.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(downloads, key = { it.id }) { item ->
                        val status = runCatching { DownloadStatus.valueOf(item.status) }.getOrDefault(DownloadStatus.FAILED)
                        val progress = if (item.totalBytes > 0L) {
                            (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.bgCard)
                                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${item.mimeType} · ${formatByteCount(item.downloadedBytes)}" +
                                            if (item.totalBytes > 0L) " / ${formatByteCount(item.totalBytes)}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Text(
                                    text = status.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }

                            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED || status == DownloadStatus.QUEUED) {
                                if (item.totalBytes > 0L) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = palette.accent,
                                        trackColor = palette.border,
                                    )
                                } else if (status == DownloadStatus.DOWNLOADING) {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = palette.accent,
                                        trackColor = palette.border,
                                    )
                                }
                            }

                            if (item.errorMessage != null && status == DownloadStatus.FAILED) {
                                Text(item.errorMessage, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                when (status) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        IconButton(onClick = { onPause(item.id) }) {
                                            Icon(Icons.Default.Pause, contentDescription = "Pause", tint = palette.textPrimary)
                                        }
                                        IconButton(onClick = { onCancel(item.id) }) {
                                            Icon(Icons.Default.Close, contentDescription = "Cancel", tint = palette.textSecondary)
                                        }
                                    }
                                    DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                                        IconButton(onClick = { onResume(item.id) }) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = palette.textPrimary)
                                        }
                                        IconButton(onClick = { onDelete(item) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.textSecondary)
                                        }
                                    }
                                    DownloadStatus.COMPLETED -> {
                                        IconButton(onClick = { onOpen(item) }) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open file", tint = palette.textPrimary)
                                        }
                                        IconButton(onClick = { onShare(item) }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share file", tint = palette.textPrimary)
                                        }
                                        IconButton(onClick = { onExportToDevice(item) }) {
                                            Icon(Icons.Default.SaveAlt, contentDescription = "Save to Downloads", tint = palette.textSecondary)
                                        }
                                        IconButton(onClick = { onDelete(item) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete file", tint = palette.textSecondary)
                                        }
                                    }
                                    DownloadStatus.CANCELLED -> {
                                        IconButton(onClick = { onDelete(item) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = palette.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
