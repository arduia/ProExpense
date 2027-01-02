package com.arduia.expense.ui.more

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.AccountKept
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.Result
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeAccountCloud
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-MORE-3 in the real shell: what ExpenseApp itself wires around the name and picture on Your account. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ProfileInTheWholeAppTest : WholeAppTest() {
    private fun openAccount() {
        waitFor("More")
        tap(hasText("More"))
        waitForLabel("Open your account, Maya")
        tap(hasContentDescription("Open your account, Maya"))
        waitForLabel(EDIT)
    }

    private fun openProfileAndType(name: String) {
        openAccount()
        tap(hasContentDescription(EDIT))
        rule.waitUntilAtLeastOneExists(hasSetTextAction(), WAIT_MILLIS)
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        waitFor(name)
    }

    private fun tap(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)

    private fun waitForLabel(label: String) = rule.waitUntilAtLeastOneExists(hasContentDescription(label), WAIT_MILLIS)

    private fun unlock() {
        waitFor("5")
        rule.onNodeWithTag("home_list").assertDoesNotExist()
        rule.onNodeWithTag("profile-save").assertDoesNotExist()
        repeat(PIN_DIGITS) { tap(hasText("5")) }
    }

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

    private fun leaveAndReturn() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    private fun openWithGoogleDrive() {
        val item = DriveItem(on = true, line = DriveLine.DONE)
        val shown = MutableStateFlow<GoogleDriveUiState>(GoogleDriveUiState.SignedIn("maya@example.com", item, item))
        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON)
        val fakes =
            module {
                single { pin }
                single { fakeGoogleDrive(shown) }
                single<AccountCloud> { FakeAccountCloud().apply { kept.value = AccountKept.SAVED } }
            }
        open(overrides = fakes) { profileRepository.saveProfile("Maya", null) }
        unlock()
    }

    private fun waitForDrive() = rule.waitUntilAtLeastOneExists(hasTestTag("drive-profile"), WAIT_MILLIS)

    private fun leaveAndUnlockOnDrive() {
        waitForDrive()
        leaveAndReturn()
        waitFor("5")
        rule.onNodeWithTag("drive-profile").assertDoesNotExist()
        unlock()
        waitForDrive()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    }

    // C10 (REQ-SYNC-2 R1): the lock covers Cloud sync; after the PIN it is there, and back finds Your account.
    @Test
    fun cloudSyncOverYourAccount_isBehindTheLock_andBackLeadsToYourAccount() {
        openWithGoogleDrive()
        openAccount()
        rule.waitUntilAtLeastOneExists(hasTestTag("account-kept") and hasClickAction(), WAIT_MILLIS)
        rule.onNodeWithTag("account-kept").performSemanticsAction(SemanticsActions.OnClick)
        leaveAndUnlockOnDrive()
        waitForLabel(EDIT)
    }

    @Test
    fun googleDriveFromMore_isBehindTheLock_andBackLeadsToMore() {
        openWithGoogleDrive()
        waitFor("More")
        tap(hasText("More"))
        waitFor("Cloud sync")
        tap(hasText("Cloud sync"))
        leaveAndUnlockOnDrive()
        waitForLabel("Open your account, Maya")
        rule.onNodeWithTag("profile-save").assertDoesNotExist()
    }

    @Test
    fun aTappedNotification_leavesGoogleDrive() {
        openWithGoogleDrive()
        waitFor("More")
        tap(hasText("More"))
        waitFor("Cloud sync")
        tap(hasText("Cloud sync"))
        waitForDrive()

        pendingDestination = NotificationDestination.Home
        waitForHome()

        tap(hasText("More"))
        waitForLabel("Open your account, Maya")
        rule.onNodeWithTag("drive-profile").assertDoesNotExist()
    }

    // C13 (R7, R10): leaving the app locks it; after the PIN the page and the typed name are back.
    @Test
    fun c13_leavingTheApp_locksIt_andTheEditsAreThereAfterThePin() {
        open(overrides = module { single { pin } }) { profileRepository.saveProfile("Maya", null) }
        unlock()
        openProfileAndType("Lin")

        leaveAndReturn()
        unlock()

        waitFor("Lin")
        tap(hasText("Save"))
        waitForLabel(EDIT)
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitForLabel("Open your account, Lin")
        tap(hasText("Home"))
        waitForHome()
        waitFor("Hi, Lin")
    }

    // R6: a tapped notification moves to another tab; the edits are dropped, as back does.
    @Test
    fun aTappedNotification_leavesTheProfile_andDropsTheEdits() {
        open { profileRepository.saveProfile("Maya", null) }
        openProfileAndType("Lin")

        pendingDestination = NotificationDestination.Home
        waitForHome()

        tap(hasText("More"))
        waitForLabel("Open your account, Maya")
        rule.onNodeWithTag("profile-save").assertDoesNotExist()
    }

    private companion object {
        const val PIN_DIGITS = 6
        const val EDIT = "Edit your name"
    }
}
