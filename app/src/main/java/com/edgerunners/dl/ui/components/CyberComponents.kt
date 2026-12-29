package com.edgerunners.dl.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.edgerunners.dl.domain.SubtitleOption
import java.util.Locale
import com.edgerunners.dl.ui.theme.ChamferShape
import com.edgerunners.dl.ui.theme.CyberChamfer
import com.edgerunners.dl.ui.theme.CyberMotion
import com.edgerunners.dl.ui.theme.CyberSpace
import com.edgerunners.dl.ui.theme.CyberTheme
import com.edgerunners.dl.ui.theme.CyberType

enum class CyberButtonVariant {
    HAZARD,
    PRIMARY,
    SECONDARY,
    DANGER,
}

@Composable
fun LtrScope(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

@Composable
fun LtrMonoText(
    text: String,
    color: Color,
    style: TextStyle = CyberType.monoCode,
    modifier: Modifier = Modifier,
) {
    LtrScope {
        Text(
            text = text,
            color = color,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
    }
}

/**
 * Chamfered container with full hairline border (never one-sided accent bars).
 */
@Composable
fun ChamferSurface(
    modifier: Modifier = Modifier,
    containerColor: Color = CyberTheme.colors.panel,
    borderColor: Color = CyberTheme.colors.line,
    cut: Dp = CyberChamfer.md,
    borderWidth: Dp = CyberSpace.strokeHairline,
    content: @Composable () -> Unit,
) {
    val shape = remember(cut) { ChamferShape(cut = cut) }
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor, shape)
            .border(width = borderWidth, color = borderColor, shape = shape),
    ) {
        content()
    }
}

/**
 * Single-line chamfered status/codec chip.
 */
@Composable
fun CyberChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color = containerColor,
    modifier: Modifier = Modifier,
) {
    val shape = remember { ChamferShape(cut = CyberChamfer.xs) }
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor, shape)
            .border(CyberSpace.strokeHairline, borderColor, shape)
            .padding(horizontal = CyberSpace.sm, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        LtrMonoText(text = text, color = contentColor, style = CyberType.monoCode)
    }
}

/**
 * Tactical chamfered button supporting the full 8-state interaction contract:
 * Default, Pressed (spring scale), Focus (double ring), Selected, Disabled (0.5 alpha),
 * Loading (full opacity + spinner), Error (danger variant).
 */
@Composable
fun CyberButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: CyberButtonVariant = CyberButtonVariant.HAZARD,
    enabled: Boolean = true,
    loading: Boolean = false,
    minHeight: Dp = CyberSpace.minTouch,
    leadingIcon: (@Composable (Color) -> Unit)? = null,
) {
    val colors = CyberTheme.colors
    val fxActive = CyberTheme.fxActive
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && fxActive) 0.96f else 1f,
        animationSpec = CyberMotion.snapSpringFloat,
        label = "cyber_btn_scale",
    )

    val (bg, fg, border) = when (variant) {
        CyberButtonVariant.HAZARD -> Triple(colors.hazard, colors.onHazard, if (colors.isDark) colors.hazard else colors.headerBg)
        CyberButtonVariant.PRIMARY -> Triple(colors.activeControlBg, colors.activeControlInk, colors.activeControlBg)
        CyberButtonVariant.SECONDARY -> Triple(Color.Transparent, colors.text, colors.lineStrong)
        CyberButtonVariant.DANGER -> Triple(colors.dangerSoft, colors.danger, colors.danger)
    }

    val shape = remember { ChamferShape(cut = CyberChamfer.btn) }
    val visualAlpha = if (!enabled && !loading) 0.5f else 1f

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = visualAlpha
            }
            .then(
                if (focused) {
                    Modifier.border(CyberSpace.strokeStrong, colors.focusRing, shape)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(bg, shape)
            .border(CyberSpace.strokeHairline, border, shape)
            .clickable(
                enabled = enabled && !loading,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = CyberSpace.lg, vertical = CyberSpace.sm),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = fg,
                    strokeWidth = 2.dp,
                )
            } else if (leadingIcon != null) {
                leadingIcon(fg)
            }
            Text(
                text = label,
                color = fg,
                style = CyberType.label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 48dp square chamfered header icon button.
 */
@Composable
fun CyberIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onHeader: Boolean = true,
    content: @Composable (Color) -> Unit,
) {
    val colors = CyberTheme.colors
    val fxActive = CyberTheme.fxActive
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && fxActive) 0.92f else 1f,
        animationSpec = CyberMotion.snapSpringFloat,
        label = "cyber_icon_btn_scale",
    )

    val shape = remember { ChamferShape(cut = CyberChamfer.sm) }
    val bg = when {
        active && onHeader -> colors.hazard
        active -> colors.activeControlBg
        onHeader -> colors.panelElevated.copy(alpha = 0.25f)
        else -> colors.panelElevated
    }
    val border = when {
        active -> colors.hazard
        onHeader -> colors.headerMuted.copy(alpha = 0.45f)
        else -> colors.line
    }
    val iconColor = when {
        active && onHeader -> colors.onHazard
        active -> colors.activeControlInk
        onHeader -> colors.headerInk
        else -> colors.text
    }

    Box(
        modifier = modifier
            .size(CyberSpace.minTouch)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg, shape)
            .border(CyberSpace.strokeHairline, border, shape)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                this.selected = active
            },
        contentAlignment = Alignment.Center,
    ) {
        content(iconColor)
    }
}

