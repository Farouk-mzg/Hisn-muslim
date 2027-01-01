package com.hisndhikr.app.overlay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hisndhikr.app.data.models.CardShape
import com.hisndhikr.app.data.models.Dhikr
import com.hisndhikr.app.data.models.DhikrFont
import com.hisndhikr.app.data.models.OverlayColorTheme
import com.hisndhikr.app.ui.theme.HisnFonts

private val NavyTop = Color(0xFF17366E)
private val NavyBottom = Color(0xFF0B1F45)
private val IvoryTop = Color(0xFFFFFCF4)
private val IvoryBottom = Color(0xFFF5EBD3)
private val Gold = Color(0xFFD4A444)

/**
 * The floating card, shared by the real overlay and the in-app previews.
 *
 * The card hugs its text: one line when it fits (shrinking the font by at most 20% to get
 * there), otherwise it uses the full allowed width and wraps. Nothing is ever cut off.
 */
@Composable
fun FloatingDhikrCard(
    dhikr: Dhikr,
    colorTheme: OverlayColorTheme,
    fontSizeSp: Int,
    widthPercent: Int,
    paddingDp: Int,
    opacityPercent: Int,
    dhikrFont: DhikrFont,
    cardShape: CardShape,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isQuran = dhikr.isQuranic
    val text = remember(dhikr.text, isQuran) {
        if (isQuran && !dhikr.text.startsWith("﴿")) "﴿ ${dhikr.text} ﴾" else dhikr.text
    }
    val lineFactor = if (isQuran) 1.85f else dhikrFont.lineHeightFactor
    val navy = colorTheme == OverlayColorTheme.NAVY
    val textColor = if (navy) Color(0xFFFFF8E8) else Color(0xFF0B1F45)

    fun styleFor(size: Float) = TextStyle(
        color = textColor,
        fontSize = size.sp,
        lineHeight = (size * lineFactor).sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        fontFamily = if (isQuran) HisnFonts.Quranic else HisnFonts.dhikr(dhikrFont),
        fontWeight = if (isQuran) FontWeight.Normal else FontWeight.Bold,
        textAlign = TextAlign.Center
    )

    // Horizontal room taken by the decorated ends of each shape
    val startPadding = when (cardShape) {
        CardShape.BANNER -> 20
        else -> 14
    }
    val endPadding = when (cardShape) {
        CardShape.BANNER -> 20
        CardShape.ANDALUSI -> 20
        else -> 28
    }

    val shape = remember(cardShape) { DhikrCardShape(cardShape) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(modifier = modifier) {
            val screenLimit = with(density) { ((screenWidthDp - 12) * widthPercent / 100).dp.roundToPx() }
            val limit = minOf(screenLimit, constraints.maxWidth)
            val chrome = with(density) { (startPadding + endPadding).dp.roundToPx() }
            val room = (limit - chrome).coerceAtLeast(1)

            // Text width in pixels and the font size to draw it with
            val fit = remember(text, fontSizeSp, dhikrFont, isQuran, room, density) {
                fun lineWidth(size: Float): Int = measurer.measure(
                    text = text,
                    style = styleFor(size),
                    softWrap = false,
                    maxLines = 1,
                    constraints = Constraints(),
                    layoutDirection = LayoutDirection.Rtl
                ).size.width

                val preferred = fontSizeSp.toFloat()
                var size = preferred
                var width = lineWidth(size)
                while (width > room && size > preferred * 0.8f) {
                    size -= 0.5f
                    width = lineWidth(size)
                }
                if (width <= room) width + 2 to size else room to preferred
            }
            val (textWidthPx, fittedSize) = fit

            Box(
                modifier = Modifier
                    .alpha(opacityPercent.coerceIn(65, 100) / 100f)
                    .shadow(elevation = 4.dp, shape = shape, clip = false)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            if (navy) listOf(NavyTop, NavyBottom) else listOf(IvoryTop, IvoryBottom)
                        )
                    )
                    .semantics {
                        role = Role.Button
                        contentDescription = "${dhikr.text}. اضغط لإخفاء البطاقة."
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    fun outline(inset: Float, width: Float, alpha: Float) {
                        translate(left = inset, top = inset) {
                            drawPath(
                                path = shape.path(Size(size.width - inset * 2, size.height - inset * 2), this),
                                color = Gold.copy(alpha = alpha),
                                style = Stroke(width = width)
                            )
                        }
                    }
                    outline(inset = 0.8.dp.toPx(), width = 1.6.dp.toPx(), alpha = 1f)
                    outline(inset = 3.5.dp.toPx(), width = 0.6.dp.toPx(), alpha = 0.6f)
                }

                BasicText(
                    text = text,
                    style = styleFor(fittedSize),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(
                            start = startPadding.dp,
                            end = endPadding.dp,
                            top = (paddingDp + 2).dp,
                            bottom = (paddingDp + 2).dp
                        )
                        .width(with(density) { textWidthPx.toDp() })
                )
            }
        }
    }
}
