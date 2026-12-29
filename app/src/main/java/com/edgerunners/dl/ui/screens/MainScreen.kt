package com.edgerunners.dl.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.edgerunners.dl.data.FormatParser
import com.edgerunners.dl.domain.AudioPreset
import com.edgerunners.dl.domain.DownloadJob
import com.edgerunners.dl.domain.HudTab
import com.edgerunners.dl.domain.JobStatus
import com.edgerunners.dl.domain.MediaInfo
import com.edgerunners.dl.domain.VideoContainer
import com.edgerunners.dl.domain.VideoQualityOption
import com.edgerunners.dl.ui.MainUiState
import com.edgerunners.dl.ui.components.ChamferSurface
import com.edgerunners.dl.ui.components.CyberAmbientBackdrop
import com.edgerunners.dl.ui.components.CyberButton
import com.edgerunners.dl.ui.components.CyberButtonVariant
import com.edgerunners.dl.ui.components.CyberChip
import com.edgerunners.dl.ui.components.CyberIconButton
import com.edgerunners.dl.ui.components.GlitchBrandTitle
import com.edgerunners.dl.ui.components.HazardStripe
import com.edgerunners.dl.ui.components.HudToastOverlay
import com.edgerunners.dl.ui.components.LtrMonoText
import com.edgerunners.dl.ui.components.LtrScope
import com.edgerunners.dl.ui.components.SandevistanSweepOverlay
import com.edgerunners.dl.ui.components.SubtitlePickerSheet
import com.edgerunners.dl.ui.components.VuProgressMeter
import com.edgerunners.dl.ui.theme.ChamferShape
import com.edgerunners.dl.ui.theme.CyberChamfer
import com.edgerunners.dl.ui.theme.CyberMotion
import com.edgerunners.dl.ui.theme.CyberSpace
import com.edgerunners.dl.ui.theme.CyberTheme
import com.edgerunners.dl.ui.theme.CyberType
import java.util.Locale

