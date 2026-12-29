package com.edgerunners.dl.data

import com.edgerunners.dl.domain.DlError
import com.edgerunners.dl.domain.MediaInfo
import com.edgerunners.dl.domain.SubtitleOption
import com.edgerunners.dl.domain.VideoQualityOption
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure JVM parser turning raw `yt-dlp --dump-single-json` output into clean domain models.
 * Enforces strict DRM refusal and groups the best stream per resolution tier.
 */
object FormatParser {

    private val PREFERRED_SUB_LANGS = listOf(
        "fa", "en", "en-US", "en-GB", "de", "fr", "es", "ar", "tr", "ru", "ja", "zh-Hans",
    )

    fun parse(jsonText: String, canonicalUrl: String, fallbackVideoId: String, ffmpegReady: Boolean): MediaInfo {
        val root = try {
            JSONObject(jsonText)
        } catch (e: Exception) {
            throw DlError.ExtractionFailed("پاسخ yt-dlp قابل تحلیل نبود.", e)
        }

        if (root.optBoolean("drm", false) || root.optString("drm").equals("true", ignoreCase = true)) {
            throw DlError.DrmProtected("این محتوا دارای محافظت DRM است و دانلود آن پشتیبانی نمی‌شود.")
        }

        val rawFormats = root.optJSONArray("formats") ?: JSONArray()
        val usable = ArrayList<JSONObject>(rawFormats.length())
        for (i in 0 until rawFormats.length()) {
            val fmt = rawFormats.optJSONObject(i) ?: continue
            if (!isDrmFormat(fmt)) {
                usable.add(fmt)
            }
        }

        if (rawFormats.length() > 0 && usable.isEmpty()) {
            throw DlError.DrmProtected("همه جریان‌های این ویدیو دارای محافظت DRM هستند و پشتیبانی نمی‌شوند.")
        }

        val duration = root.optDouble("duration", 0.0).takeIf { !it.isNaN() && it > 0 } ?: 0.0
        val bestAudioSize = pickBestAudioSize(usable, duration)

        data class Candidate(
            val option: VideoQualityOption,
            val score: Long,
        )

        val byHeight = LinkedHashMap<Int, Candidate>()
        val h264Heights = HashSet<Int>()

        for (fmt in usable) {
            val vcodec = fmt.optNonNullString("vcodec", "none")
            if (vcodec == "none") continue

            val height = fmt.optInt("height", 0)
            if (height < 144) continue

            val acodec = fmt.optNonNullString("acodec", "none")
            val isAdaptive = acodec == "none"
            if (!ffmpegReady && isAdaptive) continue

            val codecLabel = formatCodecLabel(vcodec)
            if (codecLabel == "H.264") {
                h264Heights.add(height)
            }

            val fps = fmt.optDouble("fps", 0.0).takeIf { !it.isNaN() && it > 0 }?.roundToInt() ?: 0
            val vSize = estimateSizeBytes(fmt, duration)
            val totalSize = if (isAdaptive && vSize != null && bestAudioSize != null) {
                vSize + bestAudioSize
            } else {
                vSize
            }

            val dynamicRange = fmt.optNonNullString("dynamic_range", "SDR").uppercase(Locale.US)
            val isHdr = dynamicRange.isNotBlank() && dynamicRange != "SDR" && dynamicRange != "NONE"
            val ext = fmt.optNonNullString("ext", "mp4")
            val bitrate = fmt.optDouble("tbr", 0.0).takeIf { !it.isNaN() && it > 0 }
                ?: fmt.optDouble("vbr", 0.0).takeIf { !it.isNaN() && it > 0 }
                ?: 0.0

            val score =
                (if (fps >= 50) 1_000_000_000L else 0L) +
                    (if (isHdr) 100_000_000L else 0L) +
                    (if (codecLabel == "H.264" && ext == "mp4") 10_000_000L else 0L) +
                    (if (ext == "mp4") 1_000_000L else 0L) +
                    bitrate.roundToInt().toLong()

            val option = VideoQualityOption(
                id = "video-$height",
                height = height,
                width = fmt.optInt("width", 0),
                label = "${height}p",
                tier = resolutionTier(height),
                fps = fps,
                isHdr = isHdr,
                codec = codecLabel,
                ext = ext,
                estimatedBytes = totalSize,
                isAdaptive = isAdaptive,
                hasH264 = codecLabel == "H.264",
            )

            val existing = byHeight[height]
            if (existing == null || score > existing.score) {
                byHeight[height] = Candidate(option, score)
            }
        }

        val sortedQualities = byHeight.values
            .map { cand ->
                cand.option.copy(hasH264 = cand.option.height in h264Heights)
            }
            .sortedByDescending { it.height }

        val videoId = root.optNonNullString("id", fallbackVideoId)
        val title = root.optNonNullString("title", "YouTube Video")
        val channel = root.optNonNullString("uploader")
            .ifBlank { root.optNonNullString("channel") }
            .ifBlank { "YouTube" }
        val thumbnail = pickBestThumbnail(root)

        return MediaInfo(
            videoId = videoId,
            canonicalUrl = canonicalUrl,
            title = title,
            channel = channel,
            durationSeconds = duration.toLong(),
            thumbnailUrl = thumbnail,
            videoQualities = sortedQualities,
            subtitles = extractSubtitles(root),
            ffmpegReady = ffmpegReady,
        )
    }

