package com.arduia.expense.ui.connect

import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.domain.Loan
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeAccountCloud
import com.arduia.expense.testing.FakeContactFiles
import com.arduia.expense.testing.FakeScanner
import com.arduia.expense.testing.FriendsPhone
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.home.testLoan
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private const val DAY = 24 * 60 * 60 * 1000L

/** REQ-PRD-5 R21-R37 in the real shell, with real keys, codes and records; only the camera is a fake. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class ConnectInTheWholeAppTest : WholeAppTest() {
    private val scanner = FakeScanner()
    private val files = FakeContactFiles(File("contact"))
    private val ken by lazy { FriendsPhone(context, "Ken") }

    private fun start(
        name: String? = "Maya",
        pin: PinAuthRepository? = null,
        seed: suspend ProExpenseStorage.() -> Unit = {},
    ) {
        val fakes =
            module {
                factory<CodeScanner> { scanner }
                factory<ContactFiles> { files }
                single<AccountCloud> { FakeAccountCloud() }
                if (pin != null) single { pin }
            }
        open(overrides = fakes) {
            if (name != null) profileRepository.saveProfile(name, null)
            seed()
        }
    }

    private suspend fun ProExpenseStorage.loanTo(name: String) {
        loanRepository.upsert(testLoan("loan-$name", name))
    }

    private fun tap(matcher: SemanticsMatcher) {
        rule.waitUntilAtLeastOneExists(matcher and hasClickAction(), WAIT_MILLIS)
        rule.onAllNodes(matcher and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun tap(tag: String) = tap(hasTestTag(tag))

    private fun waitForTag(tag: String) = rule.waitUntilAtLeastOneExists(hasTestTag(tag), WAIT_MILLIS)

    private fun openFriends() {
        waitForHome()
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Friends.name)).performClick()
        waitForTag("friends-code")
    }

    private fun openCode() {
        openFriends()
        tap("friends-code")
        waitForTag("code-scan")
    }

    /** Scans [phone] from Your code and connects with who is offered. */
    private fun connectWith(phone: FriendsPhone) {
        scanner.answer = phone.code()
        tap("code-scan")
        tap("connect")
        waitFor("Almost connected")
    }

    private fun friends(): List<Friend> = runBlocking { (storage.friendRepository.getAll() as Result.Success).data }

    private fun showsTheLoan() = rule.onAllNodes(hasText("$45", substring = true)).fetchSemanticsNodes().isNotEmpty()

    private fun loans(): List<Loan> = runBlocking { (storage.loanRepository.getAll() as Result.Success).data }

    private fun pin(): PinAuthRepository =
        mockk<PinAuthRepository>(relaxed = true) {
            coEvery { isPinConfigured() } returns Result.Success(true)
            coEvery { verifyPin(any()) } returns Result.Success(true)
            coEvery { isStayUnlockedInBackgroundEnabled() } returns Result.Success(false)
            coEvery { isBiometricEnrolled() } returns Result.Success(false)
            coEvery { getLockoutUntilMs() } returns Result.Success(null)
            coEvery { getFailedAttemptCount() } returns Result.Success(0L)
            coEvery { resetFailedAttempts() } returns Result.Success(Unit)
        }

    private fun unlock() {
        waitFor("5")
        repeat(6) { rule.onAllNodes(hasText("5") and hasClickAction())[0].performClick() }
        rule.waitForIdle()
    }

    private fun isGone(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty()

    // C25, C28, C30 (R24, R26): Ken keeps his loan, and the app says "Waiting" until he scanned back.
    @Test
    fun aSavedFriendIsConnected_andWaits_untilTheyScannedBack() {
        start { loanTo("Ken") }
        openCode()
        scanner.answer = ken.code()
        tap("code-scan")
        waitFor("This is Ken’s own code")
        rule.onNodeWithTag("connect-saved").assertExists()
        rule.onNodeWithText("1 loan").assertExists()
        tap("connect")
        waitFor("Now let Ken scan you")
        tap("almost-done")
        waitFor("Waiting for Ken")
        assertTrue(showsTheLoan())
        assertEquals("Ken" to 4, friends().single().let { it.name to it.avatarIndex })

        tap(hasText("Show code"))
        tap("almost-scanned")
        tap("almost-done")
        waitFor("Connected")
        assertTrue(isGone("Waiting for Ken"))

        // Your code and Connect are done with: back leads to Friends, then Home.
        back()
        waitForTag("friends-code")
        back()
        waitForHome()
    }

    // C29, C32 (R25, R27): another account called Ken is never mixed up with the first.
    @Test
    fun anotherKen_isSaid_andBecomesASecondFriend() {
        start { loanTo("Ken") }
        openCode()
        connectWith(ken)
        tap("almost-done")
        back()
        tap("friends-code")
        scanner.answer = FriendsPhone(context, "Ken", avatarIndex = 1).code()
        tap("code-scan")
        waitFor("This is another Ken")
        rule.onNodeWithTag("connect-saved").assertDoesNotExist()
        rule.onNodeWithText("Connect as a new friend").assertExists()
        tap("connect")
        waitFor("Now let Ken scan you")
        assertEquals(listOf("Ken", "Ken"), friends().map { it.name })
        assertEquals(2, friends().map { it.key }.distinct().size)
        tap("almost-done")
        waitFor("Waiting for Ken")
        assertFalse(showsTheLoan())
    }

    // C41 (R33): the loan is for the Ken who was chosen, and nobody is chosen for the user.
    @Test
    fun aLoanForOneOfTwoKens_waitsForTheChoice() {
        start()
        openCode()
        connectWith(ken)
        tap("almost-done")
        back()
        tap("friends-code")
        connectWith(FriendsPhone(context, "Ken", avatarIndex = 1))
        tap("almost-done")
        back()
        back()
        waitForHome()
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Debt.name)).performClick()
        tap(hasText("New loan") or hasContentDescription("New loan"))
        waitForTag("friend-field-input")
        rule.onNodeWithTag("friend-field-input").performTextInput("Ken")
        waitFor("Two friends are called Ken. Choose one.")
        assertEquals(2, rule.onAllNodes(hasText("Connected ", substring = true)).fetchSemanticsNodes().size)
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("20")
        rule.onNodeWithText("Save record").assertIsNotEnabled()
        rule.onAllNodes(hasTestTag("friend-suggestion"))[1].performClick()
        rule.onNodeWithText("Save record").assertIsEnabled()
        tap(hasText("Save record"))
        rule.waitUntil(WAIT_MILLIS) { loans().isNotEmpty() }
        val loan = loans().single()
        assertEquals("Ken", loan.personName)
        assertEquals(1, friends().count { it.key == loan.personKey })
    }

    // C27, C43 (R23, R34): refused with the reason, and nothing was saved.
    @Test
    fun codesThatAreNoUse_areRefused_andSaveNothing() {
        start()
        openCode()
        scanner.answer = ScanResult.Scanned("https://example.com")
        tap("code-scan")
        waitFor("This code can’t be trusted")
        scanner.answer = FriendsPhone(context, "Ken") { System.currentTimeMillis() - DAY }.code()
        tap(hasText("Scan again"))
        waitFor("This code is too old")
        tap(hasText("Close"))
        waitForTag("code-scan")
        assertTrue(friends().isEmpty())
    }

    // C44 (R35): a friend would see nobody, so the name comes first; "Not now" leaves again.
    @Test
    fun withoutAName_itIsAskedFor_beforeTheCode() {
        start(name = null)
        openFriends()
        tap("friends-code")
        waitFor("Add your name")
        tap(hasText("Not now"))
        waitForTag("friends-code")
        tap("friends-code")
        waitFor("Add your name")
        rule.onNodeWithTag("code-name-save").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextInput("Maya")
        rule.onNodeWithTag("code-name-save").assertIsEnabled()
        tap("code-name-save")
        rule.waitUntil(WAIT_MILLIS) { isGone("Add your name") }
        rule.onNodeWithText("Maya").assertIsDisplayed()
        assertEquals(Result.Success("Maya"), runBlocking { storage.profileRepository.getDisplayName() })
    }

    // C31, C40 (R22, R27): a file says it is one, and scanning the friend later makes it certain.
    @Test
    fun aFileFromAnotherApp_connects_andIsMadeCertainByScanning() {
        start()
        waitForHome()
        files.incoming = ken.file()
        pendingContact = Uri.parse("content://chat.app/Ken.proexpense")
        waitFor("Did Ken send you this?")
        tap("connect")
        tap("almost-scanned")
        tap("almost-done")
        waitFor("Connected from a file")
        scanner.answer = ken.code()
        tap(hasText("Scan"))
        waitFor("You are already connected")
        tap(hasText("Open Ken"))
        waitFor("This is Ken. Checked by the app")
        back()
        waitForTag("friends-code")
    }

    @Test
    fun anOldFile_isRefused() {
        start()
        waitForHome()
        files.incoming = FriendsPhone(context, "Ken") { System.currentTimeMillis() - 8 * DAY }.file()
        pendingContact = Uri.parse("content://chat.app/Ken.proexpense")
        waitFor("This file is too old")
        tap(hasText("Close"))
        waitForTag("friends-code")
        assertTrue(friends().isEmpty())
    }

    // R31: nothing of a friend shows before the PIN, and the file is not even read.
    @Test
    fun aFile_waitsForThePin() {
        files.incoming = ken.file()
        files.gate = CompletableDeferred()
        pendingContact = Uri.parse("content://chat.app/Ken.proexpense")
        start(pin = pin())
        waitFor("5")
        rule.mainClock.advanceTimeBy(2_000)
        assertTrue(rule.onAllNodes(hasText("Ken", substring = true)).fetchSemanticsNodes().isEmpty())
        unlock()
        waitFor("Opening Ken’s file")
        files.gate?.complete(Unit)
        waitFor("Did Ken send you this?")
    }

    // R31: Google's scanner sends the app to the background, which locks it; what was scanned is there after the PIN.
    @Test
    fun scanningLocksTheApp_andTheResultWaitsForThePin() {
        start(pin = pin())
        unlock()
        openCode()
        scanner.answer = ken.code()
        scanner.gate = CompletableDeferred()
        tap("code-scan")
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        scanner.gate?.complete(Unit)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitFor("5")
        rule.mainClock.advanceTimeBy(2_000)
        assertTrue(rule.onAllNodes(hasText("Ken", substring = true)).fetchSemanticsNodes().isEmpty())
        unlock()
        waitFor("This is Ken’s own code")
        back()
        waitForTag("code-scan")
    }

    // C45-C47 (R29, R36, R37): out of the way, nothing is lost, and it comes back without a scan.
    @Test
    fun endingAConnection_isFoundOnlyInEditInfo_andCanBeTakenBack() {
        start { loanTo("Ken") }
        openCode()
        connectWith(ken)
        tap("almost-scanned")
        tap("almost-done")
        waitFor("Connected")
        val before = friends().single()

        tap("friend-connection")
        waitFor("Together so far")
        assertTrue(isGone("End connection"))
        tap("connection-details-done")
        tap("friend-edit")
        waitForTag("friend-info-stays")
        rule.onNodeWithTag("friend-delete").assertDoesNotExist()
        assertTrue(isGone("End connection"))
        tap("friend-connection-open")
        tap("connection-end")
        waitFor("End the connection with Ken?")
        back()
        rule.waitUntil(WAIT_MILLIS) { isGone("End the connection with Ken?") }
        rule.onNodeWithTag("connection-end").assertExists()
        tap("connection-end")
        tap("connection-end-yes")
        waitFor("Connection ended")
        assertTrue(showsTheLoan())
        tap(hasText("Connect again"))
        waitFor("This is Ken. Checked by the app")
        assertEquals(before, friends().single())
    }

    // A file chosen with Send is ready on the sheet; that it arrived is never claimed.
    @Test
    fun sending_preparesTheFile_once() {
        start()
        openCode()
        tap("code-send")
        waitFor("Maya.proexpense")
        assertEquals(listOf("Maya"), files.written)
        tap("send-choose")
        files.onChosen?.let { rule.runOnUiThread(it) }
        rule.waitUntil(WAIT_MILLIS) { isGone("Maya.proexpense") }
        rule.onNodeWithTag("code-scan").assertExists()
        assertFalse(files.onChosen == null)
    }
}
