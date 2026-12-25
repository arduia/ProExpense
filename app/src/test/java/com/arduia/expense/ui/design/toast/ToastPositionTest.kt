package com.arduia.expense.ui.design.toast

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.ui.JournalDetailActions
import com.arduia.expense.feature.history.ui.JournalDetailScreen
import com.arduia.expense.feature.history.ui.preview.previewJournalDetail
import com.arduia.expense.feature.loan.ui.people.PersonDetailScreen
import com.arduia.expense.feature.loan.ui.people.previewPersonDetail
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FAKE_KEYBOARD_DP
import com.arduia.expense.testing.drawBehindSystemBars
import com.arduia.expense.testing.openFakeKeyboard
import com.arduia.expense.ui.design.HomeBottomNav
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-5 R10, C9: the toast's text sits the same distance above whatever is at the bottom. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ToastPositionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var hasBar by mutableStateOf(true)
    private var hasHost = true

    private fun show(below: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxSize()) {
                    if (hasBar) below()
                    if (hasHost) ProToastHost(remember { ProToastData(ProToastKind.Problem, TEXT) }, onDismiss = {})
                }
            }
        }
        rule.mainClock.advanceTimeBy(SETTLE)
    }

    /** From the middle of the one-line bar to [floor]: half the 52dp bar and the 16dp gap. */
    private fun assertAbove(floor: Dp) {
        val text = rule.onNodeWithText(TEXT).getUnclippedBoundsInRoot()
        assertEquals((floor - 26.dp - 16.dp).value, ((text.top + text.bottom) / 2).value, 1f)
    }

    @Composable
    private fun TabBar() =
        Box(Modifier.fillMaxSize()) {
            HomeBottomNav(HomeNavTab.Home, {}, {}, Modifier.align(Alignment.BottomCenter))
        }

    private val screenBottom get() = rule.onRoot().getUnclippedBoundsInRoot().bottom

    @Test
    fun aboveTheScreenEdge() {
        show { }
        assertAbove(screenBottom)
    }

    @Test
    fun aboveTheTabBar_andDownAgainWhenItIsGone() {
        show {
            TabBar()
        }
        assertAbove(screenBottom - 72.dp)

        hasBar = false
        rule.mainClock.advanceTimeBy(SETTLE)
        assertAbove(screenBottom)
    }

    @Test
    fun aboveEditAndClose_onEntryDetail() {
        hasHost = false
        show {
            val toast = remember { ProToastData(ProToastKind.Problem, TEXT) }
            JournalDetailScreen(previewJournalDetail, JournalDetailActions(), toast = toast)
        }
        assertAbove(rule.onNode(hasText("Close") and hasClickAction()).getUnclippedBoundsInRoot().top)
    }

    @Test
    fun aboveSettleUp_onAFriend() {
        show { PersonDetailScreen(previewPersonDetail, onSettleUp = {}, onBack = {}, onEdit = {}, onInfo = {}) }
        assertAbove(rule.onNode(hasText("Settle up") and hasClickAction()).getUnclippedBoundsInRoot().top)
    }

    @Test
    fun c9_aboveTheKeyboard() {
        rule.runOnUiThread { rule.activity.drawBehindSystemBars() }
        show { }
        rule.runOnUiThread { rule.activity.openFakeKeyboard() }
        rule.mainClock.advanceTimeBy(SETTLE)
        assertAbove(screenBottom - FAKE_KEYBOARD_DP.dp)
    }

    @Test
    fun c9_theKeyboardOverThePinnedBar_decides() {
        rule.runOnUiThread { rule.activity.drawBehindSystemBars() }
        show {
            TabBar()
        }
        rule.runOnUiThread { rule.activity.openFakeKeyboard() }
        rule.mainClock.advanceTimeBy(SETTLE)
        assertAbove(screenBottom - FAKE_KEYBOARD_DP.dp)
    }

    private companion object {
        const val TEXT = "Couldn't save. Try again."
        const val SETTLE = 600L
    }
}
