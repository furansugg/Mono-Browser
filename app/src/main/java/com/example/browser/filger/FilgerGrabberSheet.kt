package com.example.browser.filger

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoErrorMuted
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.MonoWarningMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FilgerBlue = Color(0xFF3B82F6)
private val FilgerGreen = Color(0xFF10B981)
private val FilgerAmber = Color(0xFFF59E0B)
private val FilgerPurple = Color(0xFFA855F7)

@Composable
fun FilgerFloatingGrabberPill(
    mediaCount: Int,
    subtitleCount: Int,
    activeQueueCount: Int,
    topQualityLabel: String = "",
    isYtdlpFriendly: Boolean,
    isConnected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    val pillBg = if (isConnected) palette.bgElevated else palette.bgCard
    val accentDot = when {
        !isConnected -> FilgerAmber
        mediaCount > 0 || activeQueueCount > 0 -> FilgerGreen
        else -> FilgerBlue
    }
    val countPart = when {
        mediaCount > 0 && subtitleCount > 0 -> "$mediaCount+$subtitleCount"
        mediaCount > 0 -> "$mediaCount"
        else -> ""
    }
    val label = when {
        topQualityLabel.isNotBlank() && countPart.isNotBlank() -> "Filger · $topQualityLabel · $countPart"
        countPart.isNotBlank() -> "Filger · $countPart"
        activeQueueCount > 0 -> "Filger · $activeQueueCount DL"
        isYtdlpFriendly -> "Filger · yt-dlp"
        else -> "Filger"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(pillBg.copy(alpha = 0.94f))
            .border(1.dp, accentDot.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accentDot),
        )
        Icon(
            imageVector = Icons.Default.CloudDownload,
            contentDescription = "Open Filger Client",
            tint = palette.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilgerGrabberSheet(
    initialTab: Int,
    prefillUrl: String?,
    pageUrl: String,
    pageTitle: String,
    settings: FilgerSettings,
    mounts: List<FilgerMount>,
    serverStatus: FilgerServerStatus?,
    capturedItems: List<CapturedMediaItem>,
    serverQueue: List<FilgerDownloadTask>,
    probeState: FilgerProbeState? = null,
    queueLoading: Boolean,
    busy: Boolean,
    connectionError: String?,
    onDismiss: () -> Unit,
    onConnectQuickCode: (String) -> Unit,
    onConnectManual: (String, String) -> Unit,
    onDisconnect: () -> Unit,
    onSelectDestination: (mountId: String, targetDir: String) -> Unit,
    onListDirs: suspend (mountId: String, dirPath: String) -> Result<List<FilgerDirNode>>,
    onSendMediaItem: (item: CapturedMediaItem, engine: String, customFilename: String, selectedVariant: FilgerQualityVariant?) -> Unit,
    onSendUrl: (url: String, engine: String, filename: String, quality: String, audioOnly: Boolean) -> Unit,
    onProbeUrl: (url: String, headers: Map<String, String>, cookieHeader: String) -> Unit = { _, _, _ -> },
    onSelectProbeQuality: (String) -> Unit = {},
    onToggleProbeSubtitles: (Boolean) -> Unit = {},
    onDismissProbe: () -> Unit = {},
    onSendProbe: () -> Unit = {},
    onScanDom: () -> Unit,
    onClearCaptured: () -> Unit,
    onRefreshQueue: () -> Unit,
    onControlTask: (taskId: String, action: String) -> Unit,
    onOpenFilgerWeb: () -> Unit,
    onToggleAutoPairSubs: (Boolean) -> Unit,
    onToggleIncludeCookies: (Boolean) -> Unit,
    onToggleFilterSegments: (Boolean) -> Unit,
    onToggleFloatingPill: (Boolean) -> Unit,
    onToggleInterceptDownloads: (Boolean) -> Unit,
) {
    val palette = MonoTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab, settings.isConfigured) {
        mutableIntStateOf(
            if (!settings.isConfigured && initialTab == 0 && prefillUrl.isNullOrBlank()) 2 else initialTab.coerceIn(0, 2)
        )
    }
    var selectedEngine by remember { mutableStateOf("auto") }
    var manualUrlInput by remember(prefillUrl) { mutableStateOf(prefillUrl.orEmpty()) }
    var showFolderPicker by remember { mutableStateOf(false) }

    // Poll server queue while Queue tab is open
    LaunchedEffect(selectedTab, settings.isConfigured) {
        if (selectedTab == 1 && settings.isConfigured) {
            while (true) {
                onRefreshQueue()
                delay(2500L)
            }
        }
    }

    val activeQueueCount = serverQueue.count { it.isActive }
    val writableMounts = remember(mounts) { mounts.filter { it.isWritable } }
    val activeMount = remember(writableMounts, settings.defaultMountId) {
        writableMounts.firstOrNull { it.id == settings.defaultMountId } ?: writableMounts.firstOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgSecondary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FilgerBlue.copy(alpha = 0.18f))
                            .border(1.dp, FilgerBlue.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = FilgerBlue,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Filger Server Client",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (settings.isConfigured) FilgerGreen else FilgerAmber),
                            )
                            Text(
                                text = if (settings.isConfigured) {
                                    val userPart = settings.connectedUsername.takeIf { it.isNotBlank() }?.let { "$it@" }.orEmpty()
                                    "$userPart${settings.serverHost}"
                                } else {
                                    "Not connected · downloads run on your server"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (settings.isConfigured) {
                    IconButton(onClick = onOpenFilgerWeb, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Filger Web UI",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Tab selector bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val mediaLabel = if (capturedItems.isNotEmpty()) "Media (${capturedItems.size})" else "Media"
                val queueLabel = if (activeQueueCount > 0) "Queue ($activeQueueCount)" else "Queue"
                FilgerSegmentTab(
                    label = mediaLabel,
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                )
                FilgerSegmentTab(
                    label = queueLabel,
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                )
                FilgerSegmentTab(
                    label = "Server",
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f),
                )
            }

            // Content body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 500.dp),
            ) {
                when (selectedTab) {
                    0 -> FilgerMediaTab(
                        pageUrl = pageUrl,
                        pageTitle = pageTitle,
                        settings = settings,
                        writableMounts = writableMounts,
                        activeMount = activeMount,
                        serverStatus = serverStatus,
                        capturedItems = capturedItems,
                        probeState = probeState,
                        selectedEngine = selectedEngine,
                        manualUrlInput = manualUrlInput,
                        busy = busy,
                        onSelectEngine = { selectedEngine = it },
                        onManualUrlChange = { manualUrlInput = it },
                        onSelectMount = { mountId -> onSelectDestination(mountId, "/") },
                        onOpenFolderPicker = { showFolderPicker = true },
                        onSendMediaItem = onSendMediaItem,
                        onSendUrl = { u, eng, fn, q, audio ->
                            onSendUrl(u, eng, fn, q, audio)
                            if (u == manualUrlInput.trim()) manualUrlInput = ""
                        },
                        onProbeUrl = onProbeUrl,
                        onSelectProbeQuality = onSelectProbeQuality,
                        onToggleProbeSubtitles = onToggleProbeSubtitles,
                        onDismissProbe = onDismissProbe,
                        onSendProbe = onSendProbe,
                        onScanDom = onScanDom,
                        onClearCaptured = onClearCaptured,
                        onGoToServerTab = { selectedTab = 2 },
                    )

                    1 -> FilgerQueueTab(
                        settings = settings,
                        serverQueue = serverQueue,
                        queueLoading = queueLoading,
                        onRefresh = onRefreshQueue,
                        onControlTask = onControlTask,
                        onGoToServerTab = { selectedTab = 2 },
                    )

                    else -> FilgerServerSettingsTab(
                        settings = settings,
                        serverStatus = serverStatus,
                        busy = busy,
                        connectionError = connectionError,
                        onConnectQuickCode = onConnectQuickCode,
                        onConnectManual = onConnectManual,
                        onDisconnect = onDisconnect,
                        onToggleAutoPairSubs = onToggleAutoPairSubs,
                        onToggleIncludeCookies = onToggleIncludeCookies,
                        onToggleFilterSegments = onToggleFilterSegments,
                        onToggleFloatingPill = onToggleFloatingPill,
                        onToggleInterceptDownloads = onToggleInterceptDownloads,
                    )
                }
            }
        }
    }

    if (showFolderPicker && activeMount != null) {
        FilgerFolderPickerDialog(
            mount = activeMount,
            initialPath = settings.defaultTargetDir,
            onListDirs = onListDirs,
            onDismiss = { showFolderPicker = false },
            onConfirm = { chosenPath ->
                onSelectDestination(activeMount.id, chosenPath)
                showFolderPicker = false
            },
        )
    }
}

