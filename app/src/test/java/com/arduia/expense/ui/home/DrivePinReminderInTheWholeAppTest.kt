package com.arduia.expense.ui.home

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.Result
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.DrivePinResult
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeDrivePin
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-SYNC-3 R36, R37: the reminder on Home and in More, the way to the Drive PIN and back, and the app lock. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class DrivePinReminderInTheWholeAppTest : WholeAppTest() {
    private val item = DriveItem(on = true, line = DriveLine.DONE)
    private val synced = GoogleDriveUiState.SignedIn("maya@example.com", item, item, hasRecordSettings = true)
    private val waiting = synced.copy(records = item.copy(line = DriveLine.PIN_NEEDED), pinNeeded = true)
    private val drive = MutableStateFlow<GoogleDriveUiState>(waiting)
    private val drivePin = FakeDrivePin { drive.value = synced }

    private fun openApp(appPin: PinAuthRepository? = null) {
        val fakes =
            module {
                single { fakeGoogleDrive(drive) }
                single { drivePin.controller }
                if (appPin != null) single { appPin }
            }
        open(overrides = fakes) { profileRepository.saveProfile("Maya", null) }
    }

    private fun tap(text: String) = tap(hasText(text))

    private fun tap(matcher: SemanticsMatcher) {
        rule.onAllNodes(matcher and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun waitForTag(tag: String) = rule.waitUntilAtLeastOneExists(hasTestTag(tag), WAIT_MILLIS)

    private fun cards() = rule.onAllNodesWithTag(CARD).fetchSemanticsNodes().size

    private fun assertNoPinPage() = assertEquals(0, rule.onAllNodesWithText(PIN_PAGE).fetchSemanticsNodes().size)

    private fun leaveAndReturn() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    // C52, C53, C54: from the card to the PIN and back to Home; the right PIN takes the card away for good.
    @Test
    fun theCard_opensThePin_andBothBacksLeadHome() {
        coEvery { drivePin.pins.open(any()) } returns DrivePinResult.DONE
        openApp()
        waitForTag(CARD)
        listOf({ back() }, { tap(hasContentDescription("Back")) }).forEach { leave ->
            tap("Enter PIN")
            waitFor(PIN_PAGE)
            leave()
            rule.waitUntilDoesNotExist(hasText(PIN_PAGE), WAIT_MILLIS)
            waitForTag(CARD)
        }
        tap("Enter PIN")
        waitFor(PIN_PAGE)
        "482913".forEach { tap("$it") }
        rule.waitUntilDoesNotExist(hasText(PIN_PAGE), WAIT_MILLIS)
        waitForHome()
        assertEquals(1, drivePin.opened)
        assertEquals(0, cards())
    }

    // C56, C57, C67 (state matrix): never before the answer is read, or when there is no need.
    @Test
    fun theCard_waitsForTheAnswer() {
        drive.value = GoogleDriveUiState.Loading
        openApp()
        waitForHome()
        val steps =
            listOf(
                GoogleDriveUiState.Loading to 0,
                synced.copy(records = item.copy(line = DriveLine.WORKING)) to 0,
                waiting to 1,
                waiting.copy(records = item.copy(line = DriveLine.WORKING)) to 1,
                waiting.copy(records = item.copy(line = DriveLine.NO_CONNECTION)) to 1,
                waiting.copy(offline = true) to 0,
                waiting to 1,
                synced.copy(accessNeeded = true) to 0,
                GoogleDriveUiState.SignedOut() to 0,
            )
        rule.mainClock.autoAdvance = false
        var before = 0
        steps.forEach { (state, after) ->
            drive.value = state
            val frames =
                List(FRAMES) {
                    rule.mainClock.advanceTimeByFrame()
                    cards()
                }
            assertEquals("$state", after, frames.last())
            val seen = (listOf(before) + frames).distinct()
            assertEquals("at most one change for $state", listOf(before, after).distinct(), seen)
            before = after
        }
    }

    // C55: closed for as long as the app is open, on every tab; More still says it; the next opening shows it again.
    @Test
    fun closingTheCard_lastsUntilTheAppIsOpenedAgain() {
        openApp()
        waitForTag(CARD)
        tap(hasContentDescription("Close") and hasAnyAncestorCard())
        assertEquals(0, cards())
        tap("More")
        waitForTag(STRIP)
        tap("Home")
        waitForHome()
        assertEquals(0, cards())
        leaveAndReturn()
        waitForTag(CARD)
    }

    // C59: from More to the PIN and back to More, with one PIN page and never Cloud sync in between.
    @Test
    fun theStrip_opensThePin_andBackLeadsToMore() {
        openApp()
        waitFor("More")
        tap("More")
        waitForTag(STRIP)
        tap(hasTestTag(STRIP))
        waitFor(PIN_PAGE)
        assertEquals(1, rule.onAllNodesWithText(PIN_PAGE).fetchSemanticsNodes().size)
        back()
        waitForTag(STRIP)
        assertNoPinPage()
        assertEquals(0, rule.onAllNodesWithTag("drive-profile").fetchSemanticsNodes().size)
    }

    // R39: opened from Cloud sync there is one PIN page too, and it closes to Cloud sync.
    @Test
    fun fromCloudSync_thePinPageShowsOnce() {
        openApp()
        waitFor("More")
        tap("More")
        waitFor("Cloud sync")
        tap("Cloud sync")
        waitForTag("drive-profile")
        tap("Enter Drive PIN")
        waitFor(PIN_PAGE)
        assertEquals(1, rule.onAllNodesWithText(PIN_PAGE).fetchSemanticsNodes().size)
        back()
        waitForTag("drive-profile")
        assertNoPinPage()
    }

    // C62: the app lock covers the page; after the app PIN it is there again, and back still leads Home.
    @Test
    fun thePinPage_isBehindTheAppLock() {
        coEvery { drivePin.pins.open(any()) } coAnswers { CompletableDeferred<DrivePinResult>().await() }
        openApp(appPin)
        unlock()
        waitForTag(CARD)
        tap("Enter PIN")
        waitFor(PIN_PAGE)
        leaveAndReturn()
        waitFor("5")
        assertNoPinPage()
        assertEquals(0, cards())
        unlock()
        waitFor(PIN_PAGE)
        back()
        waitForTag(CARD)
        assertNoPinPage()
    }

    private fun hasAnyAncestorCard() = hasAnyAncestor(hasTestTag(CARD))

    private fun unlock() {
        waitFor("5")
        rule.onNodeWithTag("home_list").assertDoesNotExist()
        repeat(PIN_DIGITS) { tap("5") }
    }

    private val appPin =
        mockk<PinAuthRepository>(relaxed = true) {
            coEvery { isPinConfigured() } returns Result.Success(true)
            coEvery { verifyPin(any()) } returns Result.Success(true)
            coEvery { isStayUnlockedInBackgroundEnabled() } returns Result.Success(false)
            coEvery { isBiometricEnrolled() } returns Result.Success(false)
            coEvery { getLockoutUntilMs() } returns Result.Success(null)
            coEvery { getFailedAttemptCount() } returns Result.Success(0L)
            coEvery { resetFailedAttempts() } returns Result.Success(Unit)
        }

    private companion object {
        const val CARD = "home-drive-pin"
        const val STRIP = "cloud-sync-reminder"
        const val PIN_PAGE = "Enter your Drive PIN"
        const val PIN_DIGITS = 6
        const val FRAMES = 20
    }
}
