package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** US-HOME-3 Scenarios 2 and 4 (REQ-HOME-6 R1, R9, R11; C18, C21–C25): when the popup is on screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class FirstExpenseDialogTest {
    @get:Rule
    val rule = createComposeRule()

    private val isShown = mutableStateOf(false)
    private val isInFront = mutableStateOf(true)
    private val touches = TouchWatch()
    private var ended = 0
    private val restoration by lazy { StateRestorationTester(rule) }

    private val window =
        object : WindowInfo {
            override val isWindowFocused get() = isInFront.value
        }

    private fun show() {
        rule.mainClock.autoAdvance = false
        restoration.setContent {
            ProExpenseTheme {
                CompositionLocalProvider(LocalWindowInfo provides window) {
                    Box(Modifier.fillMaxSize().watchTouches(touches)) {
                        FirstExpenseDialog(isShown.value, touches, onTry = {}, onDismiss = { ended++ })
                    }
                }
            }
        }
    }

    private fun isOnScreen() = rule.onAllNodes(hasText("Your notebook is ready")).fetchSemanticsNodes().isNotEmpty()

    /** Whether the popup is on screen, looked at frame by frame. */
    private fun during(millis: Int) =
        List(millis / FRAME_MILLIS) {
            rule.mainClock.advanceTimeByFrame()
            isOnScreen()
        }

    private fun assertQuiet(millis: Int) = assertTrue("no popup yet", during(millis).none { it })

    private fun openHome() {
        show()
        assertQuiet(500)
        isShown.value = true
    }

    private fun tapBeside() = rule.onRoot().performTouchInput { click(Offset(centerX, 5f)) }

    @Test
    fun c21_afterThreeQuietSeconds_itComesOnce() {
        openHome()
        assertQuiet(2_900)
        val seen = during(1_000)
        assertTrue("$seen", seen.last())
        assertEquals("without going away in between", 1, seen.zipWithNext().count { (a, b) -> a != b })
    }

    @Test
    fun c22_everyTouch_startsTheWaitAgain() {
        openHome()
        repeat(3) {
            assertQuiet(2_500)
            tapBeside()
        }
        assertQuiet(2_900)
        assertTrue(during(500).last())
    }

    @Test
    fun c22_aFingerThatStaysDown_holdsItBack() {
        openHome()
        rule.onRoot().performTouchInput { down(center) }
        assertQuiet(6_000)
        rule.onRoot().performTouchInput { up() }
        assertQuiet(2_900)
        assertTrue(during(500).last())
    }

    @Test
    fun c23_leavingHome_startsTheWaitAgain_onReturn() {
        openHome()
        assertQuiet(2_500)
        isShown.value = false
        assertQuiet(6_000)
        isShown.value = true
        assertQuiet(2_900)
        assertTrue(during(500).last())
    }

    @Test
    fun c24_behindAnotherWindow_itWaits() {
        openHome()
        isInFront.value = false
        assertQuiet(6_000)
        isInFront.value = true
        assertQuiet(2_900)
        assertTrue(during(500).last())
        isInFront.value = false
        assertTrue("once open it stays", during(500).all { it })
    }

    @Test
    fun c25_aTapOnItsWay_doesNotCloseIt_aLaterOneDoes() {
        openHome()
        rule.mainClock.advanceTimeUntil(4_000) { isOnScreen() }
        tapBeside()
        during(100)
        assertEquals(0, ended)
        during(600)
        tapBeside()
        during(100)
        assertEquals(1, ended)
    }

    @Test
    fun c18_aRotation_keepsThePopupOnScreen() {
        openHome()
        assertTrue(during(3_500).last())
        restoration.emulateSavedInstanceStateRestore()
        assertTrue(during(200).all { it })
    }

    private companion object {
        const val FRAME_MILLIS = 16
    }
}