    fun formatCodecLabel(codec: String?): String {
        if (codec.isNullOrBlank() || codec == "none") return ""
        val lower = codec.lowercase(Locale.US)
        return when {
            lower.startsWith("av01") -> "AV1"
            lower.startsWith("vp09") || lower.startsWith("vp9") -> "VP9"
            lower.startsWith("avc1") || lower.startsWith("h264") -> "H.264"
            lower.startsWith("hev1") || lower.startsWith("hvc1") -> "HEVC"
            lower.startsWith("mp4a") -> "AAC"
            lower.startsWith("opus") -> "OPUS"
            else -> lower.substringBefore('.').uppercase(Locale.US)
        }
    }

    fun resolutionTier(height: Int): String = when {
        height >= 4320 -> "8K"
        height >= 2160 -> "4K"
        height >= 1440 -> "2K"
        height >= 1080 -> "Full HD"
        height >= 720 -> "HD"
        else -> "SD"
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "نامشخص"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun formatDuration(totalSeconds: Long): String {
        if (totalSeconds <= 0L) return "00:00"
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun estimateAudioBytes(abrKbps: Int, durationSeconds: Long): Long? {
        if (abrKbps <= 0 || durationSeconds <= 0) return null
        return ((abrKbps * 1000.0) / 8.0 * durationSeconds).toLong()
    }

    private fun isDrmFormat(fmt: JSONObject): Boolean {
        val hasDrm = fmt.opt("has_drm")
        val drm = fmt.opt("drm")
        return hasDrm == true ||
            hasDrm?.toString().equals("true", ignoreCase = true) ||
            drm == true ||
            drm?.toString().equals("true", ignoreCase = true)
    }

    private fun JSONObject.optNonNullString(key: String, fallback: String = ""): String {
        if (isNull(key)) return fallback
        val value = optString(key, fallback)
        return if (value.isBlank() || value == "null") fallback else value
    }

    private fun estimateSizeBytes(fmt: JSONObject, duration: Double): Long? {
        val exact = fmt.optLong("filesize", -1L)
        if (exact > 0L) return exact
        val approx = fmt.optLong("filesize_approx", -1L)
        if (approx > 0L) return approx
        val bitrate = listOf("tbr", "vbr", "abr")
            .asSequence()
            .map { fmt.optDouble(it, 0.0) }
            .firstOrNull { !it.isNaN() && it > 0.0 }
        return if (bitrate != null && duration > 0.0) {
            ((bitrate * 1000.0 / 8.0) * duration).toLong()
        } else {
            null
        }
    }

    private fun pickBestAudioSize(formats: List<JSONObject>, duration: Double): Long? {
        val best = formats
            .filter { fmt ->
                val ac = fmt.optNonNullString("acodec", "none")
                val vc = fmt.optNonNullString("vcodec", "none")
                ac != "none" && vc == "none"
            }
            .maxByOrNull { fmt ->
                val abr = fmt.optDouble("abr", 0.0).takeIf { !it.isNaN() } ?: 0.0
                val tbr = fmt.optDouble("tbr", 0.0).takeIf { !it.isNaN() } ?: 0.0
                maxOf(abr, tbr)
            }
        return best?.let { estimateSizeBytes(it, duration) }
    }

    private fun pickBestThumbnail(root: JSONObject): String? {
        val direct = root.optNonNullString("thumbnail").takeIf { it.startsWith("http") }
        if (direct != null) return direct
        val list = root.optJSONArray("thumbnails") ?: return null
        var bestUrl: String? = null
        var bestWidth = -1
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            val url = item.optNonNullString("url")
            if (!url.startsWith("http")) continue
            val w = item.optInt("width", 0)
            if (w >= bestWidth) {
                bestWidth = w
                bestUrl = url
            }
        }
        return bestUrl
    }

    private fun extractSubtitles(root: JSONObject): List<SubtitleOption> {
        val manual = root.optJSONObject("subtitles") ?: JSONObject()
        val auto = root.optJSONObject("automatic_captions") ?: JSONObject()
        val seen = HashSet<String>()
        val result = ArrayList<SubtitleOption>()

        fun addLang(source: JSONObject, code: String, isAuto: Boolean) {
            if (code in seen || code == "live_chat") return
            val arr = source.optJSONArray(code) ?: return
            if (arr.length() == 0) return
            val first = arr.optJSONObject(0)
            val label = first?.optNonNullString("name")?.ifBlank { code } ?: code
            seen.add(code)
            result.add(SubtitleOption(code = code, label = label, isAuto = isAuto))
        }

        for (code in PREFERRED_SUB_LANGS) {
            if (manual.has(code)) addLang(manual, code, false)
        }
        val manualKeys = manual.keys().asSequence().toList().sorted()
        for (code in manualKeys) {
            addLang(manual, code, false)
        }
        for (code in PREFERRED_SUB_LANGS) {
            if (auto.has(code) && code !in seen) addLang(auto, code, true)
        }
        return result.take(25)
    }
}
