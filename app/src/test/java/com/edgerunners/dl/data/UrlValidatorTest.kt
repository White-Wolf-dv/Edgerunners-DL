package com.edgerunners.dl.data

import com.edgerunners.dl.domain.DlError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlValidatorTest {

    @Test
    fun extractsWatchUrl() {
        val (canonical, id) = UrlValidator.normalize("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s")
        assertEquals("dQw4w9WgXcQ", id)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", canonical)
    }

    @Test
    fun extractsShortsAndYoutuBe() {
        assertEquals("abcDEF123_-", UrlValidator.extractVideoId("https://youtube.com/shorts/abcDEF123_-?feature=share"))
        assertEquals("abcDEF123_-", UrlValidator.extractVideoId("https://youtu.be/abcDEF123_-?si=xyz"))
        assertEquals("abcDEF123_-", UrlValidator.extractVideoId("https://music.youtube.com/watch?v=abcDEF123_-"))
        assertEquals("abcDEF123_-", UrlValidator.extractVideoId("https://www.youtube.com/watch/?v=abcDEF123_-"))
        assertEquals("abcDEF123_-", UrlValidator.extractVideoId("https://www.youtube-nocookie.com/embed/abcDEF123_-"))
    }

    @Test
    fun extractsUrlFromSharedText() {
        val shared = "Watch this cool track https://youtu.be/dQw4w9WgXcQ?si=123 right now!"
        assertEquals("https://youtu.be/dQw4w9WgXcQ?si=123", UrlValidator.extractUrlFromSharedText(shared))
        val persianShared = "این ویدیو را ببین https://youtu.be/dQw4w9WgXcQ?si=123، عالی است»"
        assertEquals("https://youtu.be/dQw4w9WgXcQ?si=123", UrlValidator.extractUrlFromSharedText(persianShared))
        assertNull(UrlValidator.extractUrlFromSharedText("no links here"))
    }

    @Test(expected = DlError.InvalidUrl::class)
    fun rejectsNonYoutubeHost() {
        UrlValidator.normalize("https://example.com/watch?v=dQw4w9WgXcQ")
    }

    @Test(expected = DlError.InvalidUrl::class)
    fun rejectsJavascriptScheme() {
        UrlValidator.normalize("javascript:alert(1)")
    }

    @Test
    fun sanitizesFilename() {
        assertEquals("My_Video_Title", UrlValidator.sanitizeFilename("My:Video/Title  "))
    }
}
