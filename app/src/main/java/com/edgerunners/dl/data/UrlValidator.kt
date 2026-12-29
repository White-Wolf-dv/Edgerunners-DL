package com.edgerunners.dl.data

import com.edgerunners.dl.domain.DlError
import java.net.URI
import java.util.Locale

/**
 * Validates and canonicalizes single-video YouTube URLs.
 * Mirrors the strict allowlist from PulseFetch (`youtube-DL-cyberpunk`).
 */
object UrlValidator {

    private val ALLOWED_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com",
        "youtu.be",
    )

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val URL_IN_TEXT_REGEX = Regex("""https?://[^\s<>"'()]+""")
    private val FORBIDDEN_FILE_CHARS = Regex("""[<>:"/\\|?*\x00-\x1F]""")
    private val TRAILING_URL_PUNCTUATION = charArrayOf('.', ',', ';', ')', ']', '،', '؛', '»', '>', '}')

    /**
     * Extracts the first HTTP(S) URL inside arbitrary shared text (e.g., from YouTube Share Sheet).
     */
    fun extractUrlFromSharedText(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val matches = URL_IN_TEXT_REGEX.findAll(rawText)
        for (m in matches) {
            val candidate = m.value.trimEnd(*TRAILING_URL_PUNCTUATION)
            if (runCatching { extractVideoId(candidate) }.isSuccess) {
                return candidate
            }
        }
        return matches.firstOrNull()?.value?.trimEnd(*TRAILING_URL_PUNCTUATION)
    }

    fun extractVideoId(rawUrl: String): String {
        val url = rawUrl.trim()
        if (url.isEmpty()) {
            throw DlError.InvalidUrl("آدرس ویدیو خالی است.")
        }
        if (url.length > 2048) {
            throw DlError.InvalidUrl("آدرس ویدیو بیش از حد طولانی است.")
        }

        val uri = try {
            URI(url)
        } catch (_: Exception) {
            throw DlError.InvalidUrl("ساختار لینک معتبر نیست.")
        }

        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") {
            throw DlError.InvalidUrl("فقط آدرس‌های http و https پشتیبانی می‌شوند.")
        }

        val host = uri.host?.lowercase(Locale.US) ?: throw DlError.InvalidUrl("دامنه لینک نامعتبر است.")
        if (host !in ALLOWED_HOSTS) {
            throw DlError.InvalidUrl("فقط لینک‌های معتبر YouTube (youtube.com / youtu.be) مجاز هستند.")
        }

        val path = uri.rawPath ?: ""
        val parts = path.split('/').filter { it.isNotEmpty() }

        val videoId: String? = if (host == "youtu.be") {
            parts.firstOrNull()
        } else {
            when {
                path == "/watch" || path == "/watch/" -> parseQueryParam(uri.rawQuery, "v")
                parts.size >= 2 && parts[0] in setOf("shorts", "embed", "live", "v") -> parts[1]
                else -> null
            }
        }

        if (videoId == null || !VIDEO_ID_REGEX.matches(videoId)) {
            throw DlError.InvalidUrl("شناسه تک‌ویدیوی YouTube در این لینک پیدا نشد.")
        }
        return videoId
    }

    fun normalize(rawUrl: String): Pair<String, String> {
        val videoId = extractVideoId(rawUrl)
        return "https://www.youtube.com/watch?v=$videoId" to videoId
    }

    fun sanitizeFilename(name: String, maxLen: Int = 96): String {
        val cleaned = FORBIDDEN_FILE_CHARS.replace(name, "_")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '.')
            .ifEmpty { "edgerunners_media" }
        return if (cleaned.length > maxLen) cleaned.take(maxLen).trimEnd(' ', '.') else cleaned
    }

    private fun parseQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        return rawQuery.split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
            }
            .firstOrNull { it.first == key }
            ?.second
    }
}
