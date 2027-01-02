package com.arduia.expense.ui.sync

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.DrivePinResult
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.feature.sync.PinEntryPhase
import com.arduia.expense.feature.sync.RestoreProgress
import com.arduia.expense.feature.sync.ui.GoogleDriveFlow
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeDrivePin
import com.arduia.expense.testing.FakeDuplicates
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Drive PIN from the Google Drive screen: adding, changing, turning off and entering it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class DrivePinFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val item = DriveItem(on = true, line = DriveLine.DONE)
    private val on = GoogleDriveUiState.SignedIn("maya@example.com", item, item, lock = LockInfo(false, null))
    private val withPin = on.copy(lock = LockInfo(true, HINT))
    private val needsPin = on.copy(records = item.copy(line = DriveLine.PIN_NEEDED), lock = null, pinNeeded = true)
    private val shown = MutableStateFlow<GoogleDriveUiState>(on)
    private val pin = FakeDrivePin(HINT)
    private var backs = 0
    private var isSignOutOpen by mutableStateOf(false)
    private val asked = mutableListOf<() -> Unit>()

    private fun open(state: GoogleDriveUiState) {
        shown.value = state
        pin.lock.value = (state as GoogleDriveUiState.SignedIn).lock
        rule.setContent {
            ProExpenseTheme {
                GoogleDriveFlow(
                    onBack = { backs++ },
                    controller = fakeGoogleDrive(shown),
                    pin = pin.controller,
                    duplicates = FakeDuplicates().controller,
                    confirm = { asked += it },
                    onSignOut = { isSignOutOpen = true },
                    isSignOutOpen = isSignOutOpen,
                )
            }
        }
    }

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun type(digits: String) {
        digits.forEach { rule.onNodeWithText(it.toString()).performSemanticsAction(SemanticsActions.OnClick) }
        rule.waitForIdle()
    }

    private fun assertShown(text: String) = rule.onNodeWithText(text).assertIsDisplayed()

    private fun assertGone(text: String) = rule.onNodeWithText(text).assertDoesNotExist()

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun headerBack() {
        rule.onNodeWithContentDescription("Back").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    // R23: chosen, repeated, a hint; on only when Drive has it, and said so on the Google Drive screen.
    @Test
    fun adding_leadsFromTheRowToTheNote() {
        val answer = CompletableDeferred<DrivePinResult>()
        coEvery { pin.pins.change("482913", "Old locker") } coAnswers { answer.await() }
        open(on)
        tap("drive-pin")
        assertEquals("adding asks for no app PIN", 0, asked.size)
        assertShown("Choose a Drive PIN")
        type("482913")
        assertShown("Enter it again")
        type("111111")
        assertShown("PINs do not match. Try again.")
        type("482913")
        rule.onNode(hasSetTextAction()).performTextReplacement("Old locker")

        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("drive-pin-save").performSemanticsAction(SemanticsActions.OnClick)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithTag("drive-pin-save").assertTextContains("Turning on…")
        rule.onNodeWithTag("drive-pin-save").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
        rule.onNodeWithText("Drive PIN is on").assertDoesNotExist()

        answer.complete(DrivePinResult.DONE)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithText("Drive PIN is on").assertExists()
        rule.onNodeWithTag("drive-pin-save").assertDoesNotExist()
        coVerify(exactly = 1) { pin.pins.change(any(), any()) }
    }

    // R23: without a connection nothing is on, what was entered stays, and the same button tries again.
    @Test
    fun addingOffline_keepsTheEntry() {
        coEvery { pin.pins.change(any(), any()) } returns DrivePinResult.OFFLINE
        open(on)
        tap("drive-pin")
        type("482913")
        type("482913")
        rule.onNode(hasSetTextAction()).performTextReplacement("Old locker")
        tap("drive-pin-save")
        rule.onNodeWithTag("drive-pin-problem").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).assertTextContains("Old locker")
        rule.onNodeWithTag("drive-pin-save").assertTextContains("Try again")

        coEvery { pin.pins.change(any(), any()) } returns DrivePinResult.HINT_HAS_PIN
        tap("drive-pin-save")
        assertShown("The hint contains the PIN. Write something else.")
        rule.onNodeWithTag("drive-pin-save").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement("Older locker")
        assertGone("The hint contains the PIN. Write something else.")
    }

    // Both backs go one step back, and from the first step to Google Drive, never past it.
    @Test
    fun back_goesStepByStepToGoogleDrive() {
        open(on)
        listOf(::systemBack, ::headerBack).forEach { back ->
            tap("drive-pin")
            type("482913")
            type("482913")
            rule.onNode(hasSetTextAction()).assertExists()
            back()
            assertShown("Enter it again")
            back()
            assertShown("Choose a Drive PIN")
            back()
            rule.onNodeWithTag("drive-pin").assertIsDisplayed()
            assertGone("Choose a Drive PIN")
        }
        assertEquals(0, backs)
        systemBack()
        assertEquals(1, backs)
    }

    // R28: changing asks for the app's own PIN first; until then nothing opens.
    @Test
    fun changing_asksForTheAppPinFirst() {
        open(withPin)
        tap("drive-pin")
        assertGone("Change PIN")
        rule.runOnUiThread { asked.single()() }
        rule.waitForIdle()
        assertShown("Change PIN")
        systemBack()
        assertGone("Change PIN")
        assertEquals(0, backs)

        rule.runOnUiThread { asked.single()() }
        rule.waitForIdle()
        coEvery { pin.pins.changeHint("Bike lock") } returns DrivePinResult.DONE
        tap("drive-pin-hint")
        rule.onNode(hasSetTextAction()).assertTextContains(HINT)
        rule.onNode(hasSetTextAction()).performTextReplacement("Bike lock")
        tap("drive-pin-save")
        coVerify(exactly = 1) { pin.pins.changeHint("Bike lock") }
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    // R28: turning off asks first, stays open when Drive cannot be reached, and closes when it is done.
    @Test
    fun turningOff_asksFirst_andSaysWhenItDidNotWork() {
        coEvery { pin.pins.change(null, any()) } returns DrivePinResult.OFFLINE
        open(withPin)
        tap("drive-pin")
        rule.runOnUiThread { asked.single()() }
        rule.waitForIdle()
        tap("drive-pin-off")
        assertShown("Turn off the Drive PIN?")
        rule.onNodeWithText("Turn off").performClick()
        rule.waitForIdle()
        assertShown("No connection. Nothing was changed. Try again when you are online.")
        coEvery { pin.pins.change(null, any()) } returns DrivePinResult.DONE
        rule.onNodeWithText("Turn off").performClick()
        rule.waitForIdle()
        assertGone("Turn off the Drive PIN?")
    }

    // R25–R27: the button opens the question; "wrong" only after the check, then the hint; the right PIN closes it.
    @Test
    fun entering_checksBeforeItAnswers() {
        val answers = ArrayDeque(List(2) { CompletableDeferred<DrivePinResult>() })
        coEvery { pin.pins.open(any()) } coAnswers { answers.first().await().also { answers.removeFirst() } }
        open(needsPin)
        rule.onNodeWithTag("drive-sync").assertTextContains("Enter Drive PIN")
        rule.onNodeWithTag("drive-pin").assertDoesNotExist()
        tap("drive-sync")
        assertShown("It brings your records to this phone")
        assertShown("Show hint")
        assertGone(HINT)

        rule.mainClock.autoAdvance = false
        "111111".forEach { rule.onNodeWithText("$it").performSemanticsAction(SemanticsActions.OnClick) }
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithText("Checking…").assertExists()
        rule.onNodeWithText("That PIN isn’t right. Try again.").assertDoesNotExist()
        rule.onNodeWithText("1").assertIsNotEnabled()
        answers.first().complete(DrivePinResult.WRONG_PIN)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithText("That PIN isn’t right. Try again.").assertExists()
        rule.onNodeWithText(HINT).assertExists()

        "482913".forEach { rule.onNodeWithText("$it").performSemanticsAction(SemanticsActions.OnClick) }
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        answers.first().complete(DrivePinResult.DONE)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithText("Enter your Drive PIN").assertDoesNotExist()
        rule.onNodeWithTag("drive-sync").assertExists()
        assertEquals(1, pin.opened)
    }

    // R27: while waiting the keypad is off and the time is shown.
    @Test
    fun waiting_showsTheTime_andTakesNoDigit() {
        coEvery { pin.pins.waitMillis() } returns 30_000
        rule.mainClock.autoAdvance = false
        open(needsPin)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithTag("drive-sync").performSemanticsAction(SemanticsActions.OnClick)
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithTag("drive-pin-wait").assertTextContains("0:30")
        rule.onNodeWithText("1").assertIsNotEnabled()
        assertEquals(PinEntryPhase.WAITING, pin.controller.entry.value.phase)
    }

    // R29: the easy way out is told first; deleting is asked for and only then done.
    @Test
    fun forgotten_startsANewCopyOnlyAfterTheQuestion() {
        coEvery { pin.pins.startNew() } returns DrivePinResult.DONE
        open(needsPin)
        tap("drive-sync")
        rule.onNodeWithText("Forgot Drive PIN?").performClick()
        rule.waitForIdle()
        systemBack()
        coVerify(exactly = 0) { pin.pins.startNew() }
        assertShown("Enter your Drive PIN")
        rule.onNodeWithText("Forgot Drive PIN?").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Delete copy and start new").performClick()
        rule.waitForIdle()
        assertGone("Enter your Drive PIN")
        assertEquals(1, pin.opened)
        assertEquals(0, backs)
    }

    // R8, R9: one bar and no button while months arrive or the copy is moved; then the button is back.
    @Test
    fun restoringAndUpdating_haveOneIndicator() {
        rule.mainClock.autoAdvance = false
        open(on.copy(restore = RestoreProgress(emptyList(), 12)))
        val seen = mutableListOf<Boolean>()
        listOf(
            on.copy(restore = RestoreProgress(emptyList(), 12)) to "Bringing your records back…",
            on.copy(restore = RestoreProgress(listOf("2020-12"), 12)) to "December 2020 is here",
            on.copy(restore = RestoreProgress(listOf("2020-12", "2020-11"), 12)) to
                "December 2020 and November 2020 are here",
            on.copy(restore = RestoreProgress(listOf("2020-12", "2020-11", "2020-10"), 12)) to
                "October 2020 to December 2020 are here",
            on.copy(updatePercent = 40) to "Updating your copy in Drive…",
        ).forEach { (state, line) ->
            shown.value = state
            rule.mainClock.advanceTimeBy(FRAMES_MS)
            rule.onNodeWithText(line).assertExists()
            rule.onNodeWithTag("drive-sync").assertDoesNotExist()
            seen += rule.onNodeWithTag("drive-pin").fetchOrNull()
        }
        assertEquals(listOf(true, true, true, true, false), seen)
        shown.value = on
        rule.mainClock.advanceTimeBy(FRAMES_MS)
        rule.onNodeWithTag("drive-sync").assertTextContains("Sync now")
        assertFalse(rule.onNodeWithText("Updating your copy in Drive…").fetchOrNull())
    }

    private fun SemanticsNodeInteraction.fetchOrNull() = runCatching { fetchSemanticsNode() }.isSuccess

    private companion object {
        const val FRAMES_MS = 700L
        const val HINT = "Old school locker"
    }

    // REQ-ONB-2 R27: right after signing in here the PIN page opens by itself, once; back returns to Cloud sync.
    @Test
    fun signingIn_opensThePinPage_andBackClosesItForGood() {
        listOf(::systemBack, ::headerBack).forEachIndexed { index, back ->
            if (index == 0) open(on)
            shown.value = GoogleDriveUiState.SignedOut()
            rule.waitForIdle()
            tap("google-sign-in")
            shown.value = needsPin
            rule.waitForIdle()
            assertShown("Enter your Drive PIN")
            back()
            assertGone("Enter your Drive PIN")
            shown.value = needsPin.copy(autoEnabled = false)
            rule.waitForIdle()
            assertGone("Enter your Drive PIN")
            assertEquals(0, backs)
        }
    }

    @Test
    fun thePinPage_waitsForTheQuestionAboutTheAccount() {
        open(on.copy(records = item.copy(on = false, line = DriveLine.NONE), lock = null))
        tap("drive-records")
        tap("drive-sign-out")
        shown.value = needsPin
        rule.waitForIdle()
        assertGone("Enter your Drive PIN")
        isSignOutOpen = false
        rule.waitForIdle()
        assertShown("Enter your Drive PIN")
    }

    @Test
    fun aPinThatWasAlreadyNeeded_opensNothingByItself() {
        open(needsPin)
        assertGone("Enter your Drive PIN")
    }
}