/**
 * 20-segment chamfered VU progress meter matching `edgerunners-cyberpunk-ui`.
 * Driven exclusively on GPU `graphicsLayer { scaleY; alpha }`.
 */
@Composable
fun VuProgressMeter(
    progressPercent: Float,
    modifier: Modifier = Modifier,
    segments: Int = 20,
    active: Boolean = true,
) {
    val colors = CyberTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progressPercent.coerceIn(0f, 100f),
        animationSpec = tween(durationMillis = CyberMotion.DUR_MED),
        label = "vu_progress",
    )
    val litCount = ((animatedProgress / 100f) * segments).toInt()
    val segShape = remember { ChamferShape(cut = 2.dp, cutTopRight = true, cutBottomLeft = false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .semantics {
                contentDescription = "پیشرفت ${progressPercent.toInt()} درصد"
            },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (i in 0 until segments) {
            val isLit = i < litCount && active
            val segColor = when {
                !isLit -> colors.line.copy(alpha = 0.65f)
                i >= 17 -> colors.danger
                i >= 13 -> colors.hazard
                else -> colors.accent
            }
            val heightRatio = 0.55f + (i.toFloat() / segments.toFloat()) * 0.45f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .graphicsLayer {
                        scaleY = if (isLit) heightRatio else 0.35f
                        alpha = if (isLit) 1f else 0.4f
                    }
                    .clip(segShape)
                    .background(segColor, segShape),
            )
        }
    }
}

/**
 * Floating chamfered toast notification with GPU-scaled drain bar.
 */
@Composable
fun HudToastOverlay(
    message: String?,
    isError: Boolean,
    toastId: Long,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CyberTheme.colors
    val drain = remember { Animatable(1f) }

    LaunchedEffect(toastId, message) {
        if (message == null) return@LaunchedEffect
        drain.snapTo(1f)
        drain.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = CyberMotion.DUR_TOAST.toInt(), easing = LinearEasing),
        )
        onDismiss()
    }

    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(CyberMotion.DUR_FAST)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(CyberMotion.DUR_FAST)),
        modifier = modifier,
    ) {
        val accent = if (isError) colors.danger else colors.accent
        ChamferSurface(
            containerColor = colors.headerBg,
            borderColor = accent,
            borderWidth = CyberSpace.strokeStrong,
            cut = CyberChamfer.sm,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDismiss)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CyberSpace.lg, vertical = CyberSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                ) {
                    LtrMonoText(
                        text = if (isError) "ERR" else "ACK",
                        color = accent,
                        style = CyberType.monoCode,
                    )
                    Text(
                        text = message.orEmpty(),
                        color = colors.headerInk,
                        style = CyberType.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .graphicsLayer {
                            scaleX = drain.value
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .background(accent),
                )
            }
        }
    }
}

/**
 * Custom accessible chamfered subtitle picker modal sheet (no bare native dropdowns).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitlePickerSheet(
    subtitles: List<SubtitleOption>,
    selectedCode: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CyberTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.text,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = CyberSpace.md, bottom = CyberSpace.sm)
                    .width(42.dp)
                    .height(4.dp)
                    .background(colors.lineStrong),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CyberSpace.lg)
                .padding(bottom = CyberSpace.xxl),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                modifier = Modifier.padding(bottom = CyberSpace.md),
            ) {
                LtrMonoText(text = "SUB-01", color = colors.accent)
                Text(
                    text = "انتخاب زیرنویس همراه ویدیو",
                    color = colors.textStrong,
                    style = CyberType.sectionTitle,
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(CyberSpace.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
            ) {
                item(key = "sub-none") {
                    SubtitleRow(
                        label = "بدون زیرنویس",
                        code = "OFF",
                        badge = null,
                        selected = selectedCode == null,
                        onClick = {
                            onSelect(null)
                            onDismiss()
                        },
                    )
                }
                items(items = subtitles, key = { it.code }) { sub ->
                    SubtitleRow(
                        label = sub.label,
                        code = sub.code.uppercase(Locale.US),
                        badge = if (sub.isAuto) "خودکار" else "اصلی",
                        selected = selectedCode == sub.code,
                        onClick = {
                            onSelect(sub.code)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SubtitleRow(
    label: String,
    code: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = CyberTheme.colors
    val shape = remember { ChamferShape(cut = CyberChamfer.sm) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CyberSpace.minTouch)
            .clip(shape)
            .background(if (selected) colors.activeControlBg else colors.panelElevated, shape)
            .border(
                width = CyberSpace.strokeHairline,
                color = if (selected) colors.activeControlBg else colors.line,
                shape = shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = CyberSpace.md, vertical = CyberSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CyberSpace.sm),
            modifier = Modifier.weight(1f),
        ) {
            LtrMonoText(
                text = code,
                color = if (selected) colors.activeControlInk else colors.accent,
            )
            Text(
                text = label,
                color = if (selected) colors.activeControlInk else colors.text,
                style = CyberType.body.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    textDirection = TextDirection.ContentOrLtr,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (badge != null) {
            Spacer(Modifier.width(CyberSpace.sm))
            Text(
                text = badge,
                color = if (selected) colors.activeControlInk else colors.muted,
                style = CyberType.label,
            )
        }
    }
}
