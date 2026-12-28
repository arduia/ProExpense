package com.arduia.expense.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

private val BarHeight = 3.dp
private const val PART = 0.3f
private const val CROSSING_MILLIS = 900
private const val SHOWS_AFTER_MILLIS = 300
private const val FADE_MILLIS = 150

/**
 * A thin bar at the top of a list that is still loading. It keeps its place from the start but is seen only when
 * loading takes a moment, so an ordinary start does not flicker. The list says "Loading" to screen readers.
 */
@Composable
fun ProLoadingBar(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(FADE_MILLIS, delayMillis = SHOWS_AFTER_MILLIS)) }
    // With reduced motion the part rests; the track says that something is under way.
    val start =
        if (rememberProReduceMotion()) {
            0f
        } else {
            val moving by rememberInfiniteTransition(label = "loadingBar").animateFloat(
                initialValue = 0f,
                targetValue = 1f - PART,
                animationSpec = infiniteRepeatable(tween(CROSSING_MILLIS), RepeatMode.Reverse),
                label = "loadingBarStart",
            )
            moving
        }
    Canvas(modifier.fillMaxWidth().height(BarHeight).graphicsLayer { alpha = shown.value }) {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(colors.primaryTint, cornerRadius = round)
        drawRoundRect(colors.primaryText, Offset(size.width * start, 0f), Size(size.width * PART, size.height), round)
    }
}

@Preview(name = "Loading bar", widthDp = 360, showBackground = true)
@Composable
private fun ProLoadingBarPreview() {
    ProExpenseTheme { ProLoadingBar(Modifier.padding(ProExpenseTheme.dimensions.space16)) }
}
