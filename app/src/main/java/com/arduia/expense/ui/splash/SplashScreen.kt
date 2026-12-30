package com.arduia.expense.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.TextUnit
import com.arduia.expense.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.roundToInt
import com.arduia.expense.shared.R as SharedR

/** A large logo over the name on one flat colour (REQ-ONB-1 R56, R57): a still picture from its first frame. */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    val nameStyle = ProExpenseTheme.typography.splashName
    WhiteBarIcons()
    Layout(
        content = {
            Image(
                painter = painterResource(SharedR.drawable.ic_brand_mark),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.onSplash),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = nameStyle,
                color = colors.onSplash,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .padding(horizontal = ProExpenseTheme.dimensions.space20)
                        .semantics { heading() },
            )
        },
        modifier = modifier.fillMaxSize().background(colors.splashGround),
        measurePolicy = remember(nameStyle) { splashPolicy(nameStyle.lineHeight) },
    )
}

private fun splashPolicy(nameLine: TextUnit) =
    MeasurePolicy { (mark, title), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val titlePlaced = title.measure(Constraints(maxWidth = width))
        // Prompt is taller than its line, and Compose adds the rest above and below: half of it on each side.
        val line = nameLine.toPx()
        val lines = ((titlePlaced.height + 1) / line).toInt()
        val overhang = (titlePlaced.height - lines * line).coerceAtLeast(0f)
        val metrics = SplashMetrics.of(height.toDp(), (titlePlaced.height - overhang).toDp())
        val image = metrics.markImageSize.roundToPx()
        val markPlaced = mark.measure(Constraints.fixed(image, image))
        layout(width, height) {
            markPlaced.place((width - image) / 2, metrics.markImageTop.roundToPx())
            titlePlaced.place((width - titlePlaced.width) / 2, (metrics.titleTop.toPx() - overhang / 2).roundToInt())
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
