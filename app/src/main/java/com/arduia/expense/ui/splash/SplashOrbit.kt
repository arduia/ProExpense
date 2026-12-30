package com.arduia.expense.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The picture is this many units wide, as every intro picture; the ring reaches a little over its edge. */
internal const val SPLASH_PICTURE_UNITS = 214f
private const val CIRCLE_RADIUS = 100f
internal const val CIRCLE_INSET = SPLASH_PICTURE_UNITS / 2 - CIRCLE_RADIUS
private const val RING_RADIUS = 113f
private const val RING_WIDTH = 1.5f
private const val DOT_RADIUS = 6f
private const val TOP_RIGHT_DEGREES = -45f
private const val FULL_TURN = 360f
private const val HALF_TURN = 180f

/**
 * The circle, and around it a thin ring that a dot draws clockwise from the top right (REQ-ONB-1 R48).
 * [timeline] is read only while drawing.
 */
@Composable
internal fun SplashOrbit(
    timeline: () -> SplashTimeline,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    Canvas(modifier) {
        val now = timeline()
        val unit = size.width / SPLASH_PICTURE_UNITS
        drawCircle(colors.primaryTint, CIRCLE_RADIUS * unit * now.circleScale, alpha = now.aroundAlpha)
        if (now.ring > 0f) {
            val radius = RING_RADIUS * unit
            val sweep = FULL_TURN * now.ring
            drawArc(
                color = colors.splashRing,
                startAngle = TOP_RIGHT_DEGREES,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(RING_WIDTH * unit),
            )
            val angle = (TOP_RIGHT_DEGREES + sweep) / HALF_TURN * PI.toFloat()
            drawCircle(colors.primarySoft, DOT_RADIUS * unit, center + Offset(cos(angle), sin(angle)) * radius)
        }
    }
}

@Preview(name = "Splash ring — half drawn", widthDp = 320, heightDp = 320, showBackground = true)
@Composable
private fun SplashOrbitPreview() {
    ProExpenseTheme { SplashOrbit({ SplashTimeline.at(220f) }, Modifier.size(280.dp)) }
}