@Composable
fun MainScreen(
    state: MainUiState,
    onUrlChanged: (String) -> Unit,
    onInspect: () -> Unit,
    onPasteAndInspect: (String?) -> Unit,
    onSelectTab: (HudTab) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleFx: () -> Unit,
    onToggleSettings: () -> Unit,
    onSelectContainer: (VideoContainer) -> Unit,
    onToggleEmbedThumbnail: (Boolean) -> Unit,
    onOpenSubtitleSheet: (Boolean) -> Unit,
    onSelectSubtitle: (String?) -> Unit,
    onUpdateYtDlp: () -> Unit,
    onDownloadVideo: (VideoQualityOption) -> Unit,
    onDownloadAudio: (AudioPreset) -> Unit,
    onCancelJob: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onRemoveJob: (String) -> Unit,
    onClearFinished: () -> Unit,
    onOpenJob: (DownloadJob) -> Unit,
    onShareJob: (DownloadJob) -> Unit,
    onDismissToast: () -> Unit,
) {
    val colors = CyberTheme.colors
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. GPU ambient backdrop (drifting grid + vignette + scanlines)
        CyberAmbientBackdrop()

        // 2. Main vertical shell
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            HazardStripe()

            // Tactical HUD header
            HudHeader(
                state = state,
                onToggleFx = onToggleFx,
                onToggleSettings = onToggleSettings,
                onToggleTheme = onToggleTheme,
            )

            // Collapsible Settings Drawer
            AnimatedVisibility(
                visible = state.settingsOpen,
                enter = expandVertically(tween(CyberMotion.DUR_MED)) + fadeIn(tween(CyberMotion.DUR_FAST)),
                exit = shrinkVertically(tween(CyberMotion.DUR_MED)) + fadeOut(tween(CyberMotion.DUR_FAST)),
            ) {
                SettingsDrawer(
                    state = state,
                    onUpdateYtDlp = onUpdateYtDlp,
                )
            }

            // URL Input & Scan Bar
            UrlScanBar(
                value = state.urlInput,
                error = state.urlError,
                inspecting = state.inspecting,
                onValueChange = onUrlChanged,
                onPaste = { onPasteAndInspect(runCatching { clipboard.getText()?.text }.getOrNull()) },
                onSubmit = {
                    focusManager.clearFocus()
                    onInspect()
                },
            )

            // Numbered Tactical Tab Navigation (01 / 02 / 03)
            HudTabBar(
                activeTab = state.activeTab,
                queueCount = state.activeQueueCount,
                onSelect = onSelectTab,
            )

            // Main scrollable body with animated tab swaps
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = state.activeTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val enter = slideInHorizontally(tween(CyberMotion.DUR_MED)) { w ->
                            if (forward) -w / 6 else w / 6
                        } + fadeIn(tween(CyberMotion.DUR_FAST))
                        val exit = slideOutHorizontally(tween(CyberMotion.DUR_FAST)) { w ->
                            if (forward) w / 6 else -w / 6
                        } + fadeOut(tween(CyberMotion.DUR_FAST))
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    label = "hud_tab_content",
                ) { tab ->
                    when (tab) {
                        HudTab.VIDEO -> VideoTabContent(
                            state = state,
                            onPaste = { onPasteAndInspect(runCatching { clipboard.getText()?.text }.getOrNull()) },
                            onSelectContainer = onSelectContainer,
                            onOpenSubtitles = { onOpenSubtitleSheet(true) },
                            onDownloadVideo = onDownloadVideo,
                        )

                        HudTab.AUDIO -> AudioTabContent(
                            state = state,
                            onPaste = { onPasteAndInspect(runCatching { clipboard.getText()?.text }.getOrNull()) },
                            onToggleEmbedThumbnail = onToggleEmbedThumbnail,
                            onDownloadAudio = onDownloadAudio,
                        )

                        HudTab.QUEUE -> QueueTabContent(
                            jobs = state.jobs,
                            onCancel = onCancelJob,
                            onRetry = onRetryJob,
                            onRemove = onRemoveJob,
                            onClearFinished = onClearFinished,
                            onOpen = onOpenJob,
                            onShare = onShareJob,
                        )
                    }
                }
            }

            // Purposeful Bottom Telemetry Footer
            HudFooter(modeTag = colors.modeTag)
        }

        // 3. Sandevistan kinetic sweep overlay
        SandevistanSweepOverlay(triggerKey = state.fxSweepKey)

        // 4. Floating toast with GPU drain bar
        HudToastOverlay(
            message = state.toast?.text,
            isError = state.toast?.isError ?: false,
            toastId = state.toast?.id ?: 0L,
            onDismiss = onDismissToast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = CyberSpace.lg, vertical = 48.dp),
        )
    }

    if (state.subtitleSheetOpen && state.mediaInfo != null) {
        SubtitlePickerSheet(
            subtitles = state.mediaInfo.subtitles,
            selectedCode = state.selectedSubtitleCode,
            onSelect = onSelectSubtitle,
            onDismiss = { onOpenSubtitleSheet(false) },
        )
    }
}

