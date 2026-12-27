package com.arduia.expense.ui.more

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-MORE-4 on the whole app: where each sheet opens from, where back leads, and what the lock keeps. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class CalendarStartNavigationTest : WholeAppTest() {
    private val pin =
        mockk<PinAuthRepository>(relaxed = true) {
            coEvery { isPinConfigured() } returns Result.Success(true)
            coEvery { verifyPin(any()) } returns Result.Success(true)
            coEvery { isStayUnlockedInBackgroundEnabled() } returns Result.Success(false)
            coEvery { isBiometricEnrolled() } returns Result.Success(false)
            coEvery { getLockoutUntilMs() } returns Result.Success(null)
            coEvery { getFailedAttemptCount() } returns Result.Success(0L)
            coEvery { resetFailedAttempts() } returns Result.Success(Unit)
        }

    // By its action, not its place: with a PIN set the More list is longer than the window.
    private fun tap(text: String) {
        rule.onAllNodes(hasText(text) and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun shown(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun openMore() {
        waitForHome()
        tap("More")
        waitFor("Month starts on")
    }

    private fun assertSheetIsOpen() =
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithContentDescription("Day 31").fetchSemanticsNodes().isNotEmpty()
        }

    private fun assertSheetIsClosed() =
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithContentDescription("Day 31").fetchSemanticsNodes().isEmpty()
        }

    private fun choice() = runBlocking { storage.calendarStartRepository.observe().first() }

    @Test
    fun fromMore_bothBacksCloseTheSheetFirst_andMoreIsStillThere() {
        open()
        openMore()
        listOf(::back, { rule.onNodeWithContentDescription("Close").performClick() }).forEach { close ->
            tap("Month starts on")
            assertSheetIsOpen()
            close()
            assertSheetIsClosed()
            rule.onNodeWithText("Monthly budget").assertIsDisplayed()
        }
        tap("Week starts on")
        waitFor("Phone’s region")
        back()
        rule.waitUntil(WAIT_MILLIS) { shown("Phone’s region") == 0 }
        rule.onNodeWithText("Monthly budget").assertIsDisplayed()
        // Root rule: More → Home.
        back()
        waitForHome()
    }

    // R1, R6: the row, and Home without a restart, show what was chosen.
    @Test
    fun aSavedChoice_isInItsRow_andOnHome() {
        open { budgetRepository.setMonthlyBudget(Money(Amount(140_000), CurrencyCode("USD"))) }
        openMore()
        tap("Week starts on")
        tap("Saturday")
        rule.waitUntil(WAIT_MILLIS) { shown("Phone’s region") == 0 && shown("Saturday") == 1 }
        tap("Month starts on")
        assertSheetIsOpen()
        rule.onNodeWithContentDescription("Day 15").performClick()
        tap("Save")
        assertSheetIsClosed()
        waitFor("Day 15")
        assertEquals(15, choice().monthDay)
        tap("Home")
        rule.waitUntilAtLeastOneExists(hasText(" 15 – ", substring = true), WAIT_MILLIS)
    }

    // The budget opens from More and from Home; the sheet stands above it and back returns to it.
    @Test
    fun fromMonthlyBudget_backReturnsToTheBudget_thenToWhereItWasOpened() {
        open { budgetRepository.setMonthlyBudget(Money(Amount(140_000), CurrencyCode("USD"))) }
        openMore()
        tap("Monthly budget")
        waitFor("Edit budget")
        tap("Month starts on")
        assertSheetIsOpen()
        back()
        assertSheetIsClosed()
        rule.onNodeWithText("Edit budget").assertIsDisplayed()
        back()
        waitFor("Week starts on")
        back()
        waitForHome()

        rule.onNodeWithText("Left for you").performClick()
        waitFor("Edit budget")
        tap("Month starts on")
        assertSheetIsOpen()
        rule.onNodeWithContentDescription("Day 15").performClick()
        tap("Save")
        assertSheetIsClosed()
        rule.onNodeWithText("Edit budget").assertIsDisplayed()
        waitFor("Resets automatically on day 15 of each month")
        back()
        waitForHome()
    }

    // The lock covers the sheet, and a day picked but not saved is there after it.
    @Test
    fun theLock_coversTheSheet_andKeepsThePick() {
        open(overrides = module { single { pin } })
        unlock()
        openMore()
        tap("Month starts on")
        assertSheetIsOpen()
        rule.onNodeWithContentDescription("Day 15").performClick()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitUntil(WAIT_MILLIS) { shown("5") > 0 && shown("Month starts on") == 0 }
        assertSheetIsClosed()
        unlock()
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithContentDescription("Day 15").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithContentDescription("Day 15").assertIsSelected()
        assertEquals(1, choice().monthDay)
    }

    private fun unlock() {
        waitFor("5")
        repeat(PIN_DIGITS) {
            rule.onNodeWithText("5").performClick()
            rule.waitForIdle()
        }
    }

    private companion object {
        const val PIN_DIGITS = 6
    }
}
