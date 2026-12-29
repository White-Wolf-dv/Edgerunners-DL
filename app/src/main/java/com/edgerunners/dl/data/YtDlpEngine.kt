package com.edgerunners.dl.data

import android.content.Context
import com.edgerunners.dl.domain.AudioPreset
import com.edgerunners.dl.domain.DlError
import com.edgerunners.dl.domain.DownloadKind
import com.edgerunners.dl.domain.DownloadRequestSpec
import com.edgerunners.dl.domain.EngineStatus
import com.edgerunners.dl.domain.MediaInfo
import com.edgerunners.dl.domain.VideoContainer
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class DownloadProgressSnapshot(
    val percent: Float,
    val speedText: String,
    val etaText: String,
    val statusLine: String,
    val isMerging: Boolean,
)

/**
 * On-device `yt-dlp` + `FFmpeg` engine powered by `youtubedl-android`.
 * Runs strictly non-DRM single-video extraction without external servers or cookies.
 */
class YtDlpEngine(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val _status = MutableStateFlow(EngineStatus())
    val status: StateFlow<EngineStatus> = _status.asStateFlow()

    private val initMutex = Mutex()

    private val speedRegex = Regex("""at\s+([0-9.]+\s*[KMGT]?i?B/s)""", RegexOption.IGNORE_CASE)

    suspend fun ensureInitialized(): Boolean = withContext(ioDispatcher) {
        if (_status.value.initialized) return@withContext true
        // Serialize concurrent init requests (e.g. cold-start Share Sheet + ViewModel init)
        initMutex.withLock {
            if (_status.value.initialized) return@withLock true

            _status.update { it.copy(initializing = true, errorMessage = null) }
            try {
                YoutubeDL.getInstance().init(context.applicationContext)
                var ffmpegOk = false
                try {
                    FFmpeg.getInstance().init(context.applicationContext)
                    ffmpegOk = true
                } catch (_: Throwable) {
                    ffmpegOk = false
                }

                val version = runCatching { YoutubeDL.getInstance().version(context.applicationContext) }.getOrNull()
                _status.value = EngineStatus(
                    initialized = true,
                    initializing = false,
                    ytdlpVersion = version ?: "embedded",
                    ffmpegAvailable = ffmpegOk,
                    errorMessage = null,
                )
                true
            } catch (e: CancellationException) {
                _status.update { it.copy(initializing = false) }
                throw e
            } catch (e: Throwable) {
                _status.value = EngineStatus(
                    initialized = false,
                    initializing = false,
                    ytdlpVersion = null,
                    ffmpegAvailable = false,
                    errorMessage = e.message ?: "راه‌اندازی موتور yt-dlp ناموفق بود.",
                )
                false
            }
        }
    }

    suspend fun updateYtDlp(): Result<String> = withContext(ioDispatcher) {
        if (!_status.value.initialized && !ensureInitialized()) {
            return@withContext Result.failure(
                DlError.EngineUnavailable(_status.value.errorMessage ?: "موتور آماده نیست."),
            )
        }
        _status.update { it.copy(updating = true) }
        try {
            val updateStatus = YoutubeDL.getInstance().updateYoutubeDL(
                context.applicationContext,
                YoutubeDL.UpdateChannel.STABLE,
            )
            val version = runCatching { YoutubeDL.getInstance().version(context.applicationContext) }.getOrNull()
            _status.update {
                it.copy(
                    updating = false,
                    ytdlpVersion = version ?: it.ytdlpVersion,
                )
            }
            val msg = when (updateStatus) {
                YoutubeDL.UpdateStatus.DONE -> "yt-dlp به آخرین نسخه به‌روزرسانی شد."
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp از قبل به‌روز است."
                else -> "به‌روزرسانی انجام نشد."
            }
            Result.success(msg)
        } catch (e: CancellationException) {
            _status.update { it.copy(updating = false) }
            throw e
        } catch (e: Throwable) {
            _status.update { it.copy(updating = false) }
            Result.failure(DlError.ExtractionFailed(e.message ?: "خطا در به‌روزرسانی yt-dlp", e))
        }
    }

    suspend fun inspect(rawUrl: String): MediaInfo = withContext(ioDispatcher) {
        val (canonicalUrl, videoId) = UrlValidator.normalize(rawUrl)
        if (!_status.value.initialized && !ensureInitialized()) {
            throw DlError.EngineUnavailable(
                _status.value.errorMessage ?: "موتور yt-dlp در این دستگاه مقداردهی نشد.",
            )
        }

        val request = YoutubeDLRequest(canonicalUrl).apply {
            addOption("--dump-single-json")
            addOption("--no-warnings")
            addOption("--no-playlist")
            addOption("--skip-download")
            addOption("--no-check-certificates")
        }

        val processId = "inspect-$videoId-${System.nanoTime()}"
        val response = try {
            YoutubeDL.getInstance().execute(request, processId)
        } catch (e: CancellationException) {
            cancelProcess(processId)
            throw e
        } catch (e: Throwable) {
            val msg = humanizeError(e.message)
            throw DlError.ExtractionFailed(msg, e)
        }

        val rawOut = response.out?.trim().orEmpty()
        val jsonStart = rawOut.indexOf('{')
        if (jsonStart < 0) {
            throw DlError.ExtractionFailed("اطلاعاتی از YouTube دریافت نشد. ممکن است ویدیو خصوصی یا محدود باشد.")
        }
        val jsonText = rawOut.substring(jsonStart)

        FormatParser.parse(
            jsonText = jsonText,
            canonicalUrl = canonicalUrl,
            fallbackVideoId = videoId,
            ffmpegReady = _status.value.ffmpegAvailable,
        )
    }

    suspend fun downloadToStaging(
        jobId: String,
        spec: DownloadRequestSpec,
        stagingDir: File,
        onProgress: (DownloadProgressSnapshot) -> Unit,
    ): List<File> = withContext(ioDispatcher) {
        if (!_status.value.initialized && !ensureInitialized()) {
            throw DlError.EngineUnavailable(
                _status.value.errorMessage ?: "موتور yt-dlp آماده نیست.",
            )
        }

        if (stagingDir.exists()) stagingDir.deleteRecursively()
        stagingDir.mkdirs()

        val safeTitle = UrlValidator.sanitizeFilename(spec.title, maxLen = 72)
        val outputTemplate = File(stagingDir, "$safeTitle [${spec.videoId}].%(ext)s").absolutePath
        val ffmpegOk = _status.value.ffmpegAvailable

        val request = YoutubeDLRequest(spec.url).apply {
            addOption("--no-playlist")
            addOption("--no-mtime")
            addOption("--no-warnings")
            addOption("--newline")
            addOption("--no-check-certificates")
            addOption("-o", outputTemplate)

            when (spec.kind) {
                DownloadKind.VIDEO -> configureVideoRequest(this, spec, ffmpegOk)
                DownloadKind.AUDIO -> configureAudioRequest(this, spec, ffmpegOk)
            }
        }

        try {
            YoutubeDL.getInstance().execute(request, jobId) { progress, etaSeconds, line ->
                val rawLine = line.orEmpty()
                val speed = speedRegex.find(rawLine)?.groupValues?.getOrNull(1).orEmpty()
                val eta = formatEta(etaSeconds)
                val isMerging = rawLine.contains("[Merger]", ignoreCase = true) ||
                    rawLine.contains("[VideoConvertor]", ignoreCase = true) ||
                    rawLine.contains("[ExtractAudio]", ignoreCase = true) ||
                    rawLine.contains("[EmbedThumbnail]", ignoreCase = true) ||
                    rawLine.contains("[ffmpeg]", ignoreCase = true)

                val pct = when {
                    isMerging -> 99f
                    progress >= 0f -> progress.coerceIn(0f, 100f)
                    else -> -1f
                }

                val statusText = when {
                    rawLine.contains("[ExtractAudio]", ignoreCase = true) -> "در حال استخراج صوت..."
                    rawLine.contains("[EmbedThumbnail]", ignoreCase = true) -> "در حال درج کاور..."
                    rawLine.contains("[Merger]", ignoreCase = true) -> "در حال ترکیب ویدیو و صوت..."
                    rawLine.contains("[VideoConvertor]", ignoreCase = true) -> "در حال تبدیل سازگاری..."
                    pct >= 0f -> "در حال دریافت جریان رسانه"
                    else -> "در حال آماده‌سازی..."
                }

                onProgress(
                    DownloadProgressSnapshot(
                        percent = pct,
                        speedText = speed,
                        etaText = eta,
                        statusLine = statusText,
                        isMerging = isMerging,
                    ),
                )
            }
        } catch (e: CancellationException) {
            cancelProcess(jobId)
            throw e
        } catch (e: Throwable) {
            throw DlError.ExtractionFailed(humanizeError(e.message), e)
        }

        val produced = stagingDir.listFiles()
            ?.filter { file ->
                file.isFile &&
                    file.length() > 0L &&
                    !file.name.endsWith(".part") &&
                    !file.name.endsWith(".ytdl") &&
                    !file.name.endsWith(".temp")
            }
            ?.sortedByDescending { it.length() }
            .orEmpty()

        if (produced.isEmpty()) {
            throw DlError.ExtractionFailed("فایل خروجی پس از اتمام دانلود پیدا نشد.")
        }
        produced
    }

    fun cancelProcess(jobId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(jobId) }
    }

    private fun configureVideoRequest(
        request: YoutubeDLRequest,
        spec: DownloadRequestSpec,
        ffmpegOk: Boolean,
    ) {
        val h = spec.height ?: 1080
        if (!ffmpegOk) {
            request.addOption("-f", "best[height<=$h][ext=mp4]/best[height<=$h]/best")
            return
        }

        when (spec.container) {
            VideoContainer.MP4 -> {
                // Prioritize H.264 + AAC for maximum compatibility (Android players + Windows Media Player)
                val selector =
                    "bestvideo[height<=$h][vcodec^=avc1]+bestaudio[acodec^=mp4a]/" +
                        "bestvideo[height<=$h][ext=mp4]+bestaudio[ext=m4a]/" +
                        "bestvideo[height<=$h]+bestaudio/" +
                        "best[height<=$h]/best"
                request.addOption("-f", selector)
                request.addOption("--merge-output-format", "mp4")
            }

            VideoContainer.MKV -> {
                request.addOption("-f", "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best")
                request.addOption("--merge-output-format", "mkv")
            }

            VideoContainer.WEBM -> {
                request.addOption(
                    "-f",
                    "bestvideo[height<=$h][ext=webm]+bestaudio[ext=webm]/bestvideo[height<=$h]+bestaudio/best[height<=$h]/best",
                )
                request.addOption("--merge-output-format", "webm")
            }
        }

        val subCode = spec.subtitleCode?.takeIf { it.isNotBlank() }
        if (subCode != null) {
            request.addOption("--write-subs")
            request.addOption("--write-auto-subs")
            request.addOption("--sub-langs", subCode)
            request.addOption("--convert-subs", "srt")
        }
    }

    private fun configureAudioRequest(
        request: YoutubeDLRequest,
        spec: DownloadRequestSpec,
        ffmpegOk: Boolean,
    ) {
        val preset = AudioPreset.fromId(spec.audioPresetId ?: "mp3-320") ?: AudioPreset.ALL.first()
        if (!ffmpegOk || preset.id == "m4a") {
            request.addOption("-f", "bestaudio[ext=m4a]/bestaudio/best")
            if (ffmpegOk && spec.embedThumbnail) {
                request.addOption("--embed-thumbnail")
                request.addOption("--embed-metadata")
            }
            return
        }

        request.addOption("-f", "bestaudio/best")
        request.addOption("-x")
        when (preset.id) {
            "mp3-320" -> {
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "320K")
            }
            "mp3-192" -> {
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "192K")
            }
            "mp3-128" -> {
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "128K")
            }
            "opus" -> {
                request.addOption("--audio-format", "opus")
                request.addOption("--audio-quality", "0")
            }
            "flac" -> {
                request.addOption("--audio-format", "flac")
                request.addOption("--audio-quality", "0")
            }
            "wav" -> {
                request.addOption("--audio-format", "wav")
                request.addOption("--audio-quality", "0")
            }
        }
        request.addOption("--embed-metadata")
        if (spec.embedThumbnail && preset.id != "wav") {
            request.addOption("--embed-thumbnail")
        }
    }

    private fun formatEta(seconds: Long): String {
        if (seconds <= 0L) return ""
        return FormatParser.formatDuration(seconds)
    }

    private fun humanizeError(raw: String?): String {
        val msg = raw.orEmpty()
        return when {
            msg.contains("drm", ignoreCase = true) ->
                "این محتوا دارای محافظت DRM است و دانلود آن مجاز نیست."
            msg.contains("Private video", ignoreCase = true) ->
                "این ویدیو خصوصی است و قابل دسترسی نیست."
            msg.contains("members-only", ignoreCase = true) ||
                msg.contains("Join this channel", ignoreCase = true) ->
                "این ویدیو مخصوص اعضای کانال است و قابل دانلود نیست."
            msg.contains("Sign in to confirm your age", ignoreCase = true) ||
                msg.contains("age-restricted", ignoreCase = true) ->
                "این ویدیو دارای محدودیت سنی است و نیاز به ورود به حساب دارد."
            msg.contains("Video unavailable", ignoreCase = true) ->
                "این ویدیو در دسترس نیست یا حذف شده است."
            msg.contains("Sign in to confirm", ignoreCase = true) ->
                "یوتیوب درخواست تأیید ورود داد؛ به‌روزرسانی yt-dlp از بخش تنظیمات را امتحان کنید."
            msg.contains("Requested format is not available", ignoreCase = true) ->
                "کیفیت انتخاب‌شده برای این ویدیو در دسترس نیست؛ کیفیت دیگری انتخاب کنید."
            msg.contains("HTTP Error 403", ignoreCase = true) ->
                "دسترسی موقت مسدود شد (403)؛ به‌روزرسانی yt-dlp یا تغییر شبکه را امتحان کنید."
            msg.contains("HTTP Error 429", ignoreCase = true) ->
                "تعداد درخواست‌ها زیاد است (429)؛ چند دقیقه صبر کنید و دوباره تلاش کنید."
            msg.contains("No space left on device", ignoreCase = true) ||
                msg.contains("ENOSPC", ignoreCase = true) ->
                "فضای ذخیره‌سازی گوشی کافی نیست."
            msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("Network is unreachable", ignoreCase = true) ->
                "اتصال اینترنت برقرار نیست یا دسترسی به یوتیوب محدود است."
            msg.isBlank() -> "خطای نامشخص در استخراج رسانه رخ داد."
            else -> msg.lineSequence().lastOrNull { it.isNotBlank() }?.take(180) ?: msg.take(180)
        }
    }
}
