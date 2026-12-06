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

    @Test
    fun `hls dash manifest parser and server probe parser extract quality variants`() {
        val hlsManifest = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=4800000,RESOLUTION=1920x1080,FRAME-RATE=60.0,CODECS="avc1.64002a,mp4a.40.2"
            1080p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2400000,RESOLUTION=1280x720,FRAME-RATE=30.0,CODECS="avc1.64001f,mp4a.40.2"
            720p/index.m3u8
        """.trimIndent()
        val (hlsVars, _) = FilgerMediaSniffer.parseHlsPlaylistMetadata(hlsManifest, "https://cdn.example.com/vod/master.m3u8")
        assertEquals(2, hlsVars.size)
        assertEquals(1080, hlsVars[0].height)
        assertEquals("H.264", hlsVars[0].codec)
        assertEquals("AAC", hlsVars[0].audioCodec)
        assertEquals("https://cdn.example.com/vod/1080p/index.m3u8", hlsVars[0].url)

        val dashManifest = """
            <MPD mediaPresentationDuration="PT10M0S">
              <Period><AdaptationSet contentType="video">
                <Representation width="3840" height="2160" bandwidth="14200000" frameRate="60" codecs="vp09.00.51"/>
                <Representation width="1920" height="1080" bandwidth="4600000" frameRate="60000/1001" codecs="avc1.64002a"/>
              </AdaptationSet></Period>
            </MPD>
        """.trimIndent()
        val (dashVars, dur) = FilgerMediaSniffer.parseDashManifestMetadata(dashManifest)
        assertEquals(600, dur)
        assertEquals(2, dashVars.size)
        assertEquals(2160, dashVars[0].height)
        assertEquals("VP9", dashVars[0].codec)
        assertTrue(dashVars[0].sizeBytes > 0L)

        val probeJson = JSONObject(
            """
            {
              "url": "https://youtube.com/watch?v=abc",
              "kind": "media",
              "engine": "ytdlp",
              "engineReady": true,
              "title": "Frieren Live",
              "filename": "Frieren Live.mp4",
              "durationSec": 868,
              "width": 3840,
              "height": 2160,
              "fps": 60,
              "videoCodec": "VP9",
              "audioCodec": "Opus",
              "extractor": "Youtube",
              "qualities": [
                {"id":"2160p","label":"4K 2160p · 60fps","width":3840,"height":2160,"fps":60,"bitrateBps":14200000,"codec":"VP9","audioCodec":"Opus","sizeBytes":640000000},
                {"id":"1080p","label":"1080p Full HD · 60fps","width":1920,"height":1080,"fps":60,"bitrateBps":4600000,"codec":"H.264","audioCodec":"AAC","sizeBytes":285000000}
              ],
              "subtitles": [
                {"lang":"id","label":"Indonesian","formats":["ass","vtt"],"auto":false}
              ]
            }
            """.trimIndent()
        )
        val probe = FilgerApiClient.parseProbeResult(probeJson)
        assertEquals("Frieren Live", probe.title)
        assertEquals(2, probe.qualities.size)
        assertEquals("2160p", probe.qualities[0].id)
        assertEquals(285000000L, probe.qualities[1].sizeBytes)
        assertEquals(1, probe.subtitles.size)
        assertEquals("id", probe.subtitles[0].lang)
    }
}
