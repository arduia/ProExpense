package com.arduia.expense.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.arduia.expense.shared.R as SharedR

/** Mark, circle, ring and name (REQ-ONB-1 R48, R49, R55): a still picture from its first frame. */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Layout(
        content = {
            SplashOrbit()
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
        measurePolicy = splashPolicy(dimens.space24),
    )
}

private fun splashPolicy(titleGap: Dp) =
    MeasurePolicy { (orbit, mark, title), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val titlePlaced = title.measure(Constraints(maxWidth = width))
        val metrics = SplashMetrics.of(width.toDp(), height.toDp(), titlePlaced.height.toDp(), titleGap)
        val picture = metrics.pictureSize.roundToPx()
        val image = metrics.markImageSize.roundToPx()
        val orbitPlaced = orbit.measure(Constraints.fixed(picture, picture))
        val markPlaced = mark.measure(Constraints.fixed(image, image))
        val pictureTop = metrics.pictureTop.roundToPx()
        layout(width, height) {
            orbitPlaced.place((width - picture) / 2, pictureTop)
            markPlaced.place((width - image) / 2, pictureTop + (picture - image) / 2)
            titlePlaced.place((width - titlePlaced.width) / 2, metrics.titleTop.roundToPx())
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
