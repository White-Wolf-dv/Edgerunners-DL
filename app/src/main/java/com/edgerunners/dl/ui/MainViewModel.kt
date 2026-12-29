package com.edgerunners.dl.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgerunners.dl.EdgerunnersApp
import com.edgerunners.dl.data.UrlValidator
import com.edgerunners.dl.domain.AppSettings
import com.edgerunners.dl.domain.AudioPreset
import com.edgerunners.dl.domain.DownloadJob
import com.edgerunners.dl.domain.DownloadKind
import com.edgerunners.dl.domain.DownloadRequestSpec
import com.edgerunners.dl.domain.EngineStatus
import com.edgerunners.dl.domain.HudTab
import com.edgerunners.dl.domain.JobStatus
import com.edgerunners.dl.domain.MediaInfo
import com.edgerunners.dl.domain.VideoContainer
import com.edgerunners.dl.domain.VideoQualityOption
import com.edgerunners.dl.service.DownloadService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ToastMessage(
    val id: Long,
    val text: String,
    val isError: Boolean,
)

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val engineStatus: EngineStatus = EngineStatus(),
    val jobs: List<DownloadJob> = emptyList(),
    val activeTab: HudTab = HudTab.VIDEO,
    val urlInput: String = "",
    val urlError: String? = null,
    val inspecting: Boolean = false,
    val mediaInfo: MediaInfo? = null,
    val selectedSubtitleCode: String? = null,
    val settingsOpen: Boolean = false,
    val subtitleSheetOpen: Boolean = false,
    val fxSweepKey: Int = 0,
    val glitchKey: Int = 0,
    val toast: ToastMessage? = null,
) {
    val activeQueueCount: Int
        get() = jobs.count {
            it.status == JobStatus.QUEUED || it.status == JobStatus.RUNNING || it.status == JobStatus.MERGING
        }
}

