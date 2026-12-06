package com.example

import com.example.browser.filger.FilgerApiClient
import com.example.browser.filger.FilgerMediaCategory
import com.example.browser.filger.FilgerMediaSniffer
import com.example.browser.filger.FilgerQuickConnect
import com.example.browser.filger.FilgerSettings
import com.example.browser.filger.FilgerUrlNormalizer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FilgerClientTest {

    @Test
    fun `quick connect decodes filger-connect base64url payload accurately`() {
        // Exact format emitted by Filger's ExtensionModal.tsx encodeQuickConnect()
        // JSON: {"url":"https://files.example.com/","token":"flg_abc123","mount":"m1","dir":"/Anime"}
        val raw = "filger-connect:eyJ1cmwiOiJodHRwczovL2ZpbGVzLmV4YW1wbGUuY29tLyIsInRva2VuIjoiZmxnX2FiYzEyMyIsIm1vdW50IjoibTEiLCJkaXIiOiIvQW5pbWUifQ"
        val res = FilgerQuickConnect.decode(raw)
        assertTrue(res.isSuccess)
        val payload = res.getOrThrow()
        assertEquals("https://files.example.com", payload.url)
        assertEquals("flg_abc123", payload.token)
        assertEquals("m1", payload.mount)
        assertEquals("/Anime", payload.dir)
    }

    @Test
    fun `server url normalizer handles schemes trailing slashes and local hosts`() {
        assertEquals("https://files.example.com", FilgerUrlNormalizer.normalizeServerUrl("files.example.com/"))
        assertEquals("https://files.example.com", FilgerUrlNormalizer.normalizeServerUrl("https://files.example.com/api/v1/downloads"))
        assertEquals("http://192.168.1.10:8080", FilgerUrlNormalizer.normalizeServerUrl("192.168.1.10:8080/"))
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ",
            FilgerUrlNormalizer.extractUrlFromSharedText("Watch this video https://youtu.be/dQw4w9WgXcQ!"),
        )
    }

    @Test
    fun `media sniffer classifies hls dash mp4 ass vtt and filters segments and storyboards`() {
        val hls = FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/stream/ep01/1080p/master.m3u8?token=xyz")
        assertNotNull(hls)
        assertEquals(FilgerMediaCategory.STREAM, hls!!.category)
        assertEquals("HLS", hls.format)
        assertEquals("1080p", hls.quality)

        val dash = FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/vod/manifest.mpd")
        assertNotNull(dash)
        assertEquals(FilgerMediaCategory.STREAM, dash!!.category)
        assertEquals("DASH", dash.format)

        val ass = FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/subs/episode_01_indonesian.ass")
        assertNotNull(ass)
        assertEquals(FilgerMediaCategory.SUBTITLE, ass!!.category)
        assertEquals("ASS", ass.format)
        assertEquals("id", ass.lang)

        // Segments and storyboard VTTs must be filtered out
        assertNull(FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/hls/seg-0014.ts", filterSegments = true))
        assertNull(FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/hls/00042.ts", filterSegments = true))
        assertNull(FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/dash/chunk_01.m4s", filterSegments = true))
        assertNull(FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/thumbs/storyboard_01.vtt", filterSegments = true))
        assertNull(FilgerMediaSniffer.classifyMediaUrl("https://cdn.example.com/assets/app.js", filterSegments = true))
    }

    @Test
    fun `sniffer ignores filger own server urls and derives iframe referer and origin`() {
        val settings = FilgerSettings(serverUrl = "https://my-filger.example.com", apiToken = "flg_test")
        val sniffer = FilgerMediaSniffer { settings }

        // Own Filger HLS playback must never be sniffed
        sniffer.observeNetworkRequest(
            tabId = "tab1",
            requestUrl = "https://my-filger.example.com/api/v1/media/hls/abc/master.m3u8",
            requestHeaders = mapOf("Referer" to "https://my-filger.example.com/"),
            pageUrl = "https://my-filger.example.com/",
            pageTitle = "Filger",
        )
        assertTrue(sniffer.getItemsForTab("tab1").isEmpty())

        // External embed stream must preserve iframe Referer and derive Origin
        sniffer.observeNetworkRequest(
            tabId = "tab1",
            requestUrl = "https://video-cdn.net/stream/abc/master.m3u8",
            requestHeaders = mapOf(
                "Referer" to "https://embed-player.net",
                "User-Agent" to "Mozilla/5.0 Test",
            ),
            pageUrl = "https://anime-site.example/watch/1",
            pageTitle = "Frieren Episode 01 - Watch Online",
        )
        val items = sniffer.getItemsForTab("tab1")
        assertEquals(1, items.size)
        assertEquals("https://embed-player.net/", items[0].headers["Referer"])
        assertEquals("https://embed-player.net", items[0].headers["Origin"])
        assertEquals("Frieren Episode 01.mp4", items[0].suggestedName)
        assertTrue(FilgerMediaSniffer.isYtdlpFriendlyHost("https://www.youtube.com/watch?v=abc"))
        assertFalse(FilgerMediaSniffer.isYtdlpFriendlyHost("https://example.org/page"))
    }

    @Test
    fun `api json parsers decode filger mounts status and download tasks`() {
        val mountsJson = JSONArray(
            """
            [
              {"id":"m1","name":"Media Vault","rootPath":"/data","readOnly":false,"disk":{"freeBytes":1073741824,"totalBytes":2147483648},"permissions":{"read":true,"write":true}},
              {"id":"m2","name":"Archive RO","rootPath":"/ro","readOnly":true,"permissions":{"read":true,"write":false}}
            ]
            """.trimIndent()
        )
        val mounts = FilgerApiClient.parseMounts(mountsJson)
        assertEquals(2, mounts.size)
        assertTrue(mounts[0].isWritable)
        assertFalse(mounts[1].isWritable)

        val status = FilgerApiClient.parseStatus(
            JSONObject("""{"enabled":true,"httpReady":true,"ffmpegReady":true,"ffmpegVersion":"7.1","ytdlpReady":true,"ytdlpVersion":"2026.12.06"}""")
        )
        assertTrue(status.ffmpegReady)
        assertTrue(status.ytdlpReady)
        assertEquals("2026.12.06", status.ytdlpVersion)

        val task = FilgerApiClient.parseTask(
            JSONObject("""{"id":"t1","mountId":"m1","mountName":"Media Vault","targetDir":"/Anime","url":"https://cdn/ep1.m3u8","engine":"auto","resolvedEngine":"ffmpeg","filename":"ep1.mp4","status":"running","downloadedBytes":5242880,"totalBytes":10485760,"speedBps":1048576,"etaSec":5,"progress":50,"resumable":false}""")
        )
        assertEquals("t1", task.id)
        assertEquals("running", task.status)
        assertTrue(task.isActive)
        assertEquals(50, task.progress)
    }
}
