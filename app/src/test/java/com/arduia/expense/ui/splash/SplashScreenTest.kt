package com.arduia.expense.ui.splash

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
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
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.ProLightColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** US-ONB-5 Scenarios 1, 4 and 5 (REQ-ONB-1 R50, R52–R55; C47, C49, C50, C53, C54): what is seen, frame by frame. */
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
                        Box(Modifier.fillMaxSize().background(below).clickable { taps++ }) { Text("First screen") }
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

    /** What the corner shows in each of the next frames. */
    private fun nextFrames(count: Int): List<Int> =
        List(count) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            corner()
        }

    /** Drawn directly: the test rule's own capture needs a running clock. */
    private fun picture(): Bitmap =
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }

    private fun corner(): Int = picture().run { getPixel(2, height - 2) }

    private fun isOnlyBackground(): Boolean {
        val paper = ProLightColors.paper.toArgb()
        return with(picture()) {
            (0 until height step 4).all { y -> (0 until width step 4).all { getPixel(it, y) == paper } }
        }
    }

    /** From the background to the screen below, with nothing mixed in between. */
    private fun assertCutsTo(next: Color) {
        val seen = nextFrames(12)
        assertEquals("$seen", next.toArgb(), seen.last())
        assertTrue("$seen", (seen.toSet() - next.toArgb() - ProLightColors.paper.toArgb()).isEmpty())
    }

    // Android's plain window lies over the app until it is gone, so what follows it is this picture.
    @Test
    fun c53_c54_theSplashIsFinishedFromItsFirstFrame_andNothingMoves_whileDataIsMissing() {
        val launch = LaunchSplash.launched(isWarm = false)
        show(launch)
        val first = picture()
        assertFalse(isOnlyBackground())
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
    fun c50_theSplashFades_overTheFirstScreen_andTakesTheTaps() {
        show(LaunchSplash.launched(isWarm = false))
        dataArrives()
        val seen = nextFrames(8)
        rule.onRoot().performTouchInput { click(Offset(centerX, centerY)) }
        rule.mainClock.advanceTimeByFrame()
        assertEquals("a tap during the fade changes nothing", 0, taps)
        // Never a cut: the first picture is still the splash, then a mix, then the screen below.
        assertEquals(ProLightColors.paper.toArgb(), seen.first())
        assertTrue(seen.distinct().size > 3)
        rule.mainClock.advanceTimeBy(400)
        assertEquals(below.toArgb(), corner())
        rule.onNodeWithText("Pro Expense").assertDoesNotExist()
        rule.onRoot().performTouchInput { click(Offset(centerX, centerY)) }
        rule.mainClock.advanceTimeBy(200)
        assertEquals(1, taps)
    }

    @Test
    fun c47_warmStart_neverShowsAnyPartOfTheSplash() {
        show(LaunchSplash.launched(isWarm = true))
        repeat(5) {
            assertTrue(isOnlyBackground())
            rule.mainClock.advanceTimeByFrame()
        }
        dataArrives()
        assertCutsTo(below)
        rule.onNodeWithText("Pro Expense").assertDoesNotExist()
    }

    @Test
    fun c49_reduceMotion_changesScreenWithoutAFade() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show(LaunchSplash.launched(isWarm = false))
        assertTrue(!isOnlyBackground())
        assertNotEquals(below.toArgb(), corner())
        dataArrives()
        assertCutsTo(below)
    }
}
