package com.example.browser.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.tabs.BrowserTab
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TimeFocusOverlayContent(
    tool: OverlayToolId,
    state: OverlayRuntimeState,
    activeTab: BrowserTab?,
    allTabs: List<BrowserTab>,
    workspaceTabs: List<BrowserTab>,
    store: OverlayStore,
    env: OverlayHostCallbacks,
) {
    val palette = MonoTheme.palette
    val currentHost = BrowserUrlUtils.extractHost(activeTab?.url.orEmpty())

    when (tool) {
        // 11. Pomodoro Timer
        OverlayToolId.POMODORO_TIMER -> {
            val mins = state.pomodoroRemainingSec / 60
            val secs = state.pomodoroRemainingSec % 60
            val total = if (state.pomodoroWorkMode) 25 * 60 else 5 * 60
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.pomodoroWorkMode) "FOCUS SESSION (25m)" else "SHORT BREAK (5m)",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent,
                    )
                    Text(
                        text = "Cycles: ${state.pomodoroCompletedCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
                Text(
                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.textPrimary,
                )
                LinearProgressIndicator(
                    progress = { (1f - (state.pomodoroRemainingSec.toFloat() / total.toFloat())).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                    color = palette.accent,
                    trackColor = palette.border,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { store.togglePomodoro() },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(if (state.pomodoroRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.pomodoroRunning) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { store.resetPomodoro() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(onClick = { store.switchPomodoroPhase() }) {
                        Text(if (state.pomodoroWorkMode) "Break" else "Focus")
                    }
                }
            }
        }

        // 12. Stopwatch
        OverlayToolId.STOPWATCH -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatMillisStopWatch(state.stopwatchElapsedMs),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.textPrimary,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { store.toggleStopwatch() },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (state.stopwatchRunning) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { store.lapStopwatch() }, enabled = state.stopwatchElapsedMs > 0L) {
                        Text("Lap")
                    }
                    OutlinedButton(onClick = { store.resetStopwatch() }) {
                        Text("Reset")
                    }
                }
                if (state.stopwatchLaps.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.heightIn(max = 130.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(state.stopwatchLaps.indices.toList()) { idx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.bgCard)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Lap #${state.stopwatchLaps.size - idx}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                Text(formatMillisStopWatch(state.stopwatchLaps[idx]), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // 13. Countdown
        OverlayToolId.COUNTDOWN -> {
            var customMinutes by remember { mutableStateOf("10") }
            val mins = state.countdownRemainingSec / 60
            val secs = state.countdownRemainingSec % 60
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (state.countdownFinishedAlert) palette.accent else palette.textPrimary,
                )
                if (state.countdownFinishedAlert) {
                    Text("Time's up!", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 5, 10, 20, 30).forEach { m ->
                        OutlinedButton(
                            onClick = { store.setCountdownMinutes(m) },
                            modifier = Modifier.weight(1f),
                        ) { Text("${m}m", maxLines = 1) }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = { customMinutes = it.filter(Char::isDigit).take(3) },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = {
                        customMinutes.toIntOrNull()?.let { store.setCountdownMinutes(it) }
                    }) { Text("Set") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { store.toggleCountdown() },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) { Text(if (state.countdownRunning) "Pause" else "Start") }
                    OutlinedButton(onClick = { store.resetCountdown() }) { Text("Reset") }
                }
            }
        }

        // 14. Time Tracker
        OverlayToolId.TIME_TRACKER -> {
            val sortedSites = remember(state.siteSecondsMap) {
                state.siteSecondsMap.entries.sortedByDescending { it.value }
            }
            val currentSecs = if (currentHost.isNotBlank()) state.siteSecondsMap[currentHost] ?: 0L else 0L
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Current Site", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Text(currentHost.ifBlank { "Mono Home" }, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(formatDurationSecs(currentSecs), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.accent)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Tracked Sites (${sortedSites.size})", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    OutlinedButton(onClick = { store.resetSiteTimes() }) { Text("Reset") }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 150.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(sortedSites, key = { it.key }) { (host, sec) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.bgCard).padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(host, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(formatDurationSecs(sec), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textSecondary)
                        }
                    }
                }
            }
        }

        // 15. Date & Day
        OverlayToolId.DATE_AND_DAY -> {
            var monthOffset by remember { mutableIntStateOf(0) }
            val cal = remember(monthOffset) {
                Calendar.getInstance().apply {
                    add(Calendar.MONTH, monthOffset)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
            }
            val todayCal = remember { Calendar.getInstance() }
            val monthTitle = remember(monthOffset) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }
            val todayLabel = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(todayCal.time) }
            val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceAtLeast(0)
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val curMonthMatchesToday = cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                cal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH)
            val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Today: $todayLabel", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { monthOffset-- }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = palette.textPrimary)
                    }
                    Text(monthTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    IconButton(onClick = { monthOffset++ }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = palette.textPrimary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(d, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val totalCells = firstDayOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0..6) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - firstDayOffset + 1
                                val valid = dayNum in 1..daysInMonth
                                val isToday = valid && curMonthMatchesToday && dayNum == todayDay
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isToday) palette.accent else androidx.compose.ui.graphics.Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (valid) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = if (isToday) palette.onAccent else palette.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 16. Session Counter
        OverlayToolId.SESSION_COUNTER -> {
            val totalSeconds = state.siteSecondsMap.values.sum()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBoxMini("Tabs Opened", state.sessionTabsOpened.toString(), Modifier.weight(1f))
                    StatBoxMini("Pages Loaded", state.sessionPagesVisited.toString(), Modifier.weight(1f))
                    StatBoxMini("Active Time", formatDurationSecs(totalSeconds), Modifier.weight(1f))
                }
                OutlinedButton(
                    onClick = { store.resetSessionCounters() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset Session Counters") }
            }
        }

        // 17. Distraction Reminder
        OverlayToolId.DISTRACTION_REMINDER -> {
            var newHost by remember { mutableStateOf("") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentHost.isNotBlank()) {
                    Button(
                        onClick = { store.addDistractionHost(currentHost) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Add Current Site ($currentHost)")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newHost,
                        onValueChange = { newHost = it },
                        label = { Text("Domain (e.g. reddit.com)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = {
                        if (newHost.isNotBlank()) {
                            store.addDistractionHost(newHost)
                            newHost = ""
                        }
                    }) { Text("Add") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.distractionHosts.sorted().forEach { host ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.bgCard)
                                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                                .clickable { store.removeDistractionHost(host) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(host, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text("×", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                }
            }
        }

        // 18. Tab Counter
        OverlayToolId.TAB_COUNTER -> {
            val privateCount = allTabs.count { it.isPrivate }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBoxMini("Workspace", workspaceTabs.size.toString(), Modifier.weight(1f))
                    StatBoxMini("All Open", allTabs.size.toString(), Modifier.weight(1f))
                    StatBoxMini("Private", privateCount.toString(), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = env.onCreateNewTab,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Tab")
                    }
                    OutlinedButton(onClick = env.onOpenTabOverview, modifier = Modifier.weight(1f)) {
                        Text("Overview")
                    }
                }
            }
        }

        // 19. Quick Alarm
        OverlayToolId.QUICK_ALARM -> {
            var label by remember { mutableStateOf("") }
            var mins by remember { mutableStateOf("15") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Reminder label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = mins,
                        onValueChange = { mins = it.filter(Char::isDigit).take(3) },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.width(76.dp),
                    )
                }
                Button(
                    onClick = {
                        store.addQuickAlarm(label, mins.toIntOrNull() ?: 15)
                        label = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Set Alarm") }

                LazyColumn(modifier = Modifier.heightIn(max = 140.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(state.alarms, key = { it.id }) { al ->
                        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(al.triggerAtMillis))
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.bgCard).padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(al.label, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                Text(if (al.fired) "Fired ($timeText)" else "Due at $timeText", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                            IconButton(onClick = { store.removeAlarm(al.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete alarm", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        // 20. Progress Tracker
        OverlayToolId.PROGRESS_TRACKER -> {
            var taskText by remember { mutableStateOf("") }
            val total = state.tasks.size
            val done = state.tasks.count { it.done }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("$done / $total completed", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    if (done > 0) {
                        OutlinedButton(onClick = { store.clearCompletedTasks() }) { Text("Clear Done") }
                    }
                }
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                        color = palette.accent,
                        trackColor = palette.border,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = taskText,
                        onValueChange = { taskText = it },
                        label = { Text("Add a task...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (taskText.isNotBlank()) {
                                store.addTask(taskText)
                                taskText = ""
                            }
                        },
                        enabled = taskText.isNotBlank(),
                    ) { Text("Add") }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 165.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(state.tasks, key = { it.id }) { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.bgCard)
                                .clickable { store.toggleTask(t.id) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = t.done, onCheckedChange = { store.toggleTask(t.id) })
                            Text(
                                text = t.text,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                color = if (t.done) palette.textSecondary else palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { store.deleteTask(t.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove task", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

private fun formatMillisStopWatch(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = (ms % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}

private fun formatDurationSecs(sec: Long): String {
    val h = sec / 3600L
    val m = (sec % 3600L) / 60L
    val s = sec % 60L
    return if (h > 0) "${h}h ${m}m" else if (m > 0) "${m}m ${s}s" else "${s}s"
}
