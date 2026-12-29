package com.arduia.expense.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.IntroBackdrop
import com.arduia.expense.ui.design.IntroHeroLayout
import com.arduia.expense.ui.design.IntroHeroMetrics
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

/** Android draws the mark's image this wide on every phone; the mark in it is half as wide. */
private val SystemMarkImage = 192.dp

/** As big as Android draws it, so nothing resizes on the way; smaller only where the circle has no room. */
internal fun markImageSize(pictureSize: Dp): Dp = minOf(SystemMarkImage, pictureSize)

/** The mark on its way ([LaunchStep.Moving]) is Android's own; everything around it fades in under it. */
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
    step: LaunchStep = LaunchStep.Named,
    onMarkPlaced: (Rect) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val motion = ProExpenseTheme.motion
    val isMoving = step == LaunchStep.Moving
    val around = remember { Animatable(1f) }
    LaunchedEffect(isMoving) {
        if (isMoving) {
            around.snapTo(0f)
            around.animateTo(1f, tween(motion.screenDurationMillis, easing = motion.standardEasing))
        } else {
            around.snapTo(1f)
        }
    }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val metrics = IntroHeroMetrics.of(maxWidth, maxHeight, LocalDensity.current.fontScale)
        val picturePadding = Modifier.padding(top = metrics.pictureTop)
        IntroHeroLayout(
            metrics = metrics,
            title = stringResource(R.string.app_name),
            body = stringResource(R.string.splash_tagline),
            modifier =
                picturePadding
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .graphicsLayer { alpha = around.value },
        ) {
            IntroBackdrop()
        }
        Box(
            modifier = picturePadding.requiredSize(metrics.pictureSize),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(SharedR.drawable.ic_brand_mark),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.brandMark),
                modifier =
                    Modifier
                        .requiredSize(markImageSize(metrics.pictureSize))
                        .alpha(if (isMoving) 0f else 1f)
                        .onGloballyPositioned { onMarkPlaced(it.boundsInWindow()) },
            )
        }
    }
}

@Preview(
    name = "Splash",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SplashScreenPreview() {
    ProExpenseTheme { SplashScreen() }
}

@Preview(
    name = "Splash — dark",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SplashScreenDarkPreview() {
    ProExpenseTheme(darkTheme = true) { SplashScreen() }
}
