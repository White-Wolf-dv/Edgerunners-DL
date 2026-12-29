package com.edgerunners.dl.data

import com.edgerunners.dl.domain.DlError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatParserTest {

    @Test
    fun parsesQualitiesHdrAndSubtitles() {
        val sampleJson = """
            {
              "id": "dQw4w9WgXcQ",
              "title": "Night City Run",
              "uploader": "Trigger Studio",
              "duration": 120,
              "thumbnail": "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
              "formats": [
                {"vcodec":"none","acodec":"opus","abr":160,"filesize":2400000},
                {"vcodec":"av01.0.08M.08","acodec":"none","height":2160,"width":3840,"fps":60,"dynamic_range":"HDR10","ext":"mp4","filesize":90000000,"tbr":6000},
                {"vcodec":"avc1.64002a","acodec":"none","height":1080,"width":1920,"fps":60,"dynamic_range":"SDR","ext":"mp4","filesize":40000000,"tbr":3000},
                {"vcodec":"avc1.42001E","acodec":"mp4a.40.2","height":720,"width":1280,"fps":30,"dynamic_range":"SDR","ext":"mp4","filesize":18000000,"tbr":1200}
              ],
              "subtitles": {
                "en": [{"name": "English"}],
                "fa": [{"name": "Persian"}]
              }
            }
        """.trimIndent()

        val info = FormatParser.parse(
            jsonText = sampleJson,
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            fallbackVideoId = "dQw4w9WgXcQ",
            ffmpegReady = true,
        )

        assertEquals("Night City Run", info.title)
        assertEquals(3, info.videoQualities.size)
        assertEquals(2160, info.videoQualities[0].height)
        assertTrue(info.videoQualities[0].isHdr)
        assertEquals("AV1", info.videoQualities[0].codec)
        assertEquals("4K", info.videoQualities[0].tier)
        assertEquals("fa", info.subtitles.first().code)
    }

    @Test(expected = DlError.DrmProtected::class)
    fun refusesDrmContent() {
        val drmJson = """
            {
              "id": "dQw4w9WgXcQ",
              "title": "Protected Stream",
              "drm": true,
              "formats": []
            }
        """.trimIndent()

        FormatParser.parse(
            jsonText = drmJson,
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            fallbackVideoId = "dQw4w9WgXcQ",
            ffmpegReady = true,
        )
    }

    @Test
    fun filtersAdaptiveWhenFfmpegMissing() {
        val sampleJson = """
            {
              "id": "dQw4w9WgXcQ",
              "title": "Progressive Test",
              "duration": 60,
              "formats": [
                {"vcodec":"avc1.64002a","acodec":"none","height":1080,"width":1920,"fps":30,"ext":"mp4","filesize":20000000},
                {"vcodec":"avc1.42001E","acodec":"mp4a.40.2","height":720,"width":1280,"fps":30,"ext":"mp4","filesize":10000000}
              ]
            }
        """.trimIndent()

        val info = FormatParser.parse(
            jsonText = sampleJson,
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            fallbackVideoId = "dQw4w9WgXcQ",
            ffmpegReady = false,
        )

        assertEquals(1, info.videoQualities.size)
        assertEquals(720, info.videoQualities[0].height)
    }

    @Test
    fun formatsBytesAndDuration() {
        assertEquals("02:05", FormatParser.formatDuration(125))
        assertEquals("1:01:01", FormatParser.formatDuration(3661))
        assertEquals("2.0 MB", FormatParser.formatBytes(2L * 1024L * 1024L))
    }

    @Test
    fun handlesNullJsonMetadataAndFormatDrm() {
        val json = """
            {
              "id": "dQw4w9WgXcQ",
              "title": null,
              "uploader": null,
              "channel": "Fallback Channel",
              "duration": 90,
              "formats": [
                {"vcodec":"avc1.42001E","acodec":"mp4a.40.2","height":720,"drm":true},
                {"vcodec":"avc1.42001E","acodec":"mp4a.40.2","height":480,"ext":"mp4","filesize":5000000}
              ]
            }
        """.trimIndent()

        val info = FormatParser.parse(
            jsonText = json,
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            fallbackVideoId = "dQw4w9WgXcQ",
            ffmpegReady = true,
        )

        assertEquals("YouTube Video", info.title)
        assertEquals("Fallback Channel", info.channel)
        assertEquals(1, info.videoQualities.size)
        assertEquals(480, info.videoQualities[0].height)
    }
}
