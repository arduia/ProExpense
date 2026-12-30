package com.arduia.expense.ui.splash

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.core.view.WindowCompat
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.ProLightColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** US-ONB-5 Scenarios 1, 4 and 5 (REQ-ONB-1 R56, R59, R60; C55, C57–C59): what is seen, frame by frame. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class SplashScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val below = Color(0xFF00FF00)
    private var isCovering by mutableStateOf(true)
    private var taps = 0

    private fun show(launch: LaunchSplash) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ProExpenseTheme {
                Box {
                    if (!isCovering) {
                        Box(Modifier.fillMaxSize().background(below).clickable { taps++ })
                    }
                    SplashOverlay(launch, isCovering)
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
    }

    private fun dataArrives() {
        rule.runOnUiThread { isCovering = false }
        rule.waitForIdle()
    }

    /** Drawn directly: the test rule's own capture needs a running clock. */
    private fun picture(): Bitmap =
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }

    private fun isOnly(color: Color): Boolean =
        with(picture()) {
            (0 until height step 4).all { y -> (0 until width step 4).all { getPixel(it, y) == color.toArgb() } }
        }

    private val bars get() = WindowCompat.getInsetsController(rule.activity.window, rule.activity.window.decorView)

    private fun setBarIcons(areDark: Boolean) =
        rule.runOnUiThread {
            bars.isAppearanceLightStatusBars = areDark
            bars.isAppearanceLightNavigationBars = areDark
        }

    private fun assertBarIcons(areDark: Boolean) =
        rule.runOnUiThread {
            assertEquals(areDark, bars.isAppearanceLightStatusBars)
            assertEquals(areDark, bars.isAppearanceLightNavigationBars)
        }

    /** Each frame is wholly [before] or wholly the first screen, and once that is there it stays. */
    private fun assertCutsFrom(before: Bitmap) {
        dataArrives()
        val isNext =
            List(20) {
                rule.mainClock.advanceTimeByFrame()
                rule.waitForIdle()
                val isBelow = isOnly(below)
                assertTrue("frame $it is a mix", isBelow || before.sameAs(picture()))
                isBelow
            }
        assertEquals("$isNext", isNext.sorted(), isNext)
        assertTrue("$isNext", isNext[1])
    }

    // Android's plain window lies over the app until it is gone, so what follows it is this picture.
    @Test
    fun c55_theSplashIsFinishedFromItsFirstFrame_andNothingMoves_whileDataIsMissing() {
        val launch = LaunchSplash.launched(isWarm = false)
        show(launch)
        val first = picture()
        assertFalse(isOnly(ProLightColors.splashGround))
        assertEquals(ProLightColors.splashGround.toArgb(), first.getPixel(2, first.height - 2))
        launch.onSystemGone()
        repeat(10) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            assertTrue("frame $it", first.sameAs(picture()))
        }
        rule.runOnUiThread { runBlocking { launch.run() } }
        rule.mainClock.advanceTimeBy(2_000)
        assertEquals(LaunchStep.Done, launch.step)
        rule.onNodeWithText("Pro Expense").assertExists()
        assertTrue(first.sameAs(picture()))
    }

    @Test
    fun c55_theFirstScreenComesAtOnce_withoutAFade_andTakesTaps() {
        show(LaunchSplash.launched(isWarm = false))
        assertCutsFrom(picture())
        rule.onNodeWithText("Pro Expense").assertDoesNotExist()
        rule.onRoot().performTouchInput { click(Offset(centerX, centerY)) }
        rule.mainClock.advanceTimeBy(200)
        assertEquals(1, taps)
    }

    @Test
    fun c57_warmStart_showsOnlyTheColour_thenTheScreen() {
        show(LaunchSplash.launched(isWarm = true))
        repeat(5) {
            assertTrue(isOnly(ProLightColors.splashGround))
            rule.mainClock.advanceTimeByFrame()
        }
        assertCutsFrom(picture())
        rule.onNodeWithText("Pro Expense").assertDoesNotExist()
    }

    @Test
    fun c58_aScreenBuiltAnew_showsNoneOfTheColour() {
        setBarIcons(areDark = true)
        show(LaunchSplash.recreated())
        repeat(5) {
            assertTrue(isOnly(ProLightColors.paper))
            rule.mainClock.advanceTimeByFrame()
        }
        assertBarIcons(areDark = true)
        assertCutsFrom(picture())
    }

    @Test
    fun c59_barIconsAreWhite_onlyWhileTheSplashIsUp() {
        setBarIcons(areDark = true)
        show(LaunchSplash.launched(isWarm = false))
        assertBarIcons(areDark = false)
        dataArrives()
        rule.mainClock.advanceTimeBy(100)
        rule.waitForIdle()
        assertBarIcons(areDark = true)
    }

    // Android's own reset, when its view goes, must reach neither the splash nor the screen after it.
    @Test
    fun c59_theHandOver_leavesTheBarIconsAlone() {
        setBarIcons(areDark = false)
        rule.runOnUiThread {
            rule.activity.window.keepingBarIcons {
                bars.isAppearanceLightStatusBars = true
                bars.isAppearanceLightNavigationBars = true
            }
        }
        assertBarIcons(areDark = false)
    }
}