@Composable
private fun HudHeader(
    state: MainUiState,
    onToggleFx: () -> Unit,
    onToggleSettings: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val colors = CyberTheme.colors
    val engine = state.engineStatus
    val (statusLabel, statusColor) = when {
        engine.initializing -> "INIT..." to colors.hazard
        engine.initialized && engine.ffmpegAvailable -> "ENGINE OK" to colors.success
        engine.initialized -> "NO FFMPEG" to colors.hazard
        engine.errorMessage != null -> "ERR LINK" to colors.danger
        else -> "STANDBY" to colors.headerMuted
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.headerBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CyberSpace.lg, vertical = CyberSpace.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CyberSpace.md),
        ) {
            // Chamfered hazard brand badge
            val logoShape = remember { ChamferShape(cut = CyberChamfer.sm) }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(logoShape)
                    .background(colors.hazard, logoShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    tint = colors.onHazard,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                ) {
                    LtrMonoText(text = "SYS // NC-DL", color = colors.headerMuted)
                    LtrMonoText(text = statusLabel, color = statusColor)
                }
                GlitchBrandTitle(
                    text = "EDGERUNNERS DL",
                    triggerKey = state.glitchKey,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(CyberSpace.xs)) {
                CyberIconButton(
                    contentDescription = if (state.settings.fxEnabled) "خاموش کردن انیمیشن" else "روشن کردن انیمیشن",
                    onClick = onToggleFx,
                    active = state.settings.fxEnabled,
                ) { tint ->
                    LtrMonoText(text = "FX", color = tint, style = CyberType.monoValue)
                }
                CyberIconButton(
                    contentDescription = "تنظیمات موتور",
                    onClick = onToggleSettings,
                    active = state.settingsOpen,
                ) { tint ->
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                CyberIconButton(
                    contentDescription = if (state.settings.isDarkTheme) "تم روشن Corp Light" else "تم تیره Night City",
                    onClick = onToggleTheme,
                    active = false,
                ) { tint ->
                    Icon(
                        imageVector = if (state.settings.isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        // Signature bottom header accent rule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (colors.isDark) colors.headerBorder else colors.hazard),
        )
    }
}

@Composable
private fun SettingsDrawer(
    state: MainUiState,
    onUpdateYtDlp: () -> Unit,
) {
    val colors = CyberTheme.colors
    val engine = state.engineStatus
    ChamferSurface(
        containerColor = colors.panelElevated,
        borderColor = colors.lineStrong,
        cut = CyberChamfer.sm,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CyberSpace.lg, vertical = CyberSpace.sm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CyberSpace.md),
            verticalArrangement = Arrangement.spacedBy(CyberSpace.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm)) {
                    LtrMonoText(text = "CFG-01", color = colors.accent)
                    Text(
                        text = "وضعیت موتور داخلی",
                        color = colors.textStrong,
                        style = CyberType.label,
                    )
                }
                CyberChip(
                    text = if (engine.ffmpegAvailable) "FF-OK" else "FF-OFF",
                    containerColor = if (engine.ffmpegAvailable) colors.successSoft else colors.hazardSoft,
                    contentColor = if (engine.ffmpegAvailable) colors.success else if (colors.isDark) colors.hazard else colors.headerBg,
                    borderColor = if (engine.ffmpegAvailable) colors.success else colors.lineStrong,
                )
            }

            Text(
                text = "نسخه yt-dlp: ${engine.ytdlpVersion ?: "نامشخص"} | مسیر ذخیره: Downloads/EdgerunnersDL",
                color = colors.muted,
                style = CyberType.bodySmall,
            )

            if (engine.errorMessage != null) {
                Text(
                    text = engine.errorMessage,
                    color = colors.danger,
                    style = CyberType.bodySmall,
                )
            }

            CyberButton(
                label = if (engine.updating) "در حال به‌روزرسانی..." else "به‌روزرسانی yt-dlp",
                onClick = onUpdateYtDlp,
                variant = CyberButtonVariant.SECONDARY,
                loading = engine.updating,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { tint ->
                    Icon(Icons.Outlined.Sync, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                },
            )
        }
    }
}

