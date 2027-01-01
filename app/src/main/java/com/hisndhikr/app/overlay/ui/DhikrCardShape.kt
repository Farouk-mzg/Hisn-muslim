package com.hisndhikr.app.overlay.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisndhikr.app.data.models.CardShape

/**
 * Card outlines. The right side stays almost straight because it sits on the screen edge;
 * the decoration is on the physical LEFT side (paths are never mirrored by RTL).
 */
class DhikrCardShape(private val kind: CardShape) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(path(size, density))

    fun path(size: Size, density: Density): Path = with(density) {
        val w = size.width
        val h = size.height
        val r = 6.dp.toPx()
        if (kind == CardShape.BANNER) {
            // Pointed arch at both ends, like the plaque in the app mock-up
            val d = minOf(h * 0.45f, 18.dp.toPx())
            return@with Path().apply {
                moveTo(d, 0f)
                lineTo(w - d, 0f)
                cubicTo(w - d * 0.35f, 0f, w - d * 0.55f, h * 0.34f, w, h / 2f)
                cubicTo(w - d * 0.55f, h * 0.66f, w - d * 0.35f, h, w - d, h)
                lineTo(d, h)
                cubicTo(d * 0.35f, h, d * 0.55f, h * 0.66f, 0f, h / 2f)
                cubicTo(d * 0.55f, h * 0.34f, d * 0.35f, 0f, d, 0f)
                close()
            }
        }
        val start = when (kind) {
            CardShape.BANNER -> 0f
            CardShape.MIHRAB -> minOf(h * 0.36f, 28.dp.toPx())
            CardShape.ANDALUSI -> minOf(h * 0.22f, 17.dp.toPx())
            CardShape.FLOWING -> minOf(h / 2f, 40.dp.toPx())
        }
        Path().apply {
            moveTo(start, 0f)
            lineTo(w - r, 0f)
            quadraticTo(w, 0f, w, r)
            lineTo(w, h - r)
            quadraticTo(w, h, w - r, h)
            lineTo(start, h)
            when (kind) {
                CardShape.BANNER -> Unit
                CardShape.MIHRAB -> {
                    // Pointed arch, like a prayer niche lying on its side
                    cubicTo(start * 0.35f, h, start * 0.55f, h * 0.66f, 0f, h / 2f)
                    cubicTo(start * 0.55f, h * 0.34f, start * 0.35f, 0f, start, 0f)
                }
                CardShape.ANDALUSI -> {
                    // Two carved (concave) corners
                    quadraticTo(start, h - start, 0f, h - start)
                    lineTo(0f, start)
                    quadraticTo(start, start, start, 0f)
                }
                CardShape.FLOWING -> {
                    val k = 0.45f
                    cubicTo(start * k, h, 0f, h - start * k, 0f, h - start)
                    lineTo(0f, start)
                    cubicTo(0f, start * k, start * k, 0f, start, 0f)
                }
            }
            close()
        }
    }
}
