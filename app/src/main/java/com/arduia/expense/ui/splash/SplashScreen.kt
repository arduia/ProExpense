package com.arduia.expense.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.ProMotion
import com.arduia.expense.ui.theme.rememberProReduceMotion

// Brand-mark geometry is a one-off splash artboard; inline sizes are the illustration exception
// to the tokenization rule. The launcher vector's mark spans 104 of its 192 viewport units, so the
// image is drawn larger than the visible 120dp mark.
private val SplashMarkVisible = 120.dp
private const val SPLASH_MARK_VIEWPORT_RATIO = 192f / 104f
private val SplashGlowSize = 300.dp
private const val SPLASH_GLOW_ALPHA = 0.25f
private val SplashAccentWidth = 72.dp
private val SplashAccentHeight = 3.dp
private val SplashAccentBottom = 56.dp
private val SplashTaglineMaxWidth = 320.dp

// Canvas places the mark at the glow's centre, slightly above the screen's vertical centre.
private val SplashContentLift = 40.dp
private const val SPLASH_TAGLINE_ALPHA = 0.75f

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val reduceMotion = rememberProReduceMotion()
    val entrance = rememberSplashEntrance(motion = ProExpenseTheme.motion, reduceMotion = reduceMotion)
    val background = colors.brandBackground
    val glow = colors.primarySoft

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(background)
                .clipToBounds()
                .splashGlow(glow)
                .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimens.space24),
            modifier =
                Modifier
                    .offset(y = -SplashContentLift)
                    .alpha(entrance)
                    .padding(horizontal = dimens.space24),
        ) {
            Box(modifier = Modifier.size(SplashMarkVisible), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(SplashMarkVisible * SPLASH_MARK_VIEWPORT_RATIO),
                )
            }
            SplashTitle()
        }
        SplashAccentLine(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SplashTitle() {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = typography.heroGreeting.copy(fontFamily = typography.amountFamily),
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.splash_tagline),
            style = typography.body.copy(fontFamily = typography.amountFamily),
            color = Color.White.copy(alpha = SPLASH_TAGLINE_ALPHA),
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.widthIn(max = SplashTaglineMaxWidth),
        )
    }
}

private const val SPLASH_GLOW_CENTER_Y = 0.42f

private fun Modifier.splashGlow(glow: Color): Modifier =
    drawBehind {
        val center = Offset(size.width / 2f, size.height * SPLASH_GLOW_CENTER_Y)
        val radius = SplashGlowSize.toPx() / 2f
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = SPLASH_GLOW_ALPHA), glow.copy(alpha = 0f)),
                    center = center,
                    radius = radius,
                ),
            radius = radius,
            center = center,
        )
    }

// Decoration only: not a progress bar, so it is hidden from accessibility.
@Composable
private fun SplashAccentLine(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .padding(bottom = SplashAccentBottom)
                .size(width = SplashAccentWidth, height = SplashAccentHeight)
                .background(ProExpenseTheme.colors.primarySoft, RoundedCornerShape(SplashAccentHeight))
                .clearAndSetSemantics {},
    )
}

@Composable
private fun rememberSplashEntrance(
    motion: ProMotion,
    reduceMotion: Boolean,
): Float {
    var entrance by remember { mutableFloatStateOf(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            Animatable(0f).animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = motion.screenDurationMillis, easing = motion.standardEasing),
            ) { entrance = value }
        }
    }
    return entrance
}

@Preview(
    name = "Splash",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SplashScreenPreview() {
    ProExpenseTheme {
        SplashScreen()
    }
}

@Preview(
    name = "Splash — dark",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SplashScreenDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        SplashScreen()
    }
}
