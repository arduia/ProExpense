package com.arduia.expense.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.arduia.expense.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.shared.R as SharedR

/** Mark, circle, ring and name (REQ-ONB-1 R48–R53): empty at [LaunchStep.System], finished without a launch. */
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
    step: LaunchStep = LaunchStep.Done,
) {
    val reduceMotion = rememberProReduceMotion()
    val end = SplashTimeline.END_MILLIS.toFloat()
    val clock = remember { Animatable(if (reduceMotion || step == LaunchStep.Done) end else 0f) }
    val isStarted = step != LaunchStep.System
    LaunchedEffect(isStarted) {
        if (isStarted) clock.animateTo(end, tween((end - clock.value).toInt(), easing = LinearEasing))
    }
    SplashContent(timeline = { SplashTimeline.at(clock.value) }, modifier = modifier)
}

/** One moment of the splash. [timeline] is read while placing and drawing, so a frame composes nothing. */
@Composable
internal fun SplashContent(
    timeline: () -> SplashTimeline,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Layout(
        content = {
            SplashOrbit(timeline)
            Image(
                painter = painterResource(SharedR.drawable.ic_brand_mark),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.brandMark),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = ProExpenseTheme.typography.onboardingSlideTitle,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = dimens.space20).semantics { heading() },
            )
        },
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
        measurePolicy = splashPolicy(dimens.space24, timeline),
    )
}

private fun splashPolicy(
    titleGap: Dp,
    timeline: () -> SplashTimeline,
) = MeasurePolicy { (orbit, mark, title), constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val titlePlaced = title.measure(Constraints(maxWidth = width))
    val metrics = SplashMetrics.of(width.toDp(), height.toDp(), titlePlaced.height.toDp(), titleGap)
    val picture = metrics.pictureSize.roundToPx()
    val image = metrics.markImageSize.roundToPx()
    val orbitPlaced = orbit.measure(Constraints.fixed(picture, picture))
    val markPlaced = mark.measure(Constraints.fixed(image, image))
    val pictureTop = metrics.pictureTop.roundToPx()
    val markTop = pictureTop + (picture - image) / 2
    val wayUp = (height - image) / 2f - markTop
    layout(width, height) {
        orbitPlaced.place((width - picture) / 2, pictureTop)
        markPlaced.placeWithLayer((width - image) / 2, markTop) {
            val now = timeline()
            alpha = now.markAlpha
            translationY = wayUp * (1f - now.rise)
        }
        titlePlaced.placeWithLayer((width - titlePlaced.width) / 2, metrics.titleTop.roundToPx()) {
            alpha = timeline().aroundAlpha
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
    name = "Splash — ring half drawn, dark",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SplashScreenDrawingPreview() {
    ProExpenseTheme(darkTheme = true) { SplashContent({ SplashTimeline.at(220f) }) }
}
