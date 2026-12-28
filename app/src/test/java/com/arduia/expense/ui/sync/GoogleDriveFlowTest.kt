package com.arduia.expense.ui.sync

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.sync.DriveDeclined
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.ui.GoogleDriveFlow
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeDrivePin
import com.arduia.expense.testing.FakeDuplicates
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.verify
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the user does on the Google Drive screen (REQ-SYNC-2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class GoogleDriveFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val shown = MutableStateFlow<GoogleDriveUiState>(GoogleDriveUiState.SignedOut())
    private val declined = MutableSharedFlow<DriveDeclined>(extraBufferCapacity = 1)
    private val controller = fakeGoogleDrive(shown, declined)
    private var backs = 0

    private fun both(line: DriveLine): GoogleDriveUiState.SignedIn {
        val item = DriveItem(on = true, line = line)
        return GoogleDriveUiState.SignedIn("maya@example.com", item, item)
    }

    private fun open(state: GoogleDriveUiState = GoogleDriveUiState.SignedOut()) {
        shown.value = state
        rule.setContent {
            ProExpenseTheme {
                GoogleDriveFlow(
                    { backs++ },
                    controller = controller,
                    pin = FakeDrivePin().controller,
                    duplicates = FakeDuplicates().controller,
                )
            }
        }
    }

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    // R2, R3: a switch alone never opens Google; the choice goes along with Continue with Google.
    @Test
    fun theChoiceBeforeSigningIn_isPassedOn_andNothingHappensBefore() {
        open()
        rule.onNodeWithTag("drive-profile").assertIsOn()
        rule.onNodeWithTag("drive-records").assertIsOn()
        tap("drive-records")
        verify(exactly = 0) { controller.setRecords(any()) }
        tap("google-sign-in")
        verify(exactly = 1) { controller.signIn(keepProfile = true, keepRecords = false) }
    }

    // R3: with nothing chosen there is nothing to sign in for, and the note says what to do.
    @Test
    fun nothingChosen_waitsWithTheButton() {
        open()
        tap("drive-profile")
        tap("drive-records")
        rule.onNodeWithTag("google-sign-in").assertIsNotEnabled()
        rule.onNodeWithText("Turn on at least one to continue.").assertIsDisplayed()
        tap("drive-profile")
        rule.onNodeWithTag("google-sign-in").assertIsEnabled()
        rule.onNodeWithText("Nothing is sent before you continue.").assertIsDisplayed()
    }

    // R8: the answer belongs to the try made here; one from Your profile is not repeated.
    @Test
    fun aProblem_isShownOnlyForATryOnThisScreen() {
        open(GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.OFFLINE))
        rule.onNodeWithTag("drive-problem").assertDoesNotExist()
        tap("google-sign-in")
        shown.value = GoogleDriveUiState.SignedOut(signingIn = true)
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag("drive-problem").assertDoesNotExist()
        shown.value = GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.OFFLINE)
        rule.waitForIdle()
        rule.onNodeWithTag("drive-problem").assertIsDisplayed()
    }

    // US-SYNC-1 Scenarios 2, 4: connecting never ends without a word, and every problem says what to do.
    @Test
    fun everyProblem_isSaidOnTheScreen() {
        open()
        tap("google-sign-in")
        GoogleSignInProblem.entries.forEach { problem ->
            shown.value = GoogleDriveUiState.SignedOut(problem = problem)
            rule.waitForIdle()
            rule.onNodeWithTag("drive-problem").assertIsDisplayed()
            val isClosed = problem == GoogleSignInProblem.CLOSED
            rule.onAllNodesWithText("try again", substring = true).assertCountEquals(if (isClosed) 0 else 1)
        }
    }

    // R8: on a short screen the message would be out of sight, so it is scrolled to.
    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun aProblem_isScrolledIntoView() {
        open()
        tap("google-sign-in")
        shown.value = GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.FAILED)
        rule.waitForIdle()
        rule.onNodeWithTag("drive-problem").assertIsDisplayed()
    }

    // R4, R10: signed in, each switch acts on its own part only.
    @Test
    fun signedIn_eachSwitchActsOnItsOwnPart() {
        open(both(DriveLine.DONE).copy(autoEnabled = true))
        tap("drive-profile")
        verify(exactly = 1) { controller.setProfile(false) }
        verify(exactly = 0) { controller.setRecords(any()) }
        tap("drive-records")
        verify(exactly = 1) { controller.setRecords(false) }
        tap("drive-auto")
        verify(exactly = 1) { controller.setAuto(false) }
        tap("drive-wifi")
        verify(exactly = 1) { controller.setWifiOnly(true) }
    }

    // R10: record settings are there only while records are kept; Wi-Fi only says when automatic sync may run.
    @Test
    fun recordSettings_followRecords() {
        open(both(DriveLine.DONE).copy(autoEnabled = false))
        rule.onNodeWithTag("drive-auto").assertIsOff()
        rule.onNodeWithTag("drive-wifi").assertDoesNotExist()
        val off = DriveItem(on = false, line = DriveLine.NONE)
        shown.value = both(DriveLine.DONE).copy(records = off, hasRecordSettings = false)
        rule.waitForIdle()
        rule.onNodeWithTag("drive-auto").assertDoesNotExist()
    }

    // R7, R8, R11, R16: the one button says and does what helps now, and nothing twice.
    @Test
    fun theButton_followsTheState() {
        open(both(DriveLine.DONE))
        rule.onNodeWithTag("drive-sync").assertTextContains("Sync now")
        tap("drive-sync")
        verify(exactly = 1) { controller.syncNow() }

        rule.mainClock.autoAdvance = false
        shown.value = both(DriveLine.WORKING)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithTag("drive-sync").assertTextContains("Syncing…")
        rule.onNodeWithTag("drive-sync").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
        rule.onNodeWithTag("drive-sync").performClick()
        verify(exactly = 1) { controller.syncNow() }

        shown.value = both(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithText("Drive access is needed").assertExists()
        rule.onNodeWithTag("drive-sync").assertTextContains("Allow access")
        rule.onNodeWithTag("drive-sync").performSemanticsAction(SemanticsActions.OnClick)
        verify(exactly = 1) { controller.allowAccess() }

        shown.value = both(DriveLine.PAUSED).copy(offline = true)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithTag("drive-sync").assertTextContains("Paused · offline mode is on").assertIsNotEnabled()

        val off = DriveItem(on = false, line = DriveLine.NONE)
        shown.value = GoogleDriveUiState.SignedIn("maya@example.com", off, off)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithTag("drive-sync").assertDoesNotExist()
    }

    // R6: a no is said once, calmly.
    @Test
    fun aDeclinedPermission_saysWhatStaysOnThisPhone() {
        open(both(DriveLine.DONE))
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        declined.tryEmit(DriveDeclined.RECORDS)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithText("Records stay on this phone only. Drive access was not given.").assertExists()
    }

    // R9: removing asks first; back and Cancel change nothing and stay on the screen.
    @Test
    fun removing_asksFirst() {
        open(both(DriveLine.DONE))
        rule.onNodeWithTag("drive-remove").performScrollTo()
        tap("drive-remove")
        rule.onNodeWithText("Remove Google account?").assertIsDisplayed()
        systemBack()
        rule.onNodeWithText("Remove Google account?").assertDoesNotExist()
        tap("drive-remove")
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        verify(exactly = 0) { controller.remove() }
        assertEquals(0, backs)

        tap("drive-remove")
        rule.onNodeWithText("Remove account").performClick()
        rule.waitForIdle()
        verify(exactly = 1) { controller.remove() }
        systemBack()
        assertEquals(1, backs)
    }

    // R15: until the account is read, the screen says neither "signed out" nor "off".
    @Test
    fun notReadYet_showsNeitherSignedOutNorOff() {
        open(GoogleDriveUiState.Loading)
        listOf("google-sign-in", "drive-profile", "drive-sync", "drive-remove").forEach {
            rule.onNodeWithTag(it).assertDoesNotExist()
        }
        rule.onNodeWithText("Cloud sync").assertIsDisplayed()
    }

    // REQ-SYNC-3 R38 (C63, C64): the switch asks for the other mode, signed in or not, and connects nothing.
    @Test
    fun onlineMode_isTurnedOffAndOn_signedInOrNot() {
        open(both(DriveLine.DONE))
        rule.onNodeWithTag("cloud-online").assertIsOn()
        tap("cloud-online")
        verify(exactly = 1) { controller.setOffline(true) }

        shown.value = both(DriveLine.DONE).copy(offline = true)
        rule.waitForIdle()
        rule.onNodeWithText("Offline").assertIsDisplayed()
        rule.onNodeWithTag("cloud-online").assertIsOff()

        shown.value = GoogleDriveUiState.SignedOut(offline = true)
        rule.waitForIdle()
        rule.onNodeWithTag("cloud-online").assertIsOff()
        tap("cloud-online")
        verify(exactly = 1) { controller.setOffline(false) }
        verify(exactly = 0) { controller.signIn(any(), any()) }
        verify(exactly = 0) { controller.syncNow() }
    }

    private companion object {
        const val FRAMES_MS = 600L
    }
}
