package com.example.browser.overlays

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class OverlayStore(
    context: Context,
    private val scope: CoroutineScope,
    private val onAlertToast: (String) -> Unit,
) {
    private val prefs = context.getSharedPreferences("mono_overlays_store", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<OverlayRuntimeState> = _state.asStateFlow()

    @Volatile
    private var activeTrackedHost: String = ""

    init {
        startBackgroundTickers()
    }

    fun setActiveTrackedHost(host: String) {
        activeTrackedHost = host.trim().lowercase()
        if (activeTrackedHost.isNotBlank()) {
            val isDistracting = _state.value.distractionHosts.any {
                activeTrackedHost == it || activeTrackedHost.endsWith(".$it")
            }
            if (isDistracting) {
                _state.update { it.copy(activeDistractionAlertHost = activeTrackedHost) }
            }
        }
    }

    fun dismissDistractionAlert() {
        _state.update { it.copy(activeDistractionAlertHost = null) }
    }

    fun recordTabOpened() {
        _state.update { it.copy(sessionTabsOpened = it.sessionTabsOpened + 1) }
    }

    fun recordPageVisited() {
        _state.update { it.copy(sessionPagesVisited = it.sessionPagesVisited + 1) }
    }

    fun resetSessionCounters() {
        _state.update { it.copy(sessionTabsOpened = 0, sessionPagesVisited = 0) }
    }

    fun openHub() {
        _state.update { it.copy(hubOpen = true) }
    }

    fun closeHub() {
        _state.update { it.copy(hubOpen = false) }
    }

    fun summonOverlay(tool: OverlayToolId) {
        _state.update { it.copy(hubOpen = false, activeTool = tool, minimized = false) }
    }

    fun closeActiveOverlay() {
        _state.update { it.copy(activeTool = null, minimized = false, colorPickerArmed = false) }
    }

    fun toggleMinimized() {
        _state.update { it.copy(minimized = !it.minimized) }
    }

    // 1. Sticky Notes
    fun addStickyNote(urlKey: String, title: String, body: String, colorIndex: Int = 0) {
        val clean = body.trim()
        if (clean.isEmpty()) return
        val item = StickyNoteItem(
            id = UUID.randomUUID().toString(),
            urlKey = urlKey,
            title = title.trim().ifBlank { "Note" },
            body = clean,
            colorIndex = colorIndex,
        )
        _state.update { st ->
            val next = listOf(item) + st.stickyNotes
            saveJsonArray("sticky_notes", next.map { n ->
                JSONObject().apply {
                    put("id", n.id)
                    put("urlKey", n.urlKey)
                    put("title", n.title)
                    put("body", n.body)
                    put("colorIndex", n.colorIndex)
                    put("updatedAt", n.updatedAt)
                }
            })
            st.copy(stickyNotes = next)
        }
    }

    fun deleteStickyNote(id: String) {
        _state.update { st ->
            val next = st.stickyNotes.filterNot { it.id == id }
            saveJsonArray("sticky_notes", next.map { n ->
                JSONObject().apply {
                    put("id", n.id)
                    put("urlKey", n.urlKey)
                    put("title", n.title)
                    put("body", n.body)
                    put("colorIndex", n.colorIndex)
                    put("updatedAt", n.updatedAt)
                }
            })
            st.copy(stickyNotes = next)
        }
    }

    // 2. Highlights
    fun addHighlight(urlKey: String, text: String) {
        val clean = text.trim()
        if (clean.length < 2) return
        _state.update { st ->
            if (st.highlights.any { it.urlKey == urlKey && it.text == clean }) return@update st
            val next = listOf(HighlightItem(UUID.randomUUID().toString(), urlKey, clean)) + st.highlights
            saveJsonArray("highlights", next.map { h ->
                JSONObject().apply {
                    put("id", h.id)
                    put("urlKey", h.urlKey)
                    put("text", h.text)
                    put("createdAt", h.createdAt)
                }
            })
            st.copy(highlights = next)
        }
    }

    fun deleteHighlight(id: String) {
        _state.update { st ->
            val next = st.highlights.filterNot { it.id == id }
            saveJsonArray("highlights", next.map { h ->
                JSONObject().apply {
                    put("id", h.id)
                    put("urlKey", h.urlKey)
                    put("text", h.text)
                    put("createdAt", h.createdAt)
                }
            })
            st.copy(highlights = next)
        }
    }

    // 4. Link Bin
    fun addToLinkBin(title: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        _state.update { st ->
            if (st.linkBin.any { it.url == cleanUrl }) return@update st
            val next = listOf(LinkBinItem(UUID.randomUUID().toString(), title.trim().ifBlank { cleanUrl }, cleanUrl)) + st.linkBin
            saveJsonArray("link_bin", next.map { l ->
                JSONObject().apply {
                    put("id", l.id)
                    put("title", l.title)
                    put("url", l.url)
                    put("addedAt", l.addedAt)
                }
            })
            st.copy(linkBin = next)
        }
    }

    fun removeFromLinkBin(id: String) {
        _state.update { st ->
            val next = st.linkBin.filterNot { it.id == id }
            saveJsonArray("link_bin", next.map { l ->
                JSONObject().apply {
                    put("id", l.id)
                    put("title", l.title)
                    put("url", l.url)
                    put("addedAt", l.addedAt)
                }
            })
            st.copy(linkBin = next)
        }
    }

    // 10. Pin Snippet
    fun addPinnedSnippet(sourceTitle: String, sourceUrl: String, content: String) {
        val clean = content.trim()
        if (clean.isEmpty()) return
        _state.update { st ->
            val next = listOf(PinnedSnippetItem(UUID.randomUUID().toString(), sourceTitle.ifBlank { "Snippet" }, sourceUrl, clean)) + st.pinnedSnippets
            saveJsonArray("pinned_snippets", next.map { s ->
                JSONObject().apply {
                    put("id", s.id)
                    put("sourceTitle", s.sourceTitle)
                    put("sourceUrl", s.sourceUrl)
                    put("content", s.content)
                    put("pinnedAt", s.pinnedAt)
                }
            })
            st.copy(pinnedSnippets = next)
        }
    }

    fun removePinnedSnippet(id: String) {
        _state.update { st ->
            val next = st.pinnedSnippets.filterNot { it.id == id }
            saveJsonArray("pinned_snippets", next.map { s ->
                JSONObject().apply {
                    put("id", s.id)
                    put("sourceTitle", s.sourceTitle)
                    put("sourceUrl", s.sourceUrl)
                    put("content", s.content)
                    put("pinnedAt", s.pinnedAt)
                }
            })
            st.copy(pinnedSnippets = next)
        }
    }

    // 25. Clipboard Pad
    fun addClipboardItem(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _state.update { st ->
            val next = (listOf(clean) + st.clipboardPad.filterNot { it == clean }).take(30)
            prefs.edit().putString("clipboard_pad", JSONArray(next).toString()).apply()
            st.copy(clipboardPad = next)
        }
    }

    fun removeClipboardItem(text: String) {
        _state.update { st ->
            val next = st.clipboardPad.filterNot { it == text }
            prefs.edit().putString("clipboard_pad", JSONArray(next).toString()).apply()
            st.copy(clipboardPad = next)
        }
    }

    // 20. Progress Tracker
    fun addTask(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _state.update { st ->
            val next = st.tasks + TaskChecklistItem(UUID.randomUUID().toString(), clean, false)
            saveTasks(next)
            st.copy(tasks = next)
        }
    }

    fun toggleTask(id: String) {
        _state.update { st ->
            val next = st.tasks.map { if (it.id == id) it.copy(done = !it.done) else it }
            saveTasks(next)
            st.copy(tasks = next)
        }
    }

    fun deleteTask(id: String) {
        _state.update { st ->
            val next = st.tasks.filterNot { it.id == id }
            saveTasks(next)
            st.copy(tasks = next)
        }
    }

    fun clearCompletedTasks() {
        _state.update { st ->
            val next = st.tasks.filterNot { it.done }
            saveTasks(next)
            st.copy(tasks = next)
        }
    }

    // 17. Distraction Hosts
    fun addDistractionHost(host: String) {
        val clean = host.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return
        _state.update { st ->
            val next = st.distractionHosts + clean
            prefs.edit().putString("distraction_hosts", JSONArray(next.toList()).toString()).apply()
            st.copy(distractionHosts = next)
        }
    }

    fun removeDistractionHost(host: String) {
        _state.update { st ->
            val next = st.distractionHosts - host
            prefs.edit().putString("distraction_hosts", JSONArray(next.toList()).toString()).apply()
            st.copy(distractionHosts = next)
        }
    }

    // 14. Time tracker reset
    fun resetSiteTimes() {
        _state.update { it.copy(siteSecondsMap = emptyMap()) }
    }

    // Page Cosmetic States (#6, #7, #8, #9, #23, #27, #29)
    fun setFontScalePercent(pct: Int) = _state.update { it.copy(fontScalePercent = pct.coerceIn(70, 180)) }
    fun setPageZoomPercent(pct: Int) = _state.update { it.copy(pageZoomPercent = pct.coerceIn(50, 200)) }
    fun setPageDarkActive(enabled: Boolean) = _state.update { it.copy(pageDarkActive = enabled) }
    fun setReadingRuler(active: Boolean, topPct: Int = _state.value.readingRulerTopPercent, heightPx: Int = _state.value.readingRulerHeightPx) {
        _state.update {
            it.copy(
                readingRulerActive = active,
                readingRulerTopPercent = topPct.coerceIn(10, 88),
                readingRulerHeightPx = heightPx.coerceIn(24, 110),
            )
        }
    }
    fun setExternalLinkWarning(enabled: Boolean) = _state.update { it.copy(externalLinkWarningActive = enabled) }
    fun setWordCount(snapshot: WordCountSnapshot) = _state.update { it.copy(wordCount = snapshot) }
    fun setColorPickerArmed(armed: Boolean) = _state.update { it.copy(colorPickerArmed = armed) }
    fun updateColorResults(picked: PickedColorInfo?, palette: List<String>) {
        _state.update {
            it.copy(
                pickedColor = picked ?: it.pickedColor,
                pagePaletteHex = if (palette.isNotEmpty()) palette else it.pagePaletteHex,
            )
        }
    }

    // 11. Pomodoro controls
    fun togglePomodoro() = _state.update { it.copy(pomodoroRunning = !it.pomodoroRunning) }
    fun resetPomodoro() = _state.update {
        it.copy(pomodoroRunning = false, pomodoroRemainingSec = if (it.pomodoroWorkMode) 25 * 60 else 5 * 60)
    }
    fun switchPomodoroPhase() = _state.update {
        val nextWork = !it.pomodoroWorkMode
        it.copy(pomodoroRunning = false, pomodoroWorkMode = nextWork, pomodoroRemainingSec = if (nextWork) 25 * 60 else 5 * 60)
    }

    // 12. Stopwatch controls
    fun toggleStopwatch() = _state.update { it.copy(stopwatchRunning = !it.stopwatchRunning) }
    fun resetStopwatch() = _state.update { it.copy(stopwatchRunning = false, stopwatchElapsedMs = 0L, stopwatchLaps = emptyList()) }
    fun lapStopwatch() = _state.update {
        if (it.stopwatchElapsedMs <= 0L) it else it.copy(stopwatchLaps = listOf(it.stopwatchElapsedMs) + it.stopwatchLaps.take(19))
    }

    // 13. Countdown controls
    fun setCountdownMinutes(minutes: Int) {
        val sec = (minutes.coerceIn(1, 240)) * 60
        _state.update { it.copy(countdownTotalSec = sec, countdownRemainingSec = sec, countdownRunning = false, countdownFinishedAlert = false) }
    }
    fun toggleCountdown() = _state.update {
        if (it.countdownRemainingSec <= 0) {
            it.copy(countdownRemainingSec = it.countdownTotalSec, countdownRunning = true, countdownFinishedAlert = false)
        } else {
            it.copy(countdownRunning = !it.countdownRunning, countdownFinishedAlert = false)
        }
    }
    fun resetCountdown() = _state.update {
        it.copy(countdownRunning = false, countdownRemainingSec = it.countdownTotalSec, countdownFinishedAlert = false)
    }

    // 19. Quick Alarm controls
    fun addQuickAlarm(label: String, minutesFromNow: Int) {
        val mins = minutesFromNow.coerceIn(1, 720)
        val alarm = QuickAlarmItem(
            id = UUID.randomUUID().toString(),
            label = label.trim().ifBlank { "Browser Reminder" },
            triggerAtMillis = System.currentTimeMillis() + mins * 60_000L,
        )
        _state.update { it.copy(alarms = it.alarms + alarm) }
    }

    fun removeAlarm(id: String) = _state.update { it.copy(alarms = it.alarms.filterNot { a -> a.id == id }) }
    fun dismissFiredAlarm() = _state.update { it.copy(firedAlarmBanner = null) }

    // 30. Custom Shortcuts
    fun addCustomShortcut(keyCombo: String, action: ShortcutActionType) {
        val clean = keyCombo.trim()
        if (clean.isEmpty()) return
        _state.update { st ->
            val next = st.customShortcuts + CustomKeyShortcut(UUID.randomUUID().toString(), clean, action)
            saveShortcuts(next)
            st.copy(customShortcuts = next)
        }
    }

    fun removeCustomShortcut(id: String) {
        _state.update { st ->
            val next = st.customShortcuts.filterNot { it.id == id }
            saveShortcuts(next)
            st.copy(customShortcuts = next)
        }
    }

    private fun startBackgroundTickers() {
        scope.launch(Dispatchers.Default) {
            var subTick = 0
            while (isActive) {
                delay(200L)
                subTick++
                val isOneSecond = (subTick % 5 == 0)
                val now = System.currentTimeMillis()
                _state.update { st ->
                    var next = st
                    if (st.stopwatchRunning) {
                        next = next.copy(stopwatchElapsedMs = st.stopwatchElapsedMs + 200L)
                    }
                    if (isOneSecond) {
                        if (activeTrackedHost.isNotBlank()) {
                            val updatedMap = st.siteSecondsMap.toMutableMap()
                            updatedMap[activeTrackedHost] = (updatedMap[activeTrackedHost] ?: 0L) + 1L
                            next = next.copy(siteSecondsMap = updatedMap)
                        }
                        if (st.pomodoroRunning) {
                            if (st.pomodoroRemainingSec > 1) {
                                next = next.copy(pomodoroRemainingSec = st.pomodoroRemainingSec - 1)
                            } else {
                                val wasWork = st.pomodoroWorkMode
                                val nextWork = !wasWork
                                onAlertToast(if (wasWork) "Pomodoro focus complete — 5m break!" else "Break finished — back to focus!")
                                next = next.copy(
                                    pomodoroRunning = false,
                                    pomodoroWorkMode = nextWork,
                                    pomodoroRemainingSec = if (nextWork) 25 * 60 else 5 * 60,
                                    pomodoroCompletedCount = if (wasWork) st.pomodoroCompletedCount + 1 else st.pomodoroCompletedCount,
                                )
                            }
                        }
                        if (st.countdownRunning) {
                            if (st.countdownRemainingSec > 1) {
                                next = next.copy(countdownRemainingSec = st.countdownRemainingSec - 1)
                            } else {
                                onAlertToast("Countdown timer finished!")
                                next = next.copy(
                                    countdownRunning = false,
                                    countdownRemainingSec = 0,
                                    countdownFinishedAlert = true,
                                )
                            }
                        }
                        val dueAlarm = st.alarms.firstOrNull { !it.fired && now >= it.triggerAtMillis }
                        if (dueAlarm != null) {
                            onAlertToast("Alarm: ${dueAlarm.label}")
                            next = next.copy(
                                alarms = st.alarms.map { if (it.id == dueAlarm.id) it.copy(fired = true) else it },
                                firedAlarmBanner = dueAlarm,
                            )
                        }
                    }
                    next
                }
            }
        }
    }

    private fun saveJsonArray(key: String, objects: List<JSONObject>) {
        val arr = JSONArray()
        objects.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun saveTasks(tasks: List<TaskChecklistItem>) {
        saveJsonArray("tasks", tasks.map { t ->
            JSONObject().apply {
                put("id", t.id)
                put("text", t.text)
                put("done", t.done)
            }
        })
    }

    private fun saveShortcuts(shortcuts: List<CustomKeyShortcut>) {
        saveJsonArray("custom_shortcuts", shortcuts.map { s ->
            JSONObject().apply {
                put("id", s.id)
                put("keyCombo", s.keyCombo)
                put("action", s.action.name)
            }
        })
    }

    private fun loadInitialState(): OverlayRuntimeState {
        val sticky = parseArray("sticky_notes") { o ->
            StickyNoteItem(
                id = o.optString("id"),
                urlKey = o.optString("urlKey"),
                title = o.optString("title"),
                body = o.optString("body"),
                colorIndex = o.optInt("colorIndex", 0),
                updatedAt = o.optLong("updatedAt", 0L),
            )
        }
        val highlights = parseArray("highlights") { o ->
            HighlightItem(o.optString("id"), o.optString("urlKey"), o.optString("text"), o.optLong("createdAt", 0L))
        }
        val links = parseArray("link_bin") { o ->
            LinkBinItem(o.optString("id"), o.optString("title"), o.optString("url"), o.optLong("addedAt", 0L))
        }
        val snippets = parseArray("pinned_snippets") { o ->
            PinnedSnippetItem(o.optString("id"), o.optString("sourceTitle"), o.optString("sourceUrl"), o.optString("content"), o.optLong("pinnedAt", 0L))
        }
        val tasks = parseArray("tasks") { o ->
            TaskChecklistItem(o.optString("id"), o.optString("text"), o.optBoolean("done", false))
        }
        val shortcuts = parseArray("custom_shortcuts") { o ->
            val act = runCatching { ShortcutActionType.valueOf(o.optString("action")) }.getOrNull() ?: ShortcutActionType.NEW_TAB
            CustomKeyShortcut(o.optString("id"), o.optString("keyCombo"), act)
        }.ifEmpty { OverlayRuntimeState.defaultShortcuts() }

        val clipPad = runCatching {
            val arr = JSONArray(prefs.getString("clipboard_pad", "[]"))
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())

        val distractionHosts = runCatching {
            val raw = prefs.getString("distraction_hosts", null) ?: return@runCatching setOf(
                "youtube.com", "reddit.com", "tiktok.com", "instagram.com", "x.com"
            )
            val arr = JSONArray(raw)
            buildSet { for (i in 0 until arr.length()) add(arr.getString(i)) }
        }.getOrDefault(setOf("youtube.com", "reddit.com", "tiktok.com", "instagram.com", "x.com"))

        return OverlayRuntimeState(
            stickyNotes = sticky,
            highlights = highlights,
            linkBin = links,
            pinnedSnippets = snippets,
            clipboardPad = clipPad,
            tasks = tasks,
            distractionHosts = distractionHosts,
            customShortcuts = shortcuts,
        )
    }

    private inline fun <T> parseArray(key: String, mapper: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(mapper(arr.getJSONObject(i)))
            }
        }.getOrDefault(emptyList())
    }
}