private data class TransientState(
    val activeTab: HudTab = HudTab.VIDEO,
    val urlInput: String = "",
    val urlError: String? = null,
    val inspecting: Boolean = false,
    val mediaInfo: MediaInfo? = null,
    val selectedSubtitleCode: String? = null,
    val settingsOpen: Boolean = false,
    val subtitleSheetOpen: Boolean = false,
    val fxSweepKey: Int = 0,
    val glitchKey: Int = 0,
    val toast: ToastMessage? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as EdgerunnersApp
    private val transient = MutableStateFlow(TransientState())
    private var inspectJob: Job? = null

    val uiState: StateFlow<MainUiState> = combine(
        app.settingsStore.settings,
        app.ytDlpEngine.status,
        app.queueRepository.jobs,
        transient,
    ) { settings, engine, jobs, t ->
        MainUiState(
            settings = settings,
            engineStatus = engine,
            jobs = jobs,
            activeTab = t.activeTab,
            urlInput = t.urlInput,
            urlError = t.urlError,
            inspecting = t.inspecting,
            mediaInfo = t.mediaInfo,
            selectedSubtitleCode = t.selectedSubtitleCode,
            settingsOpen = t.settingsOpen,
            subtitleSheetOpen = t.subtitleSheetOpen,
            fxSweepKey = t.fxSweepKey,
            glitchKey = t.glitchKey,
            toast = t.toast,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    init {
        viewModelScope.launch {
            app.ytDlpEngine.ensureInitialized()
        }
    }

    fun onUrlChanged(value: String) {
        transient.update { it.copy(urlInput = value, urlError = null) }
    }

    fun onSharedText(rawText: String?) {
        val extracted = UrlValidator.extractUrlFromSharedText(rawText) ?: return
        transient.update {
            it.copy(
                urlInput = extracted,
                urlError = null,
                activeTab = HudTab.VIDEO,
            )
        }
        inspectUrl(extracted)
    }

    fun inspectCurrentUrl() {
        inspectUrl(transient.value.urlInput)
    }

    fun pasteAndInspect(clipboardText: String?) {
        val extracted = UrlValidator.extractUrlFromSharedText(clipboardText)
        if (extracted == null) {
            showToast("لینک معتبری در کلیپ‌بورد پیدا نشد.", isError = true)
            return
        }
        transient.update { it.copy(urlInput = extracted, urlError = null) }
        inspectUrl(extracted)
    }

    private fun inspectUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            transient.update { it.copy(urlError = "ابتدا لینک YouTube را وارد کنید.") }
            return
        }
        try {
            UrlValidator.extractVideoId(trimmed)
        } catch (e: Exception) {
            transient.update { it.copy(urlError = e.message ?: "لینک معتبر نیست.") }
            return
        }

        inspectJob?.cancel()
        triggerSweep(withGlitch = true)
        transient.update { it.copy(inspecting = true, urlError = null) }

        inspectJob = viewModelScope.launch {
            try {
                val info = app.ytDlpEngine.inspect(trimmed)
                transient.update {
                    it.copy(
                        inspecting = false,
                        mediaInfo = info,
                        selectedSubtitleCode = null,
                        urlError = null,
                    )
                }
                showToast("ویدیو اسکن شد (${info.videoQualities.size} کیفیت آماده).", isError = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message ?: "خطا در دریافت اطلاعات ویدیو."
                transient.update {
                    it.copy(
                        inspecting = false,
                        urlError = msg,
                    )
                }
                showToast(msg, isError = true)
            }
        }
    }

    fun selectTab(tab: HudTab) {
        if (transient.value.activeTab == tab) return
        transient.update {
            it.copy(
                activeTab = tab,
                fxSweepKey = it.fxSweepKey + 1,
                glitchKey = it.glitchKey + 1,
            )
        }
    }

    fun toggleTheme() {
        triggerSweep(withGlitch = true)
        viewModelScope.launch {
            app.settingsStore.toggleDarkTheme()
        }
    }

    fun toggleFx() {
        viewModelScope.launch {
            val nextFx = app.settingsStore.toggleFxEnabled()
            if (nextFx) {
                triggerSweep(withGlitch = true)
            }
        }
    }

    fun toggleSettings() {
        transient.update { it.copy(settingsOpen = !it.settingsOpen) }
    }

    fun setContainer(container: VideoContainer) {
        viewModelScope.launch {
            app.settingsStore.setContainer(container)
        }
    }

    fun setEmbedThumbnail(enabled: Boolean) {
        viewModelScope.launch {
            app.settingsStore.setEmbedThumbnail(enabled)
        }
    }

    fun openSubtitleSheet(open: Boolean) {
        transient.update { it.copy(subtitleSheetOpen = open) }
    }

    fun selectSubtitle(code: String?) {
        transient.update { it.copy(selectedSubtitleCode = code) }
    }

    fun updateYtDlp() {
        viewModelScope.launch {
            val result = app.ytDlpEngine.updateYtDlp()
            result.fold(
                onSuccess = { msg -> showToast(msg, isError = false) },
                onFailure = { err -> showToast(err.message ?: "به‌روزرسانی ناموفق بود.", isError = true) },
            )
        }
    }

    fun enqueueVideo(option: VideoQualityOption) {
        val info = transient.value.mediaInfo ?: return
        val container = uiState.value.settings.selectedContainer
        val sub = transient.value.selectedSubtitleCode

        val spec = DownloadRequestSpec(
            url = info.canonicalUrl,
            videoId = info.videoId,
            title = info.title,
            thumbnailUrl = info.thumbnailUrl,
            kind = DownloadKind.VIDEO,
            qualityLabel = "${option.label} · ${container.label}",
            height = option.height,
            container = container,
            subtitleCode = sub,
        )
        app.queueRepository.enqueue(spec)
        val started = runCatching { DownloadService.start(app) }.isSuccess
        transient.update {
            it.copy(
                activeTab = HudTab.QUEUE,
                fxSweepKey = it.fxSweepKey + 1,
            )
        }
        if (started) {
            showToast("ویدیو ${option.label} به صف دانلود اضافه شد.", isError = false)
        } else {
            showToast("شروع سرویس دانلود توسط سیستم مسدود شد؛ مصرف باتری برنامه را بررسی کنید.", isError = true)
        }
    }

    fun enqueueAudio(preset: AudioPreset) {
        val info = transient.value.mediaInfo ?: return
        val embed = uiState.value.settings.embedThumbnail

        val spec = DownloadRequestSpec(
            url = info.canonicalUrl,
            videoId = info.videoId,
            title = info.title,
            thumbnailUrl = info.thumbnailUrl,
            kind = DownloadKind.AUDIO,
            qualityLabel = preset.label,
            audioPresetId = preset.id,
            embedThumbnail = embed,
        )
        app.queueRepository.enqueue(spec)
        val started = runCatching { DownloadService.start(app) }.isSuccess
        transient.update {
            it.copy(
                activeTab = HudTab.QUEUE,
                fxSweepKey = it.fxSweepKey + 1,
            )
        }
        if (started) {
            showToast("${preset.label} به صف دانلود اضافه شد.", isError = false)
        } else {
            showToast("شروع سرویس دانلود توسط سیستم مسدود شد؛ مصرف باتری برنامه را بررسی کنید.", isError = true)
        }
    }

    fun cancelJob(jobId: String) {
        DownloadService.cancel(app, jobId)
    }

    fun retryJob(jobId: String) {
        if (app.queueRepository.requeue(jobId) != null) {
            val started = runCatching { DownloadService.start(app) }.isSuccess
            if (started) {
                showToast("دانلود مجدداً در صف قرار گرفت.", isError = false)
            } else {
                showToast("شروع مجدد سرویس دانلود ناموفق بود.", isError = true)
            }
        }
    }

    fun removeJob(jobId: String) {
        app.queueRepository.removeJob(jobId)
    }

    fun clearFinished() {
        app.queueRepository.clearFinished()
        showToast("موارد پایان‌یافته پاکسازی شدند.", isError = false)
    }

    fun buildOpenIntent(job: DownloadJob): Intent? {
        val uri = job.outputUriString ?: return null
        return app.mediaExporter.buildOpenIntent(uri, job.mimeType)
    }

    fun buildShareIntent(job: DownloadJob): Intent? {
        val uri = job.outputUriString ?: return null
        return app.mediaExporter.buildShareIntent(uri, job.mimeType, job.spec.title)
    }

    fun showToast(text: String, isError: Boolean) {
        transient.update {
            it.copy(toast = ToastMessage(id = System.nanoTime(), text = text, isError = isError))
        }
    }

    fun dismissToast() {
        transient.update { it.copy(toast = null) }
    }

    private fun triggerSweep(withGlitch: Boolean) {
        transient.update {
            it.copy(
                fxSweepKey = it.fxSweepKey + 1,
                glitchKey = if (withGlitch) it.glitchKey + 1 else it.glitchKey,
            )
        }
    }
}
