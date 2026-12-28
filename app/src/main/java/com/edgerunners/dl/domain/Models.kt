package com.edgerunners.dl.domain

enum class VideoContainer(
    val id: String,
    val label: String,
    val hint: String,
) {
    MP4(
        id = "mp4",
        label = "MP4",
        hint = "اولویت با H.264/AAC برای پخش بی‌دردسر در همه گوشی‌ها و Windows Media Player.",
    ),
    MKV(
        id = "mkv",
        label = "MKV",
        hint = "نگه‌داری کیفیت خام اصلی (AV1/VP9/HDR) بدون تبدیل مجدد.",
    ),
    WEBM(
        id = "webm",
        label = "WEBM",
        hint = "کدک اصلی یوتیوب (VP9/AV1 + Opus) با حجم بهینه.",
    ),
    ;

    companion object {
        fun fromId(id: String): VideoContainer = entries.firstOrNull { it.id == id } ?: MP4
    }
}

enum class DownloadKind {
    VIDEO,
    AUDIO,
}

enum class JobStatus {
    QUEUED,
    RUNNING,
    MERGING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

data class VideoQualityOption(
    val id: String,
    val height: Int,
    val width: Int,
    val label: String,
    val tier: String,
    val fps: Int,
    val isHdr: Boolean,
    val codec: String,
    val ext: String,
    val estimatedBytes: Long?,
    val isAdaptive: Boolean,
    val hasH264: Boolean,
)

data class AudioPreset(
    val id: String,
    val label: String,
    val ext: String,
    val abrKbps: Int,
    val badge: String,
    val requiresFfmpeg: Boolean,
) {
    companion object {
        val ALL: List<AudioPreset> = listOf(
            AudioPreset("mp3-320", "MP3 · 320 kbps", "mp3", 320, "بالاترین سازگاری", true),
            AudioPreset("mp3-192", "MP3 · 192 kbps", "mp3", 192, "متعادل", true),
            AudioPreset("mp3-128", "MP3 · 128 kbps", "mp3", 128, "کم‌حجم", true),
            AudioPreset("m4a", "M4A · AAC", "m4a", 160, "بومی موبایل", false),
            AudioPreset("opus", "OPUS · 160 kbps", "opus", 160, "اصل یوتیوب", true),
            AudioPreset("flac", "FLAC · بدون افت", "flac", 900, "آرشیو", true),
            AudioPreset("wav", "WAV · PCM", "wav", 1411, "ویرایش صوت", true),
        )

        fun fromId(id: String): AudioPreset? = ALL.firstOrNull { it.id == id }
    }
}

data class SubtitleOption(
    val code: String,
    val label: String,
    val isAuto: Boolean,
)

data class MediaInfo(
    val videoId: String,
    val canonicalUrl: String,
    val title: String,
    val channel: String,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val videoQualities: List<VideoQualityOption>,
    val subtitles: List<SubtitleOption>,
    val ffmpegReady: Boolean,
)

data class DownloadRequestSpec(
    val url: String,
    val videoId: String,
    val title: String,
    val thumbnailUrl: String?,
    val kind: DownloadKind,
    val qualityLabel: String,
    val height: Int? = null,
    val container: VideoContainer = VideoContainer.MP4,
    val audioPresetId: String? = null,
    val subtitleCode: String? = null,
    val embedThumbnail: Boolean = true,
)

data class DownloadJob(
    val id: String,
    val spec: DownloadRequestSpec,
    val status: JobStatus = JobStatus.QUEUED,
    val progressPercent: Float = 0f,
    val speedText: String = "",
    val etaText: String = "",
    val statusLine: String = "در صف دانلود",
    val outputUriString: String? = null,
    val outputDisplayName: String? = null,
    val mimeType: String? = null,
    val errorMessage: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class EngineStatus(
    val initialized: Boolean = false,
    val initializing: Boolean = false,
    val ytdlpVersion: String? = null,
    val ffmpegAvailable: Boolean = false,
    val errorMessage: String? = null,
    val updating: Boolean = false,
)

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val fxEnabled: Boolean = true,
    val embedThumbnail: Boolean = true,
    val selectedContainer: VideoContainer = VideoContainer.MP4,
)

sealed class DlError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InvalidUrl(message: String) : DlError(message)
    class DrmProtected(message: String) : DlError(message)
    class EngineUnavailable(message: String, cause: Throwable? = null) : DlError(message, cause)
    class ExtractionFailed(message: String, cause: Throwable? = null) : DlError(message, cause)
}

enum class HudTab(val indexCode: String, val label: String) {
    VIDEO("01", "ویدیو"),
    AUDIO("02", "صوت"),
    QUEUE("03", "صف"),
}
