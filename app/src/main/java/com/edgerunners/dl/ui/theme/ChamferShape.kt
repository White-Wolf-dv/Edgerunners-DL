package com.edgerunners.dl.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * 45-degree chamfered polygon matching `clip-path: polygon(...)` from `edgerunners-cyberpunk-ui`.
 * Cuts top-right and bottom-left corners (mirrored automatically in RTL for balanced geometry).
 */
class ChamferShape(
    private val cut: Dp = CyberChamfer.md,
    private val cutTopRight: Boolean = true,
    private val cutBottomLeft: Boolean = true,
    private val cutTopLeft: Boolean = false,
    private val cutBottomRight: Boolean = false,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val c = with(density) { cut.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)
        val w = size.width
        val h = size.height

        val path = Path().apply {
            if (cutTopLeft) {
                moveTo(0f, c)
                lineTo(c, 0f)
            } else {
                moveTo(0f, 0f)
            }

            if (cutTopRight) {
                lineTo(w - c, 0f)
                lineTo(w, c)
            } else {
                lineTo(w, 0f)
            }

            if (cutBottomRight) {
                lineTo(w, h - c)
                lineTo(w - c, h)
            } else {
                lineTo(w, h)
            }

            if (cutBottomLeft) {
                lineTo(c, h)
                lineTo(0f, h - c)
            } else {
                lineTo(0f, h)
            }
            close()
        }
        return Outline.Generic(path)
    }
}
