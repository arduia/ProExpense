package com.arduia.expense.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The picture is this many units wide, as every intro picture; the ring reaches a little over its edge. */
internal const val SPLASH_PICTURE_UNITS = 214f
private const val CIRCLE_RADIUS = 100f
internal const val CIRCLE_INSET = SPLASH_PICTURE_UNITS / 2 - CIRCLE_RADIUS
private const val RING_RADIUS = 113f
private const val RING_WIDTH = 1.5f
private const val DOT_RADIUS = 6f
private const val SIN_45 = 0.70710677f

/** The circle, and around it a thin ring with a dot at its top right (REQ-ONB-1 R48). */
@Composable
internal fun SplashOrbit(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    Canvas(modifier) {
        val unit = size.width / SPLASH_PICTURE_UNITS
        drawCircle(colors.primaryTint, CIRCLE_RADIUS * unit)
        drawCircle(colors.splashRing, RING_RADIUS * unit, style = Stroke(RING_WIDTH * unit))
        val dot = Offset(RING_RADIUS, -RING_RADIUS) * SIN_45 * unit
        drawCircle(colors.primarySoft, DOT_RADIUS * unit, center + dot)
    }
}

@Preview(name = "Splash ring", widthDp = 320, heightDp = 320, showBackground = true)
@Composable
private fun SplashOrbitPreview() {
    ProExpenseTheme { SplashOrbit(Modifier.size(280.dp)) }
}
