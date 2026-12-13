package com.arduia.expense.ui.design

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.arduia.expense.ui.theme.ProColors

// Drawing primitives shared by OnboardingIllustrations.kt (REQ-ONB-1 A1 R13): one card style,
// one tint backdrop and one gold accent for all six slides. Coordinates use a 214x214 space.
internal const val ILLO_SPACE = 214f

internal fun DrawScope.illoScale(): Float = size.width / ILLO_SPACE

private fun DrawScope.at(
    x: Float,
    y: Float,
): Offset = Offset(x * illoScale(), y * illoScale())

internal fun DrawScope.drawIlloText(
    text: String,
    x: Float,
    y: Float,
    fontSize: Float,
    color: Color,
    align: Paint.Align = Paint.Align.CENTER,
) {
    val paint =
        Paint().apply {
            isAntiAlias = true
            textSize = fontSize * illoScale()
            textAlign = align
            typeface = Typeface.DEFAULT_BOLD
            this.color = color.toArgb()
        }
    val p = at(x, y)
    drawContext.canvas.nativeCanvas.drawText(text, p.x, p.y, paint)
}

internal fun DrawScope.drawIlloBackdrop(colors: ProColors) {
    drawCircle(colors.primaryTint, radius = 100f * illoScale(), center = at(107f, 107f))
    drawCircle(colors.primarySoft.copy(alpha = 0.6f), radius = 7f * illoScale(), center = at(188f, 40f))
    drawCircle(colors.primarySoft.copy(alpha = 0.6f), radius = 5f * illoScale(), center = at(30f, 160f))
}

internal fun DrawScope.drawIlloCard(
    colors: ProColors,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    fill: Color = colors.surface,
) {
    val s = illoScale()
    val radius = CornerRadius(14f * s)
    listOf(6f to 0.05f, 4f to 0.07f, 2f to 0.09f).forEach { (lift, alpha) ->
        drawRoundRect(
            color = colors.cardShadowTint.copy(alpha = alpha),
            topLeft = at(x - lift / 2f, y + lift),
            size = Size((w + lift) * s, h * s),
            cornerRadius = radius,
        )
    }
    drawRoundRect(fill, at(x, y), Size(w * s, h * s), radius)
    drawRoundRect(colors.line, at(x, y), Size(w * s, h * s), radius, style = Stroke(width = s))
}

internal fun DrawScope.drawIlloBar(
    x: Float,
    y: Float,
    w: Float,
    color: Color,
) {
    val s = illoScale()
    drawRoundRect(color, at(x, y), Size(w * s, 5f * s), CornerRadius(2.5f * s))
}

internal fun DrawScope.drawIlloAvatar(
    colors: ProColors,
    cx: Float,
    cy: Float,
    fill: Color,
    letter: String,
) {
    drawCircle(fill, radius = 11f * illoScale(), center = at(cx, cy))
    drawIlloText(letter, cx, cy + 4f, 11f, colors.onPrimary)
}

internal fun DrawScope.drawIlloDonut(
    cx: Float,
    cy: Float,
    radius: Float,
    width: Float,
    segments: List<Pair<Float, Color>>,
) {
    val s = illoScale()
    var start = -90f
    segments.forEach { (share, color) ->
        drawArc(
            color = color,
            startAngle = start,
            sweepAngle = 360f * share,
            useCenter = false,
            topLeft = at(cx - radius, cy - radius),
            size = Size(radius * 2f * s, radius * 2f * s),
            style = Stroke(width = width * s),
        )
        start += 360f * share
    }
}

internal fun DrawScope.drawIlloSparkle(
    x: Float,
    y: Float,
    color: Color,
) {
    val p =
        Path().apply {
            moveTo(at(x, y).x, at(x, y).y)
            lineTo(at(x + 3f, y + 8f).x, at(x + 3f, y + 8f).y)
            lineTo(at(x + 11f, y + 11f).x, at(x + 11f, y + 11f).y)
            lineTo(at(x + 3f, y + 14f).x, at(x + 3f, y + 14f).y)
            lineTo(at(x, y + 22f).x, at(x, y + 22f).y)
            lineTo(at(x - 3f, y + 14f).x, at(x - 3f, y + 14f).y)
            lineTo(at(x - 11f, y + 11f).x, at(x - 11f, y + 11f).y)
            lineTo(at(x - 3f, y + 8f).x, at(x - 3f, y + 8f).y)
            close()
        }
    drawPath(p, color)
}

internal fun DrawScope.drawIlloBolt(
    x: Float,
    y: Float,
    color: Color,
) {
    val points = listOf(0f to 0f, -10f to 18f, -2f to 18f, -6f to 34f, 8f to 12f, -1f to 12f)
    val path =
        Path().apply {
            points.forEachIndexed { i, (dx, dy) ->
                val o = at(x + dx, y + dy)
                if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
            close()
        }
    drawPath(path, color)
}

internal fun DrawScope.drawIlloPlus(
    cx: Float,
    cy: Float,
    half: Float,
    color: Color,
) {
    val w = 3.6f * illoScale()
    drawLine(color, at(cx, cy - half), at(cx, cy + half), strokeWidth = w, cap = StrokeCap.Round)
    drawLine(color, at(cx - half, cy), at(cx + half, cy), strokeWidth = w, cap = StrokeCap.Round)
}
