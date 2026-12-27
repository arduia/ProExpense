package com.arduia.expense.ui.splash

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class SplashScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(ProExpenseTheme.colors.paper),
                    ) {
                        content()
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun splash() =
        capture {
            SplashScreen()
        }

    @Test
    fun splashDark() =
        capture(darkTheme = true) {
            SplashScreen()
        }

    // Short window: title and tagline must stay clear of the bottom accent line.
    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun splash_landscape() =
        capture {
            SplashScreen()
        }

    @Test
    fun splash_font200() =
        capture(fontScale = 2f) {
            SplashScreen()
        }

    @Test
    fun updating() =
        capture {
            SplashScreen(status = SplashStatus.Updating)
        }

    @Test
    fun updating_dark() =
        capture(darkTheme = true) {
            SplashScreen(status = SplashStatus.Updating)
        }

    @Test
    fun updateFailed() =
        capture {
            SplashScreen(status = SplashStatus.UpdateFailed)
        }

    @Test
    fun updateFailed_dark() =
        capture(darkTheme = true) {
            SplashScreen(status = SplashStatus.UpdateFailed)
        }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun updateFailed_landscape() =
        capture {
            SplashScreen(status = SplashStatus.UpdateFailed)
        }

    @Test
    fun updateFailed_font200() =
        capture(fontScale = 2f) {
            SplashScreen(status = SplashStatus.UpdateFailed)
        }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun updating_compact() =
        capture {
            SplashScreen(status = SplashStatus.Updating)
        }
}
