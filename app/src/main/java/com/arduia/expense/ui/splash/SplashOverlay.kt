package com.arduia.expense.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * What covers the shell while nothing is ready below (REQ-ONB-1 R56, R59): logo and name on a cold start,
 * otherwise only a plain colour. It is gone in one frame.
 */
@Composable
fun SplashOverlay(
    launch: LaunchSplash,
    isCovering: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isCovering) return
    when (launch.kind) {
        LaunchKind.Cold -> SplashScreen(modifier)
        LaunchKind.Warm -> SplashGround(modifier)
        LaunchKind.Recreated -> Box(modifier.fillMaxSize().background(ProExpenseTheme.colors.paper))
    }
}

/** The colour of the launch window, carried on until the screen is ready. */
@Composable
private fun SplashGround(modifier: Modifier = Modifier) {
    WhiteBarIcons()
    Box(modifier.fillMaxSize().background(ProExpenseTheme.colors.splashGround))
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SplashOverlayPreview() {
    ProExpenseTheme { SplashOverlay(LaunchSplash.launched(isWarm = false), isCovering = true) }
}

@Preview(
    name = "App still in memory",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SplashOverlayWarmPreview() {
    ProExpenseTheme { SplashOverlay(LaunchSplash.launched(isWarm = true), isCovering = true) }
}