@Composable
private fun FilgerSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MonoTheme.palette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) palette.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) palette.onAccent else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilgerMediaTab(
    pageUrl: String,
    pageTitle: String,
    settings: FilgerSettings,
    writableMounts: List<FilgerMount>,
    activeMount: FilgerMount?,
    serverStatus: FilgerServerStatus?,
    capturedItems: List<CapturedMediaItem>,
    probeState: FilgerProbeState?,
    selectedEngine: String,
    manualUrlInput: String,
    busy: Boolean,
    onSelectEngine: (String) -> Unit,
    onManualUrlChange: (String) -> Unit,
    onSelectMount: (String) -> Unit,
    onOpenFolderPicker: () -> Unit,
    onSendMediaItem: (CapturedMediaItem, String, String, FilgerQualityVariant?) -> Unit,
    onSendUrl: (String, String, String, String, Boolean) -> Unit,
    onProbeUrl: (String, Map<String, String>, String) -> Unit,
    onSelectProbeQuality: (String) -> Unit,
    onToggleProbeSubtitles: (Boolean) -> Unit,
    onDismissProbe: () -> Unit,
    onSendProbe: () -> Unit,
    onScanDom: () -> Unit,
    onClearCaptured: () -> Unit,
    onGoToServerTab: () -> Unit,
) {
    val palette = MonoTheme.palette
    var mountMenuExpanded by remember { mutableStateOf(false) }
    var selectedPageQuality by remember { mutableStateOf("best") }

    val mediaItems = remember(capturedItems) {
        capturedItems.filter { it.category != FilgerMediaCategory.SUBTITLE }
    }
    val subItems = remember(capturedItems) {
        capturedItems.filter { it.category == FilgerMediaCategory.SUBTITLE }
    }
    val firstMultiId = remember(mediaItems) {
        mediaItems.firstOrNull { it.variants.size > 1 }?.id
    }
    val isWebPage = pageUrl.startsWith("http://", ignoreCase = true) || pageUrl.startsWith("https://", ignoreCase = true)
    val isFilgerOwn = FilgerMediaSniffer.isFilgerOwnUrl(pageUrl, settings.serverUrl)
    val isYtdlpHost = isWebPage && !isFilgerOwn && FilgerMediaSniffer.isYtdlpFriendlyHost(pageUrl)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!settings.isConfigured) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.bgCard)
                    .border(1.dp, FilgerAmber.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = FilgerAmber, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Connect your Filger Server",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                    )
                }
                Text(
                    text = "Paste your Quick-Connect code from Filger → Downloads → Browser Extension so all downloads execute on your VPS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Button(
                    onClick = onGoToServerTab,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Configure Filger Server")
                }
            }
        } else {
            // Destination & Engine bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(palette.bgElevated)
                                .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                                .clickable(enabled = writableMounts.isNotEmpty()) { mountMenuExpanded = true }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = activeMount?.name ?: "Auto Mount",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = mountMenuExpanded,
                            onDismissRequest = { mountMenuExpanded = false },
                        ) {
                            writableMounts.forEach { m ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(m.name, color = palette.textPrimary)
                                            if (m.freeBytes > 0L) {
                                                Text("${formatFilgerBytes(m.freeBytes)} free", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSelectMount(m.id)
                                        mountMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.bgElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                            .clickable(enabled = activeMount != null, onClick = onOpenFolderPicker)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                        Text(
                            text = settings.defaultTargetDir.ifBlank { "/" },
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Engine selector chips + server engine status
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("auto" to "Auto", "ytdlp" to "yt-dlp", "ffmpeg" to "FFmpeg", "http" to "HTTP").forEach { (id, label) ->
                        val active = selectedEngine == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) FilgerBlue else palette.bgElevated)
                                .border(1.dp, if (active) FilgerBlue else palette.border, RoundedCornerShape(8.dp))
                                .clickable { onSelectEngine(id) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) Color.White else palette.textSecondary,
                            )
                        }
                    }
                    if (serverStatus != null) {
                        Spacer(Modifier.width(4.dp))
                        if (serverStatus.ytdlpReady) {
                            MiniBadge("yt-dlp OK", FilgerGreen)
                        }
                        if (serverStatus.ffmpegReady) {
                            MiniBadge("FFmpeg OK", FilgerBlue)
                        }
                    }
                }
            }
        }

        // Server Quality Probe Panel (Artboard 3)
        if (probeState != null) {
            FilgerServerProbeCard(
                state = probeState,
                busy = busy,
                onSelectQuality = onSelectProbeQuality,
                onToggleSubtitles = onToggleProbeSubtitles,
                onDismiss = onDismissProbe,
                onSend = onSendProbe,
            )
        }

        // Quick send current page + quality presets
        if (isWebPage && !isFilgerOwn) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCard)
                    .border(1.dp, if (isYtdlpHost) FilgerBlue.copy(alpha = 0.5f) else palette.border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        tint = if (isYtdlpHost) FilgerBlue else palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageTitle.ifBlank { "Current Page" },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isYtdlpHost) "yt-dlp supported · select quality or Probe" else pageUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isYtdlpHost) FilgerBlue else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = { onProbeUrl(pageUrl, emptyMap(), "") },
                        enabled = settings.isConfigured && !busy,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Text("Probe", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Quick quality preset chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        "best" to "Best",
                        "2160p" to "4K",
                        "1080p" to "1080p",
                        "720p" to "720p",
                        "480p" to "480p",
                        "audio-mp3" to "MP3",
                    ).forEach { (id, lbl) ->
                        val active = selectedPageQuality == id
                        val isAudioChip = id.startsWith("audio-")
                        val chipColor = if (isAudioChip) FilgerPurple else FilgerBlue
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) chipColor else palette.bgElevated)
                                .border(1.dp, if (active) chipColor else palette.border, RoundedCornerShape(7.dp))
                                .clickable { selectedPageQuality = id }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else if (isAudioChip) FilgerPurple else palette.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = {
                            val isAud = selectedPageQuality == "audio-mp3" || selectedPageQuality == "audio-m4a"
                            onSendUrl(
                                pageUrl,
                                if (isYtdlpHost) "ytdlp" else selectedEngine,
                                "",
                                selectedPageQuality,
                                isAud,
                            )
                        },
                        enabled = settings.isConfigured && !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = FilgerBlue, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Text(
                            text = "Send (${shortFilgerQualityLabel(selectedPageQuality)})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        // Direct URL paste bar (for shared links or manually copied stream URLs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = manualUrlInput,
                onValueChange = onManualUrlChange,
                placeholder = { Text("Paste any video/file URL for server...", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
            )
            Button(
                onClick = {
                    val u = manualUrlInput.trim()
                    if (u.isNotBlank()) onSendUrl(u, selectedEngine, "", "best", false)
                },
                enabled = settings.isConfigured && manualUrlInput.isNotBlank() && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(50.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send URL to Filger Server", modifier = Modifier.size(18.dp))
            }
        }

        // Toolbar for captured items
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Captured on Tab (${mediaItems.size} media, ${subItems.size} sub)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onScanDom,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan DOM", style = MaterialTheme.typography.labelSmall)
                }
                if (capturedItems.isNotEmpty()) {
                    TextButton(
                        onClick = onClearCaptured,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (mediaItems.isEmpty() && subItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Default.Movie, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(28.dp))
                Text(
                    text = "No streams captured on this tab yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Tap Play on a video in the page — HLS (.m3u8), DASH (.mpd), MP4, and subtitles (.ass/.vtt/.srt) appear here automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        } else {
            val pairedSubCount = if (settings.autoPairSubtitles) subItems.size.coerceAtMost(4) else 0
            mediaItems.forEach { item ->
                CapturedMediaCard(
                    item = item,
                    defaultExpanded = item.id == firstMultiId,
                    pairedSubCount = pairedSubCount,
                    includeCookies = settings.includeCookies,
                    canSend = settings.isConfigured && !busy,
                    onProbe = { chosenVar ->
                        onProbeUrl(chosenVar?.url?.ifBlank { item.url } ?: item.url, item.headers, item.cookieHeader)
                    },
                    onSend = { chosenVar ->
                        onSendMediaItem(item, selectedEngine, item.suggestedName, chosenVar)
                    },
                )
            }

            if (subItems.isNotEmpty()) {
                Text(
                    text = if (settings.autoPairSubtitles) {
                        "Subtitles (${subItems.size} · auto-paired with video)"
                    } else {
                        "Subtitles (${subItems.size})"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary,
                )
                subItems.forEach { sub ->
                    CapturedSubtitleCard(
                        item = sub,
                        canSend = settings.isConfigured && !busy,
                        onSend = { onSendMediaItem(sub, "http", sub.suggestedName, null) },
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CapturedMediaCard(
    item: CapturedMediaItem,
    defaultExpanded: Boolean,
    pairedSubCount: Int,
    includeCookies: Boolean,
    canSend: Boolean,
    onProbe: (FilgerQualityVariant?) -> Unit,
    onSend: (FilgerQualityVariant?) -> Unit,
) {
    val palette = MonoTheme.palette
    val variants = item.variants
    val hasVariants = variants.size > 1
    var expanded by remember(item.id, hasVariants) { mutableStateOf(hasVariants && defaultExpanded) }
    var selectedVarIndex by remember(item.id, variants.size) { mutableIntStateOf(0) }
    val chosenVariant = variants.getOrNull(selectedVarIndex.coerceIn(0, (variants.size - 1).coerceAtLeast(0)))

    val formatColor = when (item.category) {
        FilgerMediaCategory.STREAM -> FilgerBlue
        FilgerMediaCategory.VIDEO -> FilgerGreen
        FilgerMediaCategory.AUDIO -> FilgerPurple
        FilgerMediaCategory.SUBTITLE -> FilgerAmber
    }
    val hasRef = !item.headers["Referer"].isNullOrBlank()
    val hasCk = includeCookies && item.cookieHeader.isNotBlank()

    val activeH = chosenVariant?.height?.takeIf { it > 0 } ?: item.height
    val activeW = chosenVariant?.width?.takeIf { it > 0 } ?: item.width
    val activeFps = chosenVariant?.fps?.takeIf { it > 0.0 } ?: item.fps
    val activeBps = chosenVariant?.bitrateBps?.takeIf { it > 0L } ?: item.bitrateBps
    val activeVCodec = chosenVariant?.codec?.ifBlank { item.videoCodec } ?: item.videoCodec
    val activeACodec = chosenVariant?.audioCodec?.ifBlank { item.audioCodec } ?: item.audioCodec
    val activeSize = chosenVariant?.sizeBytes?.takeIf { it > 0L } ?: item.estSizeBytes

    val qualityBadgeText = when {
        activeH >= 2160 && activeFps >= 50.0 -> "4K · ${activeFps.toInt()}fps"
        activeH >= 2160 -> "4K · 2160p"
        activeH > 0 && activeFps >= 50.0 -> "${activeH}p · ${activeFps.toInt()}fps"
        activeH > 0 -> "${activeH}p"
        item.quality.isNotBlank() -> item.quality
        else -> ""
    }
    val qualityBadgeColor = if (activeH >= 2160 || qualityBadgeText.contains("4K")) FilgerAmber else FilgerGreen
    val codecLabel = when {
        activeVCodec.isNotBlank() && activeACodec.isNotBlank() -> "$activeVCodec/$activeACodec"
        activeVCodec.isNotBlank() -> activeVCodec
        else -> ""
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(palette.bgCard)
            .border(
                width = if (hasVariants) 1.2.dp else 1.dp,
                color = if (hasVariants) FilgerBlue.copy(alpha = 0.55f) else palette.border,
                shape = RoundedCornerShape(13.dp),
            )
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top row: icon + title + variant toggle pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (item.category == FilgerMediaCategory.AUDIO) Icons.Default.AudioFile else Icons.Default.Movie,
                contentDescription = null,
                tint = formatColor,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.suggestedName.ifBlank { item.filename.ifBlank { item.url } },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (hasVariants) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(FilgerBlue.copy(alpha = 0.18f))
                        .border(1.dp, FilgerBlue.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${variants.size} Qualities ${if (expanded) "▲" else "▾"}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = FilgerBlue,
                    )
                }
            }
        }

        // Badges row
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MiniBadge(item.format, formatColor)
            if (qualityBadgeText.isNotBlank()) MiniBadge(qualityBadgeText, qualityBadgeColor)
            if (codecLabel.isNotBlank()) MiniBadge(codecLabel, palette.textSecondary)
            if (hasRef && hasCk) {
                MiniBadge("REF+CK", FilgerAmber)
            } else if (hasRef) {
                MiniBadge("REF", palette.textSecondary)
            }
            if (pairedSubCount > 0) {
                MiniBadge("+$pairedSubCount sub", FilgerPurple)
            }
        }

        // Touch-friendly 2x2 Quality Variant Grid (Artboard 2)
        if (hasVariants && expanded) {
            val gridRows = variants.take(6).chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                gridRows.forEachIndexed { rowIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEachIndexed { colIdx, variant ->
                            val idx = rowIdx * 2 + colIdx
                            val selected = idx == selectedVarIndex
                            val metaLine = buildList {
                                val br = formatFilgerBitrate(variant.bitrateBps)
                                if (br.isNotBlank()) add(br)
                                if (variant.sizeBytes > 0L) add("~${formatFilgerBytes(variant.sizeBytes)}")
                                if (isEmpty() && variant.codec.isNotBlank()) add(variant.codec)
                            }.joinToString(" · ")
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) FilgerBlue.copy(alpha = 0.16f) else palette.bgElevated)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) FilgerBlue else palette.border,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { selectedVarIndex = idx }
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${if (selected) "✓ " else ""}${variant.label}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = if (selected) palette.textPrimary else palette.textPrimary.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        fontSize = 10.sp,
                                        color = if (selected) FilgerBlue else palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Bottom metadata specs + Probe & Server DL CTA
        val specsLine = buildList {
            if (activeW > 0 && activeH > 0) add("${activeW}×${activeH}")
            val br = formatFilgerBitrate(activeBps)
            if (br.isNotBlank() && !expanded) add(br)
            val dur = formatFilgerDuration(item.durationSec)
            if (dur.isNotBlank()) add(dur)
            if (activeSize > 0L && !expanded) add("~${formatFilgerBytes(activeSize)}")
        }.joinToString(" · ")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = specsLine,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { onProbe(chosenVariant) },
                    enabled = canSend,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Text("Probe", style = MaterialTheme.typography.labelSmall)
                }
                val dlQualityTag = when {
                    activeH >= 2160 -> " (4K)"
                    activeH > 0 -> " (${activeH}p)"
                    else -> ""
                }
                Button(
                    onClick = { onSend(chosenVariant) },
                    enabled = canSend,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Server DL$dlQualityTag", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun FilgerServerProbeCard(
    state: FilgerProbeState,
    busy: Boolean,
    onSelectQuality: (String) -> Unit,
    onToggleSubtitles: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSend: () -> Unit,
) {
    val palette = MonoTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bgCard)
            .border(1.3.dp, FilgerBlue.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Server Quality Probe",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                val res = state.result
                if (res != null) {
                    val badgeTxt = buildList {
                        add(res.extractor.ifBlank { res.engine })
                        val dur = formatFilgerDuration(res.durationSec.toInt())
                        if (dur.isNotBlank()) add(dur)
                    }.joinToString(" · ")
                    if (badgeTxt.isNotBlank()) MiniBadge(badgeTxt, FilgerGreen)
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close probe", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }

        when {
            state.loading -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = FilgerBlue)
                    Text(
                        text = "Inspecting available qualities, codecs, sizes & subtitles on server...",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
            !state.error.isNullOrBlank() -> {
                Text(
                    text = state.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MonoErrorMuted,
                )
            }
            state.result != null -> {
                val r = state.result
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = r.title.ifBlank { r.filename.ifBlank { r.url } },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val summaryLine = buildList {
                        if (r.width > 0 && r.height > 0) add("${r.width}×${r.height}")
                        if (r.videoCodec.isNotBlank()) add(if (r.audioCodec.isNotBlank()) "${r.videoCodec}/${r.audioCodec}" else r.videoCodec)
                        if (r.qualities.isNotEmpty()) add("${r.qualities.size} qualities")
                        if (r.subtitles.isNotEmpty()) add("${r.subtitles.size} subtitles")
                        if (r.totalBytes > 0L && r.qualities.isEmpty()) add(formatFilgerBytes(r.totalBytes))
                    }.joinToString(" · ")
                    if (summaryLine.isNotBlank()) {
                        Text(summaryLine, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }

                // Selectable quality rows (Artboard 3)
                if (r.qualities.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        r.qualities.take(6).forEach { q ->
                            val selected = q.id == state.selectedQualityId
                            val isAudio = q.id.startsWith("audio-")
                            val specSub = buildList {
                                if (q.codec.isNotBlank()) {
                                    add(if (q.audioCodec.isNotBlank()) "${q.codec} / ${q.audioCodec}" else q.codec)
                                } else if (q.audioCodec.isNotBlank()) {
                                    add(q.audioCodec)
                                }
                                val br = formatFilgerBitrate(q.bitrateBps)
                                if (br.isNotBlank()) add(br)
                            }.joinToString(" · ")

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) FilgerBlue.copy(alpha = 0.16f) else palette.bgElevated)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) FilgerBlue else palette.border,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { onSelectQuality(q.id) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (selected) "● " else "○ "}${q.label}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                        color = if (isAudio && !selected) FilgerPurple else palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (specSub.isNotBlank()) {
                                        Text(
                                            text = specSub,
                                            fontSize = 10.sp,
                                            color = if (selected) FilgerBlue else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (q.sizeBytes > 0L) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "~${formatFilgerBytes(q.sizeBytes)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (q.height >= 2160 && !selected) FilgerAmber else palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtitle toggle strip
                if (r.subtitles.isNotEmpty()) {
                    val langsTxt = r.subtitles.take(3).joinToString(", ") { it.lang.uppercase() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.bgElevated)
                            .clickable { onToggleSubtitles(!state.includeSubtitles) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Subtitles: $langsTxt",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                        )
                        MiniBadge(if (state.includeSubtitles) "ON ✓" else "OFF", if (state.includeSubtitles) FilgerGreen else palette.textSecondary)
                    }
                }

                val chosen = r.qualities.firstOrNull { it.id == state.selectedQualityId } ?: r.qualities.firstOrNull()
                val ctaLabel = buildString {
                    append("Send ")
                    append(shortFilgerQualityLabel(chosen?.id ?: "best"))
                    append(" to Filger Server")
                    if (chosen != null && chosen.sizeBytes > 0L) {
                        append(" (~${formatFilgerBytes(chosen.sizeBytes)})")
                    }
                }
                Button(
                    onClick = onSend,
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = FilgerBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(ctaLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun CapturedSubtitleCard(
    item: CapturedMediaItem,
    canSend: Boolean,
    onSend: () -> Unit,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Default.Subtitles, contentDescription = null, tint = FilgerAmber, modifier = Modifier.size(17.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                MiniBadge(item.format, FilgerAmber)
                if (item.lang.isNotBlank()) MiniBadge(item.lang.uppercase(), FilgerPurple)
                Text(
                    text = item.filename.ifBlank { item.suggestedName },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.url,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onSend,
            enabled = canSend,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(30.dp),
        ) {
            Text("Send", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun FilgerQueueTab(
    settings: FilgerSettings,
    serverQueue: List<FilgerDownloadTask>,
    queueLoading: Boolean,
    onRefresh: () -> Unit,
    onControlTask: (taskId: String, action: String) -> Unit,
    onGoToServerTab: () -> Unit,
) {
    val palette = MonoTheme.palette

    if (!settings.isConfigured) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(32.dp))
            Text("Connect to Filger Server to view live queue", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Button(
                onClick = onGoToServerTab,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
                Text("Open Server Settings")
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Server Downloads (${serverQueue.size})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary,
            )
            IconButton(onClick = onRefresh, modifier = Modifier.size(30.dp)) {
                if (queueLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Queue", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (serverQueue.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCard)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No downloads on your Filger server yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(serverQueue, key = { it.id }) { task ->
                    FilgerQueueTaskCard(
                        task = task,
                        onControl = { action -> onControlTask(task.id, action) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilgerQueueTaskCard(
    task: FilgerDownloadTask,
    onControl: (String) -> Unit,
) {
    val palette = MonoTheme.palette
    val statusColor = when (task.status) {
        "done" -> FilgerGreen
        "running" -> FilgerBlue
        "queued", "paused" -> FilgerAmber
        "failed", "canceled" -> MonoErrorMuted
        else -> palette.textSecondary
    }
    val progressFrac = (task.progress.coerceIn(0, 100)) / 100f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.filename,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${task.mountName.ifBlank { task.mountId }}:${task.targetDir} · ${task.resolvedEngine.ifBlank { task.engine }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            MiniBadge(task.status.uppercase(), statusColor)
        }

        if (task.status == "running" || task.status == "paused" || task.status == "queued") {
            if (task.progress > 0) {
                LinearProgressIndicator(
                    progress = { progressFrac },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = statusColor,
                    trackColor = palette.border,
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = statusColor,
                    trackColor = palette.border,
                )
            }
        }

        val statsParts = buildList {
            if (task.progress > 0 && task.status != "done") add("${task.progress}%")
            if (task.downloadedBytes > 0L) {
                val totalStr = if (task.totalBytes > 0L) " / ${formatFilgerBytes(task.totalBytes)}" else ""
                add("${formatFilgerBytes(task.downloadedBytes)}$totalStr")
            }
            val spd = formatFilgerSpeed(task.speedBps)
            if (spd.isNotBlank() && task.status == "running") add(spd)
            val eta = formatFilgerEta(task.etaSec)
            if (eta.isNotBlank() && task.status == "running") add("ETA $eta")
        }
        if (statsParts.isNotEmpty()) {
            Text(
                text = statsParts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
        }

        if (task.error.isNotBlank()) {
            Text(
                text = task.error,
                style = MaterialTheme.typography.labelSmall,
                color = MonoErrorMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (task.status == "running" && task.resumable) {
                IconButton(onClick = { onControl("pause") }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Pause, contentDescription = "Pause", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
            if (task.status == "paused") {
                IconButton(onClick = { onControl("resume") }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = FilgerGreen, modifier = Modifier.size(16.dp))
                }
            }
            if (task.status == "failed" || task.status == "canceled") {
                IconButton(onClick = { onControl("retry") }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = FilgerBlue, modifier = Modifier.size(16.dp))
                }
            }
            if (task.status == "running" || task.status == "queued" || task.status == "paused") {
                IconButton(onClick = { onControl("cancel") }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = MonoWarningMuted, modifier = Modifier.size(16.dp))
                }
            }
            IconButton(onClick = { onControl("delete") }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun FilgerServerSettingsTab(
    settings: FilgerSettings,
    serverStatus: FilgerServerStatus?,
    busy: Boolean,
    connectionError: String?,
    onConnectQuickCode: (String) -> Unit,
    onConnectManual: (String, String) -> Unit,
    onDisconnect: () -> Unit,
    onToggleAutoPairSubs: (Boolean) -> Unit,
    onToggleIncludeCookies: (Boolean) -> Unit,
    onToggleFilterSegments: (Boolean) -> Unit,
    onToggleFloatingPill: (Boolean) -> Unit,
    onToggleInterceptDownloads: (Boolean) -> Unit,
) {
    val palette = MonoTheme.palette
    val context = LocalContext.current

    var quickCode by remember { mutableStateOf("") }
    var serverUrlInput by remember(settings.serverUrl) { mutableStateOf(settings.serverUrl) }
    var tokenInput by remember(settings.apiToken) { mutableStateOf(settings.apiToken) }
    var showToken by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!connectionError.isNullOrBlank()) {
            Text(
                text = connectionError,
                style = MaterialTheme.typography.bodySmall,
                color = MonoErrorMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MonoErrorMuted.copy(alpha = 0.12f))
                    .border(1.dp, MonoErrorMuted.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
            )
        }

        // Quick-Connect section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.bgCard)
                .border(1.dp, FilgerBlue.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "1-Tap Quick-Connect Code",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
            )
            Text(
                text = "Generate an API token in Filger → Downloads → Browser Extension and paste the filger-connect:... code here.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = quickCode,
                    onValueChange = { quickCode = it },
                    placeholder = { Text("filger-connect:...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                )
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        if (clip.isNotBlank()) quickCode = clip.trim()
                    },
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste from clipboard", tint = palette.textPrimary)
                }
            }
            Button(
                onClick = {
                    onConnectQuickCode(quickCode)
                    quickCode = ""
                },
                enabled = quickCode.isNotBlank() && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = FilgerBlue, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Connect with Quick-Connect Code")
            }
        }

        // Manual Server URL + API Token
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.bgCard)
                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Manual Server Connection",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
            )
            OutlinedTextField(
                value = serverUrlInput,
                onValueChange = { serverUrlInput = it },
                label = { Text("Filger Server URL") },
                placeholder = { Text("https://files.yourdomain.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
            )
            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                label = { Text("API Token (flg_...)") },
                singleLine = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showToken = !showToken }) {
                        Icon(
                            imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle token visibility",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onConnectManual(serverUrlInput, tokenInput) },
                    enabled = serverUrlInput.isNotBlank() && tokenInput.isNotBlank() && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Test & Save")
                }
                if (settings.isConfigured) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Disconnect", color = MonoErrorMuted)
                    }
                }
            }
            if (serverStatus != null && settings.isConfigured) {
                Text(
                    text = "Server engines: HTTP ${if (serverStatus.httpReady) "OK" else "off"} · yt-dlp ${if (serverStatus.ytdlpReady) serverStatus.ytdlpVersion.ifBlank { "OK" } else "missing"} · FFmpeg ${if (serverStatus.ffmpegReady) "OK" else "missing"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
        }

        // Client behavior toggles
        FilgerToggleRow(
            title = "Route Browser Downloads to Server",
            subtitle = "Prompt to send direct file downloads straight to Filger VPS",
            checked = settings.interceptDownloadsToServer,
            onCheckedChange = onToggleInterceptDownloads,
        )
        FilgerToggleRow(
            title = "Auto-Pair Subtitles (.ass/.vtt/.srt)",
            subtitle = "Attach captured subtitles automatically when sending a video",
            checked = settings.autoPairSubtitles,
            onCheckedChange = onToggleAutoPairSubs,
        )
        FilgerToggleRow(
            title = "Include Browser Cookies",
            subtitle = "Forward session cookies for authenticated streams",
            checked = settings.includeCookies,
            onCheckedChange = onToggleIncludeCookies,
        )
        FilgerToggleRow(
            title = "Filter Stream Segments (.ts/.m4s)",
            subtitle = "Hide noisy HLS/DASH chunks and storyboard thumbnails",
            checked = settings.filterSegments,
            onCheckedChange = onToggleFilterSegments,
        )
        FilgerToggleRow(
            title = "Show Floating Filger Pill",
            subtitle = "Quick badge on pages when streams or yt-dlp sites are detected",
            checked = settings.showFloatingPill,
            onCheckedChange = onToggleFloatingPill,
        )
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun FilgerToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = MonoTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgCard)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MiniBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun FilgerFolderPickerDialog(
    mount: FilgerMount,
    initialPath: String,
    onListDirs: suspend (mountId: String, dirPath: String) -> Result<List<FilgerDirNode>>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val palette = MonoTheme.palette
    var currentPath by remember { mutableStateOf(initialPath.ifBlank { "/" }) }
    var dirs by remember { mutableStateOf<List<FilgerDirNode>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load(path: String) {
        currentPath = path
        loading = true
        errorMsg = null
        scope.launch {
            onListDirs(mount.id, path)
                .onSuccess { dirs = it }
                .onFailure { errorMsg = it.message ?: "Failed to load folders" }
            loading = false
        }
    }

    LaunchedEffect(mount.id) { load(currentPath) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSecondary,
        title = {
            Column {
                Text("Select Server Folder", color = palette.textPrimary)
                Text(
                    text = "${mount.name}:$currentPath",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (currentPath != "/") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.bgCard)
                            .clickable {
                                val parent = currentPath.trimEnd('/').substringBeforeLast('/', "").ifBlank { "/" }
                                load(parent)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        Text("Up one folder", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    }
                }
                when {
                    loading -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    errorMsg != null -> Text(errorMsg!!, color = MonoErrorMuted, style = MaterialTheme.typography.bodySmall)
                    dirs.isEmpty() -> Text("No subfolders here.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(dirs, key = { it.path }) { node ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.bgCard)
                                    .clickable { load(node.path) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = FilgerBlue, modifier = Modifier.size(18.dp))
                                Text(
                                    text = node.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentPath) },
                colors = ButtonDefaults.buttonColors(containerColor = FilgerBlue, contentColor = Color.White),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Use Folder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun FilgerDownloadInterceptDialog(
    pending: PendingFilgerDownloadChoice,
    destinationLabel: String,
    onSendToServer: () -> Unit,
    onDownloadToPhone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MonoTheme.palette
    val guessedName = android.webkit.URLUtil.guessFileName(
        pending.request.url,
        pending.request.contentDisposition,
        pending.request.mimeType,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSecondary,
        icon = {
            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = FilgerBlue)
        },
        title = {
            Text("Download via Filger Server?", color = palette.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = guessedName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pending.request.contentLength > 0L) {
                    Text(
                        text = "Size: ${formatFilgerBytes(pending.request.contentLength)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                Text(
                    text = "Server destination: $destinationLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = FilgerBlue,
                )
                Text(
                    text = pending.request.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSendToServer,
                colors = ButtonDefaults.buttonColors(containerColor = FilgerBlue, contentColor = Color.White),
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Send to Server")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                TextButton(onClick = onDownloadToPhone) {
                    Text("Phone")
                }
            }
        },
    )
}
