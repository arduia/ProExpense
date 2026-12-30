package com.arduia.expense.ui.home

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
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

/** US-HOME-3 Scenarios 2 and 4 (REQ-HOME-6 R1, R9, C18), one frame at a time: when the popup is on screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class FirstExpenseDialogTest {
    @get:Rule
    val rule = createComposeRule()

    private val isShown = mutableStateOf(false)
    private val restoration by lazy { StateRestorationTester(rule) }

    private fun show() {
        rule.mainClock.autoAdvance = false
        restoration.setContent {
            ProExpenseTheme { FirstExpenseDialog(isShown.value, onTry = {}, onDismiss = {}) }
        }
    }

    private fun isOnScreen() = rule.onAllNodes(hasText("Your notebook is ready")).fetchSemanticsNodes().isNotEmpty()

    private fun frames(count: Int) =
        List(count) {
            rule.mainClock.advanceTimeByFrame()
            isOnScreen()
        }

    @Test
    fun homeIsSeenFirst_thenThePopupComesOnce() {
        show()
        assertTrue(frames(60).none { it })
        isShown.value = true
        val seen = frames(60)
        assertTrue("Home first: $seen", seen.take(15).none { it })
        assertTrue("then the popup: $seen", seen.last())
        assertEquals("without going away in between", 1, seen.zipWithNext().count { (a, b) -> a != b })
    }

    @Test
    fun whenHomeIsLeftBeforeItCame_itNeverShows() {
        show()
        isShown.value = true
        frames(5)
        isShown.value = false
        assertTrue(frames(60).none { it })
    }

    @Test
    fun c18_aRotation_keepsThePopupOnScreen() {
        show()
        isShown.value = true
        assertTrue(frames(60).last())
        restoration.emulateSavedInstanceStateRestore()
        assertTrue(frames(10).all { it })
    }
}
