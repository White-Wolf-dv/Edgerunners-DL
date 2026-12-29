package com.edgerunners.dl.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.edgerunners.dl.ui.theme.CyberMotion
import com.edgerunners.dl.ui.theme.CyberSpace
import com.edgerunners.dl.ui.theme.CyberTheme
import com.edgerunners.dl.ui.theme.CyberType
import kotlinx.coroutines.delay

/**
 * Ambient GPU-composited grid drift + vignette + CRT scanlines.
 * Automatically pauses when lifecycle is not RESUMED or FX/reduced motion is active.
 */
@Composable
fun CyberAmbientBackdrop(modifier: Modifier = Modifier) {
    val colors = CyberTheme.colors
    val fxActive = CyberTheme.fxActive
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = event.targetState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val animateGrid = fxActive && isResumed
    val driftPx = if (animateGrid) {
        val transition = rememberInfiniteTransition(label = "hud_grid_drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = CyberMotion.GRID_DRIFT_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "grid_drift_progress",
        )
        value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .drawWithCache {
                val cellPx = 32.dp.toPx()
                val topRightGlow = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = if (colors.isDark) 0.11f else 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.04f),
                    radius = size.maxDimension * 0.55f,
                )
                val bottomLeftGlow = Brush.radialGradient(
                    colors = listOf(colors.hazard.copy(alpha = if (colors.isDark) 0.08f else 0.09f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.90f),
                    radius = size.maxDimension * 0.52f,
                )
                val bottomRightGlow = Brush.radialGradient(
                    colors = listOf(colors.danger.copy(alpha = if (colors.isDark) 0.07f else 0.04f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.85f),
                    radius = size.maxDimension * 0.45f,
                )
                val gridColor = colors.bgGrid
                val scanAlpha = if (fxActive) colors.scanlineAlpha else colors.scanlineAlpha * 0.25f

                onDrawBehind {
                    drawRect(brush = topRightGlow)
                    drawRect(brush = bottomLeftGlow)
                    drawRect(brush = bottomRightGlow)

                    val shift = driftPx * cellPx
                    translate(left = shift, top = shift) {
                        var x = -cellPx
                        while (x <= size.width + cellPx) {
                            drawLine(
                                color = gridColor,
                                start = Offset(x, -cellPx),
                                end = Offset(x, size.height + cellPx),
                                strokeWidth = 1f,
                            )
                            x += cellPx
                        }
                        var y = -cellPx
                        while (y <= size.height + cellPx) {
                            drawLine(
                                color = gridColor,
                                start = Offset(-cellPx, y),
                                end = Offset(size.width + cellPx, y),
                                strokeWidth = 1f,
                            )
                            y += cellPx
                        }
                    }

                    // Crisp CRT scanlines (very low alpha, non-intrusive)
                    val scanStep = 4.dp.toPx()
                    val scanColor = Color.White.copy(alpha = scanAlpha)
                    var sy = 0f
                    while (sy < size.height) {
                        drawRect(color = scanColor, topLeft = Offset(0f, sy), size = Size(size.width, 1f))
                        sy += scanStep
                    }
                }
            },
    )
}

/**
 * 4dp repeating -45 degree industrial hazard stripe.
 */
@Composable
fun HazardStripe(modifier: Modifier = Modifier) {
    val colors = CyberTheme.colors
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(CyberSpace.hazardStripe)
            .drawWithCache {
                val band = 9.dp.toPx()
                val total = size.width + size.height + band * 2
                val stripesPath = Path()
                var x = -size.height
                while (x < total) {
                    stripesPath.moveTo(x, size.height)
                    stripesPath.lineTo(x + band, size.height)
                    stripesPath.lineTo(x + band + size.height, 0f)
                    stripesPath.lineTo(x + size.height, 0f)
                    stripesPath.close()
                    x += band * 2f
                }
                onDrawBehind {
                    drawRect(color = colors.headerBg)
                    drawPath(path = stripesPath, color = colors.hazard)
                }
            }
            .clearAndSetSemantics { },
    )
}

/**
 * Diagonal Sandevistan kinetic sweep fired on key HUD transitions (tab, scan, download, theme).
 * Runs strictly on `graphicsLayer` translation + alpha.
 */
@Composable
fun SandevistanSweepOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier,
) {
    val fxActive = CyberTheme.fxActive
    val colors = CyberTheme.colors
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        if (triggerKey == 0 || !fxActive) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = CyberMotion.DUR_SWEEP, easing = LinearEasing),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress.value
                val visible = fxActive && p > 0f && p < 1f
                alpha = if (!visible) 0f else (kotlin.math.sin(p * Math.PI).toFloat() * 0.9f)
                translationX = (p * 2.4f - 1.2f) * size.width
            }
            .drawWithCache {
                val brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.32f to colors.accent.copy(alpha = 0.20f),
                        0.50f to colors.hazard.copy(alpha = 0.28f),
                        0.68f to colors.danger.copy(alpha = 0.14f),
                        1.0f to Color.Transparent,
                    ),
                    start = Offset(0f, size.height),
                    end = Offset(size.width * 0.65f, 0f),
                )
                onDrawBehind {
                    drawRect(brush = brush)
                }
            }
            .clearAndSetSemantics { },
    )
}

/**
 * Uppercase English brand title with brief chromatic cyan/crimson slice glitch.
 */
@Composable
fun GlitchBrandTitle(
    text: String,
    triggerKey: Int,
    modifier: Modifier = Modifier,
) {
    val colors = CyberTheme.colors
    val fxActive = CyberTheme.fxActive
    val glitch = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        if (triggerKey == 0 || !fxActive) return@LaunchedEffect
        glitch.snapTo(1f)
        delay(60)
        glitch.snapTo(-0.7f)
        delay(70)
        glitch.snapTo(0.45f)
        delay(60)
        glitch.animateTo(0f, animationSpec = tween(durationMillis = 120))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier.semantics {
                heading()
                contentDescription = text
            },
        ) {
            // Cyan upper chromatic echo
            Text(
                text = text,
                style = CyberType.brandTitle,
                color = colors.accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .graphicsLayer {
                        val g = glitch.value
                        alpha = if (fxActive && kotlin.math.abs(g) > 0.05f) 0.85f else 0f
                        translationX = g * 5f
                        translationY = -g * 1.5f
                    }
                    .drawWithContent {
                        clipRect(bottom = size.height * 0.52f) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .clearAndSetSemantics { },
            )

            // Crimson lower chromatic echo
            Text(
                text = text,
                style = CyberType.brandTitle,
                color = colors.danger,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .graphicsLayer {
                        val g = glitch.value
                        alpha = if (fxActive && kotlin.math.abs(g) > 0.05f) 0.8f else 0f
                        translationX = -g * 6f
                        translationY = g * 1.5f
                    }
                    .drawWithContent {
                        clipRect(top = size.height * 0.48f) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .clearAndSetSemantics { },
            )

            // Crisp base title
            Text(
                text = text,
                style = CyberType.brandTitle,
                color = colors.headerInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    translationX = if (fxActive) glitch.value * 1.5f else 0f
                },
            )
        }
    }
}
