package com.arduia.expense.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

/**
 * The splash above the first screen (REQ-ONB-1 R52–R55). While [isCovering] nothing is ready below; then it
 * fades out and takes every tap until it is gone. A launch without a splash shows only the background.
 */
@Composable
fun SplashOverlay(
    launch: LaunchSplash,
    isCovering: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = ProExpenseTheme.motion
    val fades = launch.showsSplash && !rememberProReduceMotion()
    val cover = remember { Animatable(if (isCovering) 1f else 0f) }
    LaunchedEffect(isCovering) {
        when {
            isCovering -> cover.snapTo(1f)
            fades -> cover.animateTo(0f, tween(motion.fadeDurationMillis, easing = motion.standardEasing))
            else -> cover.snapTo(0f)
        }
    }
    val isLeaving by remember { derivedStateOf { cover.value > 0f } }
    if (!isCovering && !(isLeaving && fades)) return
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (isCovering) 1f else cover.value }
            // Taps stop here: a sibling below is only asked when nothing above it listens.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
    ) {
        if (launch.showsSplash) {
            SplashScreen()
        } else {
            Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper))
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SplashOverlayPreview() {
    ProExpenseTheme { SplashOverlay(LaunchSplash.launched(isWarm = false), isCovering = true) }
}