@Composable
private fun UrlScanBar(
    value: String,
    error: String?,
    inspecting: Boolean,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = CyberTheme.colors
    val inputShape = remember { ChamferShape(cut = CyberChamfer.sm) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CyberSpace.lg, vertical = CyberSpace.md),
        verticalArrangement = Arrangement.spacedBy(CyberSpace.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = CyberSpace.minTouch)
                    .clip(inputShape)
                    .background(colors.panelElevated, inputShape)
                    .border(
                        width = if (error != null) CyberSpace.strokeStrong else CyberSpace.strokeHairline,
                        color = if (error != null) colors.danger else colors.lineStrong,
                        shape = inputShape,
                    )
                    .padding(horizontal = CyberSpace.md),
                contentAlignment = Alignment.CenterStart,
            ) {
                LtrScope {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = CyberType.monoValue.copy(color = colors.textStrong),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (value.isEmpty()) {
                                    Text(
                                        text = "https://youtube.com/watch?v=...",
                                        style = CyberType.monoValue,
                                        color = colors.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
            }

            CyberIconButton(
                contentDescription = "جای‌گذاری لینک از کلیپ‌بورد",
                onClick = onPaste,
                onHeader = false,
            ) { tint ->
                Icon(
                    imageVector = Icons.Outlined.ContentPaste,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }

            CyberButton(
                label = "اسکن",
                onClick = onSubmit,
                loading = inspecting,
                variant = CyberButtonVariant.HAZARD,
            )
        }

        if (error != null) {
            Text(
                text = error,
                color = colors.danger,
                style = CyberType.bodySmall,
                modifier = Modifier.padding(horizontal = CyberSpace.xs),
            )
        }
    }
}

@Composable
private fun HudTabBar(
    activeTab: HudTab,
    queueCount: Int,
    onSelect: (HudTab) -> Unit,
) {
    val colors = CyberTheme.colors
    val tabShape = remember { ChamferShape(cut = CyberChamfer.sm) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CyberSpace.lg)
            .padding(bottom = CyberSpace.md),
        horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
    ) {
        HudTab.entries.forEach { tab ->
            val isSelected = tab == activeTab
            val bg = if (isSelected) colors.activeControlBg else colors.panel
            val fg = if (isSelected) colors.activeControlInk else colors.text
            val idxColor = if (isSelected) colors.activeControlInk else colors.accent
            val border = if (isSelected) colors.activeControlBg else colors.line

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = CyberSpace.minTouch)
                    .clip(tabShape)
                    .background(bg, tabShape)
                    .border(CyberSpace.strokeHairline, border, tabShape)
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics {
                        selected = isSelected
                        contentDescription = tab.label
                    }
                    .padding(horizontal = CyberSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                LtrMonoText(text = tab.indexCode, color = idxColor)
                Spacer(Modifier.width(CyberSpace.xs))
                Text(
                    text = tab.label,
                    color = fg,
                    style = CyberType.label,
                    maxLines = 1,
                    softWrap = false,
                )
                if (tab == HudTab.QUEUE && queueCount > 0) {
                    Spacer(Modifier.width(CyberSpace.xs))
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isSelected) colors.danger else colors.hazard,
                                shape = ChamferShape(cut = 3.dp),
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        LtrMonoText(
                            text = queueCount.toString(),
                            color = if (isSelected) colors.headerInk else colors.onHazard,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoTabContent(
    state: MainUiState,
    onPaste: () -> Unit,
    onSelectContainer: (VideoContainer) -> Unit,
    onOpenSubtitles: () -> Unit,
    onDownloadVideo: (VideoQualityOption) -> Unit,
) {
    val colors = CyberTheme.colors
    val info = state.mediaInfo

    when {
        state.inspecting -> LoadingStateCard()
        info == null -> EmptyTargetCard(onPaste = onPaste)
        else -> {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = CyberSpace.lg,
                    end = CyberSpace.lg,
                    bottom = CyberSpace.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(CyberSpace.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "hero") {
                    MediaHeroCard(info = info)
                }

                item(key = "video-controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(CyberSpace.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Container segmented picker
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(CyberSpace.xs),
                            ) {
                                VideoContainer.entries.forEach { container ->
                                    val selected = container == state.settings.selectedContainer
                                    val shape = remember { ChamferShape(cut = CyberChamfer.xs) }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = CyberSpace.minTouch)
                                            .clip(shape)
                                            .background(if (selected) colors.activeControlBg else colors.panel, shape)
                                            .border(
                                                CyberSpace.strokeHairline,
                                                if (selected) colors.activeControlBg else colors.line,
                                                shape,
                                            )
                                            .clickable(role = Role.RadioButton) { onSelectContainer(container) }
                                            .semantics { this.selected = selected },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        LtrMonoText(
                                            text = container.label,
                                            color = if (selected) colors.activeControlInk else colors.text,
                                            style = CyberType.monoValue,
                                        )
                                    }
                                }
                            }

                            // Accessible subtitle modal button
                            val hasSubtitles = info.subtitles.isNotEmpty()
                            val subActive = state.selectedSubtitleCode != null
                            val subShape = remember { ChamferShape(cut = CyberChamfer.xs) }
                            Row(
                                modifier = Modifier
                                    .heightIn(min = CyberSpace.minTouch)
                                    .alpha(if (hasSubtitles) 1f else 0.45f)
                                    .clip(subShape)
                                    .background(if (subActive) colors.accentSoft else colors.panel, subShape)
                                    .border(
                                        CyberSpace.strokeHairline,
                                        if (subActive) colors.accent else colors.lineStrong,
                                        subShape,
                                    )
                                    .clickable(enabled = hasSubtitles, onClick = onOpenSubtitles)
                                    .semantics {
                                        contentDescription = if (hasSubtitles) "انتخاب زیرنویس" else "زیرنویس موجود نیست"
                                    }
                                    .padding(horizontal = CyberSpace.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CyberSpace.xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Subtitles,
                                    contentDescription = null,
                                    tint = if (subActive) colors.accent else colors.text,
                                    modifier = Modifier.size(18.dp),
                                )
                                LtrMonoText(
                                    text = state.selectedSubtitleCode?.uppercase(Locale.US) ?: "SUB",
                                    color = if (subActive) colors.accent else colors.text,
                                    style = CyberType.monoValue,
                                )
                            }
                        }

                        ChamferSurface(
                            containerColor = colors.accentSoft,
                            borderColor = colors.accent.copy(alpha = 0.5f),
                            cut = CyberChamfer.xs,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CyberSpace.md, vertical = CyberSpace.sm),
                                horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LtrMonoText(
                                    text = if (state.settings.selectedContainer == VideoContainer.MP4) "WMP-SAFE" else "RAW-MUX",
                                    color = colors.accent,
                                )
                                Text(
                                    text = state.settings.selectedContainer.hint,
                                    color = colors.text,
                                    style = CyberType.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (info.videoQualities.isEmpty()) {
                    item(key = "no-video-formats") {
                        ChamferSurface(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "فرمت ویدیویی سازگار برای این لینک یافت نشد.",
                                color = colors.muted,
                                style = CyberType.body,
                                modifier = Modifier.padding(CyberSpace.lg),
                            )
                        }
                    }
                } else {
                    items(items = info.videoQualities, key = { it.id }) { option ->
                        VideoQualityRow(
                            option = option,
                            onDownload = { onDownloadVideo(option) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioTabContent(
    state: MainUiState,
    onPaste: () -> Unit,
    onToggleEmbedThumbnail: (Boolean) -> Unit,
    onDownloadAudio: (AudioPreset) -> Unit,
) {
    val colors = CyberTheme.colors
    val info = state.mediaInfo

    when {
        state.inspecting -> LoadingStateCard()
        info == null -> EmptyTargetCard(onPaste = onPaste)
        else -> {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = CyberSpace.lg,
                    end = CyberSpace.lg,
                    bottom = CyberSpace.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(CyberSpace.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "audio-hero") {
                    MediaHeroCard(info = info)
                }

                item(key = "cover-toggle") {
                    ChamferSurface(
                        containerColor = colors.panel,
                        borderColor = colors.line,
                        cut = CyberChamfer.sm,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = CyberSpace.minTouch)
                                .clickable { onToggleEmbedThumbnail(!state.settings.embedThumbnail) }
                                .padding(horizontal = CyberSpace.md, vertical = CyberSpace.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "درج کاور ویدیو روی فایل صوتی",
                                    color = colors.textStrong,
                                    style = CyberType.label,
                                )
                                Text(
                                    text = "تگ متادیتا و تصویر بندانگشتی ذخیره می‌شود.",
                                    color = colors.muted,
                                    style = CyberType.bodySmall,
                                )
                            }
                            Switch(
                                checked = state.settings.embedThumbnail,
                                onCheckedChange = onToggleEmbedThumbnail,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onHazard,
                                    checkedTrackColor = colors.hazard,
                                    uncheckedThumbColor = colors.muted,
                                    uncheckedTrackColor = colors.panelElevated,
                                ),
                            )
                        }
                    }
                }

                items(items = AudioPreset.ALL, key = { it.id }) { preset ->
                    val available = !preset.requiresFfmpeg || info.ffmpegReady
                    val estBytes = FormatParser.estimateAudioBytes(preset.abrKbps, info.durationSeconds)
                    ChamferSurface(
                        containerColor = colors.panel,
                        borderColor = colors.line,
                        cut = CyberChamfer.sm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CyberSpace.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CyberSpace.md),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(colors.accentSoft, ChamferShape(cut = CyberChamfer.xs)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AudioFile,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                LtrMonoText(
                                    text = preset.label,
                                    color = colors.textStrong,
                                    style = CyberType.monoValue,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = preset.badge,
                                        color = colors.muted,
                                        style = CyberType.bodySmall,
                                    )
                                    LtrMonoText(
                                        text = FormatParser.formatBytes(estBytes),
                                        color = colors.accent,
                                    )
                                }
                            }

                            CyberButton(
                                label = "دانلود",
                                onClick = { onDownloadAudio(preset) },
                                enabled = available,
                                variant = CyberButtonVariant.PRIMARY,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueTabContent(
    jobs: List<DownloadJob>,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearFinished: () -> Unit,
    onOpen: (DownloadJob) -> Unit,
    onShare: (DownloadJob) -> Unit,
) {
    val colors = CyberTheme.colors
    val hasFinished = jobs.any {
        it.status == JobStatus.COMPLETED || it.status == JobStatus.FAILED || it.status == JobStatus.CANCELLED
    }

    if (jobs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(CyberSpace.lg),
            contentAlignment = Alignment.Center,
        ) {
            ChamferSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CyberSpace.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                ) {
                    LtrMonoText(text = "QUEUE EMPTY", color = colors.accent)
                    Text(
                        text = "صف دانلود خالی است",
                        color = colors.textStrong,
                        style = CyberType.sectionTitle,
                    )
                    Text(
                        text = "از تب ویدیو یا صوت یک کیفیت را انتخاب کنید تا دانلود در پس‌زمینه آغاز شود.",
                        color = colors.muted,
                        style = CyberType.bodySmall,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = CyberSpace.lg,
            end = CyberSpace.lg,
            bottom = CyberSpace.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(CyberSpace.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "queue-toolbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${jobs.size} مورد در صف",
                    color = colors.muted,
                    style = CyberType.label,
                )
                if (hasFinished) {
                    CyberButton(
                        label = "پاکسازی تاریخچه",
                        onClick = onClearFinished,
                        variant = CyberButtonVariant.DANGER,
                    )
                }
            }
        }

        items(items = jobs, key = { it.id }) { job ->
            QueueJobCard(
                job = job,
                onCancel = { onCancel(job.id) },
                onRetry = { onRetry(job.id) },
                onRemove = { onRemove(job.id) },
                onOpen = { onOpen(job) },
                onShare = { onShare(job) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun QueueJobCard(
    job: DownloadJob,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CyberTheme.colors
    val (badgeText, badgeBg, badgeInk) = when (job.status) {
        JobStatus.QUEUED -> Triple("QUEUED", colors.panelElevated, colors.muted)
        JobStatus.RUNNING -> Triple("ACTIVE", colors.accentSoft, colors.accent)
        JobStatus.MERGING -> Triple("FF-MUX", colors.hazardSoft, if (colors.isDark) colors.hazard else colors.headerBg)
        JobStatus.COMPLETED -> Triple("DONE", colors.successSoft, colors.success)
        JobStatus.FAILED -> Triple("FAIL", colors.dangerSoft, colors.danger)
        JobStatus.CANCELLED -> Triple("STOP", colors.panelElevated, colors.muted)
    }

    val isRunning = job.status == JobStatus.RUNNING || job.status == JobStatus.MERGING || job.status == JobStatus.QUEUED

    ChamferSurface(
        containerColor = colors.panel,
        borderColor = if (job.status == JobStatus.FAILED) colors.danger else colors.line,
        cut = CyberChamfer.md,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CyberSpace.md),
            verticalArrangement = Arrangement.spacedBy(CyberSpace.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = job.spec.title,
                        color = colors.textStrong,
                        style = CyberType.body.copy(
                            fontWeight = FontWeight.Bold,
                            textDirection = TextDirection.ContentOrLtr,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LtrMonoText(
                        text = job.spec.qualityLabel,
                        color = colors.muted,
                    )
                }
                Spacer(Modifier.width(CyberSpace.sm))
                CyberChip(
                    text = badgeText,
                    containerColor = badgeBg,
                    contentColor = badgeInk,
                    borderColor = badgeInk.copy(alpha = 0.45f),
                )
            }

            VuProgressMeter(
                progressPercent = job.progressPercent,
                active = job.status != JobStatus.CANCELLED && job.status != JobStatus.FAILED,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = job.errorMessage ?: job.statusLine,
                    color = if (job.status == JobStatus.FAILED) colors.danger else colors.muted,
                    style = CyberType.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(CyberSpace.sm))
                val telemetry = buildString {
                    append("${job.progressPercent.toInt()}%")
                    if (job.speedText.isNotBlank()) append(" | ${job.speedText}")
                    if (job.etaText.isNotBlank()) append(" | ${job.etaText}")
                }
                LtrMonoText(text = telemetry, color = colors.accent, style = CyberType.monoValue)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
            ) {
                when (job.status) {
                    JobStatus.COMPLETED -> {
                        CyberButton(
                            label = "باز کردن",
                            onClick = onOpen,
                            variant = CyberButtonVariant.HAZARD,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { tint ->
                                Icon(Icons.Outlined.OpenInNew, null, tint = tint, modifier = Modifier.size(16.dp))
                            },
                        )
                        CyberButton(
                            label = "اشتراک",
                            onClick = onShare,
                            variant = CyberButtonVariant.SECONDARY,
                            leadingIcon = { tint ->
                                Icon(Icons.Outlined.Share, null, tint = tint, modifier = Modifier.size(16.dp))
                            },
                        )
                    }

                    JobStatus.FAILED, JobStatus.CANCELLED -> {
                        CyberButton(
                            label = "تلاش مجدد",
                            onClick = onRetry,
                            variant = CyberButtonVariant.PRIMARY,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { tint ->
                                Icon(Icons.Outlined.Refresh, null, tint = tint, modifier = Modifier.size(16.dp))
                            },
                        )
                        CyberIconButton(
                            contentDescription = "حذف از صف",
                            onClick = onRemove,
                            onHeader = false,
                        ) { tint ->
                            Icon(Icons.Outlined.DeleteOutline, null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                    }

                    else -> if (isRunning) {
                        CyberButton(
                            label = "لغو دانلود",
                            onClick = onCancel,
                            variant = CyberButtonVariant.DANGER,
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { tint ->
                                Icon(Icons.Outlined.Close, null, tint = tint, modifier = Modifier.size(16.dp))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaHeroCard(info: MediaInfo) {
    val colors = CyberTheme.colors
    val thumbShape = remember { ChamferShape(cut = CyberChamfer.sm) }

    ChamferSurface(
        containerColor = colors.panel,
        borderColor = colors.lineStrong,
        cut = CyberChamfer.md,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .heightIn(max = 210.dp)
                    .background(colors.headerBg),
            ) {
                if (!info.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = info.thumbnailUrl,
                        contentDescription = info.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(CyberSpace.sm)
                        .clip(thumbShape)
                        .background(colors.headerBg.copy(alpha = 0.88f), thumbShape)
                        .border(CyberSpace.strokeHairline, colors.hazard, thumbShape)
                        .padding(horizontal = CyberSpace.sm, vertical = 3.dp),
                ) {
                    LtrMonoText(
                        text = FormatParser.formatDuration(info.durationSeconds),
                        color = colors.hazard,
                        style = CyberType.monoValue,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CyberSpace.md),
                verticalArrangement = Arrangement.spacedBy(CyberSpace.sm),
            ) {
                Text(
                    text = info.title,
                    color = colors.textStrong,
                    style = CyberType.displayHero.copy(textDirection = TextDirection.ContentOrLtr),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = info.channel,
                        color = colors.muted,
                        style = CyberType.bodySmall.copy(textDirection = TextDirection.ContentOrLtr),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(CyberSpace.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(CyberSpace.xs)) {
                        CyberChip(
                            text = if (info.ffmpegReady) "FF-OK" else "PROG-ONLY",
                            containerColor = if (info.ffmpegReady) colors.successSoft else colors.hazardSoft,
                            contentColor = if (info.ffmpegReady) colors.success else if (colors.isDark) colors.hazard else colors.headerBg,
                        )
                        CyberChip(
                            text = "NON-DRM",
                            containerColor = colors.panelElevated,
                            contentColor = colors.muted,
                            borderColor = colors.line,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoQualityRow(
    option: VideoQualityOption,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CyberTheme.colors
    val isHighTier = option.height >= 1080
    ChamferSurface(
        containerColor = colors.panel,
        borderColor = if (option.isHdr) colors.hazard else colors.line,
        cut = CyberChamfer.sm,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CyberSpace.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CyberSpace.md),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CyberSpace.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                ) {
                    LtrMonoText(
                        text = option.label,
                        color = if (isHighTier) colors.accent else colors.textStrong,
                        style = CyberType.monoLarge,
                    )
                    Text(
                        text = option.tier,
                        color = colors.muted,
                        style = CyberType.label,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CyberSpace.xs),
                    verticalArrangement = Arrangement.spacedBy(CyberSpace.xs),
                ) {
                    if (option.codec.isNotBlank()) {
                        CyberChip(
                            text = option.codec,
                            containerColor = colors.panelElevated,
                            contentColor = colors.text,
                            borderColor = colors.line,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                    if (option.fps >= 50) {
                        CyberChip(
                            text = "${option.fps} FPS",
                            containerColor = colors.accentSoft,
                            contentColor = colors.accent,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                    if (option.isHdr) {
                        CyberChip(
                            text = "HDR",
                            containerColor = colors.hazard,
                            contentColor = colors.onHazard,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                    LtrMonoText(
                        text = FormatParser.formatBytes(option.estimatedBytes),
                        color = colors.muted,
                        style = CyberType.monoValue,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }

            CyberButton(
                label = "دانلود",
                onClick = onDownload,
                variant = if (isHighTier) CyberButtonVariant.HAZARD else CyberButtonVariant.PRIMARY,
            )
        }
    }
}

@Composable
private fun LoadingStateCard() {
    val colors = CyberTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(CyberSpace.lg),
        contentAlignment = Alignment.Center,
    ) {
        ChamferSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CyberSpace.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CyberSpace.md),
            ) {
                CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(36.dp),
                )
                LtrMonoText(text = "SCANNING STREAM MATRIX...", color = colors.accent)
                Text(
                    text = "در حال دریافت لیست کیفیت‌ها، زیرنویس و متادیتا از YouTube",
                    color = colors.muted,
                    style = CyberType.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun EmptyTargetCard(onPaste: () -> Unit) {
    val colors = CyberTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(CyberSpace.lg),
        contentAlignment = Alignment.Center,
    ) {
        ChamferSurface(
            borderColor = colors.lineStrong,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CyberSpace.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CyberSpace.md),
            ) {
                LtrMonoText(text = "NO TARGET LOCKED", color = colors.accent)
                Text(
                    text = "لینک YouTube آماده اسکن نیست",
                    color = colors.textStrong,
                    style = CyberType.sectionTitle,
                )
                Text(
                    text = "یک لینک را از اپ YouTube به edgerunners DL به اشتراک بگذارید یا از کلیپ‌بورد جای‌گذاری کنید.",
                    color = colors.muted,
                    style = CyberType.bodySmall,
                )
                Spacer(Modifier.height(CyberSpace.xs))
                CyberButton(
                    label = "جای‌گذاری و اسکن",
                    onClick = onPaste,
                    variant = CyberButtonVariant.HAZARD,
                    leadingIcon = { tint ->
                        Icon(Icons.Outlined.ContentPaste, null, tint = tint, modifier = Modifier.size(18.dp))
                    },
                )
            }
        }
    }
}

@Composable
private fun HudFooter(modeTag: String) {
    val colors = CyberTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.headerBg)
            .padding(horizontal = CyberSpace.lg, vertical = CyberSpace.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LtrMonoText(text = "NON-DRM ONLY", color = colors.headerMuted)
                LtrMonoText(text = "//", color = colors.hazard)
                LtrMonoText(text = modeTag, color = colors.headerInk)
                LtrMonoText(text = "//", color = colors.hazard)
                LtrMonoText(text = "ON-DEVICE", color = colors.headerMuted)
            }
        }
    }
}
