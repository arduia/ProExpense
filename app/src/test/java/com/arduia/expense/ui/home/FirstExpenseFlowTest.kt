package com.arduia.expense.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.Result
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.theme.ProArtboard
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.arduia.expense.shared.R as SharedR

/** US-HOME-3 Scenarios 2–5 on the whole app (C1, C3, C5, C6, C8, C9, C11, C13, C22, C23): setup to first entry. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class FirstExpenseFlowTest : WholeAppTest() {
    private val title = "Your notebook is ready"
    private val button = "Try last expense"
    private val announced = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    private fun setUpAProfile(google: GoogleProfileState = GoogleProfileState.SignedOut()) {
        this.google.state.value = google
        open(setUp = false)
        waitFor("Get started")
        tap("Get started")
        waitFor("Start tracking")
        tap("Start tracking")
        waitForHome()
    }

    private fun tap(text: String) =
        rule
            .onAllNodes(hasText(text) and hasClickAction())[0]
            .performSemanticsAction(SemanticsActions.OnClick)

    private fun assertOnlyFirstDayHome() {
        rule.waitUntilDoesNotExist(hasText(title), WAIT_MILLIS)
        waitForHome()
        rule.onNodeWithText("Log your first expense").assertIsDisplayed()
        assertFalse(rule.activity.isFinishing)
    }

    private fun entries() = (runBlocking { storage.financeRecordRepository.getAll() } as Result.Success).data

    @Test
    fun c1_c9_fromThePopup_toTheFirstSavedExpense_andTheSecondIsUsual() {
        setUpAProfile()
        waitFor(title)
        rule.onNode(announced).assertExists()
        tap(button)
        rule.waitUntilDoesNotExist(hasText(title), WAIT_MILLIS)
        saveAnExpense("12.5")
        waitFor("First expense saved · $12.50 · Food")
        assertEquals(
            1_250L,
            entries()
                .single()
                .homeCurrencyMoney.amount.valueInCents,
        )
        rule.onNodeWithText(title).assertDoesNotExist()

        rule.onNodeWithContentDescription(rule.activity.getString(SharedR.string.nav_add)).performClick()
        saveAnExpense("3")
        waitFor("Expense saved · $3 · Food")
        rule.onNodeWithText("First expense saved", substring = true).assertDoesNotExist()
    }

    private fun saveAnExpense(amount: String) {
        waitFor("Next >")
        amount.forEach { rule.onNodeWithText("$it").performClick() }
        tap("Save")
    }

    @Test
    fun c5_c6_theCloseIcon_endsIt_andAnotherTabDoesNotBringItBack() {
        setUpAProfile()
        waitFor(title)
        rule.onNodeWithContentDescription("Close").performClick()
        assertOnlyFirstDayHome()
        tap("Journal")
        tap("Home")
        rule.mainClock.advanceTimeBy(5_000)
        assertOnlyFirstDayHome()
    }

    @Test
    fun c5_aTapBesideThePopup_endsIt() {
        setUpAProfile()
        waitFor(title)
        rule.mainClock.advanceTimeBy(1_000)
        rule.onRoot().performTouchInput { click(Offset(centerX, height * 0.95f)) }
        assertOnlyFirstDayHome()
    }

    @Test
    fun c5_systemBack_endsIt_andStaysInTheApp() {
        setUpAProfile()
        waitFor(title)
        back()
        assertOnlyFirstDayHome()
    }

    @Test
    fun c23_whoLooksAround_isNotInterrupted_andIsInvitedOnceBackOnHome() {
        setUpAProfile()
        tap("Journal")
        rule.mainClock.advanceTimeBy(6_000)
        rule.onNodeWithText(title).assertDoesNotExist()
        val waitedAfterReturn = millisUntilThePopup { tap("Home") }
        assertTrue("$waitedAfterReturn", waitedAfterReturn >= 3_000)
    }

    @Test
    fun c22_scrollingHome_startsTheWaitAgain() {
        setUpAProfile()
        rule.mainClock.advanceTimeBy(2_000)
        val waitedAfterScroll = millisUntilThePopup { rule.onRoot().performTouchInput { swipeUp() } }
        assertTrue("$waitedAfterScroll", waitedAfterScroll >= 3_000)
    }

    // On the test's own clock, which also runs while the app settles.
    private fun millisUntilThePopup(act: () -> Unit): Long {
        rule.onNodeWithText(title).assertDoesNotExist()
        val start = rule.mainClock.currentTime
        rule.mainClock.autoAdvance = false
        act()
        rule.mainClock.advanceTimeUntil(8_000) { rule.onAllNodes(hasText(title)).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.autoAdvance = true
        return rule.mainClock.currentTime - start
    }

    @Test
    fun c11_closingTheKeypad_leadsToTheFirstDay_withNothingSaved() {
        setUpAProfile()
        waitFor(title)
        tap(button)
        waitFor("Next >")
        back()
        assertOnlyFirstDayHome()
        assertEquals(0, entries().size)
    }

    @Test
    fun c3_whoSignedInToGoogle_seesHomeOnly() {
        setUpAProfile(GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON))
        waitFor("Log your first expense")
        rule.mainClock.advanceTimeBy(5_000)
        rule.onNodeWithText(title).assertDoesNotExist()
    }

    @Test
    fun c8_anEmptyHomeWithoutASetup_asksNothing() {
        open()
        waitForHome()
        waitFor("Log your first expense")
        rule.mainClock.advanceTimeBy(5_000)
        rule.onNodeWithText(title).assertDoesNotExist()
    }
}
