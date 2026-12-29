package com.arduia.expense.ui.onboarding

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.theme.ProArtboard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-ONB-2 in the real shell: from the profile step, with and without Google, to Home. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class GoogleSetupInTheWholeAppTest : WholeAppTest() {
    /** Drive took too long, so setup no longer waits. */
    private val slowDrive =
        GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.CHECKING, profileComing = false)
    private val recordsComing =
        GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON, ProfileCopyStatus.CHECKING)

    private fun openProfileStep(state: GoogleProfileState) {
        google.state.value = state
        open(setUp = false)
        waitFor("Get started")
        tap("Get started")
        waitFor("Start tracking")
    }

    private fun tap(text: String) =
        rule
            .onAllNodes(hasText(text) and hasClickAction())[0]
            .performSemanticsAction(SemanticsActions.OnClick)

    private fun saved() =
        runBlocking {
            FoundProfile(
                name = (storage.profileRepository.getDisplayName() as Result.Success).data,
                picture = storage.profileRepository.observePicture().first(),
                currencyCode = (storage.currencySettingsRepository.getHomeCurrency() as Result.Success).data?.code,
            )
        }

    // C1, C2 (R5, R7): Google fills the profile; it is saved only when the user starts.
    @Test
    fun signingIn_fillsTheProfile_andStartSavesIt() {
        openProfileStep(GoogleProfileState.SignedOut())
        rule.onNodeWithTag("google-card").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntilExactlyOneExists(hasTestTag("google-sign-in"), WAIT_MILLIS)
        rule.onNodeWithTag("google-sign-in").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(true to true), google.signIns)

        google.found.value = FoundProfile("Maya", ProfilePicture.Avatar(3), "EUR")
        google.state.value =
            GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.RESTORED, ProfileCopyStatus.CHECKING)
        waitFor("Hi, Maya")
        waitFor("Tracking in Euro · EUR")
        waitFor("Bringing your records back…")
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        assertEquals("", saved().name)

        tap("Start tracking")
        waitForHome()
        waitFor("Hi, Maya")
        assertEquals(FoundProfile("Maya", ProfilePicture.Avatar(3), "EUR"), saved())
        assertEquals(listOf(ProfileChoices()), google.saves)
    }

    // REQ-ONB-2 R27: the PIN page opens by itself once; back returns to the card, which still offers it.
    @Test
    fun recordsBehindAPin_openThePinPageByItself_once() {
        openProfileStep(GoogleProfileState.SignedOut())
        google.found.value = FoundProfile("Maya")
        google.state.value =
            GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.RESTORED, ProfileCopyStatus.PIN_NEEDED)
        waitFor("Enter your Drive PIN")
        back()
        rule.waitUntilDoesNotExist(hasText("Enter your Drive PIN"), WAIT_MILLIS)
        google.state.value =
            GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON, ProfileCopyStatus.PIN_NEEDED)
        rule.waitForIdle()
        rule.onNodeWithText("Enter your Drive PIN").assertDoesNotExist()
        waitFor("Your records need your Drive PIN")
        tap("Enter PIN")
        waitFor("Enter your Drive PIN")
        back()
        rule.waitUntilDoesNotExist(hasText("Enter your Drive PIN"), WAIT_MILLIS)
        rule.onNodeWithText("Hi, Maya").assertExists()
        tap("Start tracking")
        waitForHome()
        assertEquals("Maya", saved().name)
    }

    // REQ-ONB-2 R27: an open sheet is finished first.
    @Test
    fun thePinPage_waitsForAnOpenSheet() {
        openProfileStep(recordsComing)
        tap("More currencies")
        waitFor("Search currency...")
        google.state.value =
            GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON, ProfileCopyStatus.PIN_NEEDED)
        rule.waitForIdle()
        rule.onNodeWithText("Enter your Drive PIN").assertDoesNotExist()
        back()
        waitFor("Enter your Drive PIN")
    }

    // R9: nothing can be changed or saved while the profile is on its way; records alone hold nothing up.
    @Test
    fun whileTheProfileIsComing_nothingIsEditedOrStarted() {
        openProfileStep(GoogleProfileState.SignedOut())
        rule.onNode(hasSetTextAction()).performTextReplacement("Ana")
        google.state.value =
            GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.CHECKING, ProfileCopyStatus.CHECKING)
        waitFor("One moment, then you can go on")
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.onNodeWithTag("profile-name-edit").assertDoesNotExist()
        rule.onNodeWithTag("friend-picture-slot").assertIsNotEnabled()
        rule.onNode(hasText("Start tracking") and hasClickAction()).assertIsNotEnabled()

        google.state.value =
            GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.RESTORED, ProfileCopyStatus.CHECKING)
        waitFor("Bringing your records back…")
        rule.onNode(hasSetTextAction()).assertExists()
        rule.onNodeWithTag("friend-picture-slot").assertIsEnabled()
        tap("Start tracking")
        waitForHome()
        assertEquals("Ana", saved().name)
    }

    // R6a: the pencil opens a name that came from Google; what is then typed is the user's own.
    @Test
    fun aNameFromGoogle_opensWithThePencil() {
        openProfileStep(GoogleProfileState.SignedOut())
        google.found.value = FoundProfile("Maya")
        google.state.value =
            GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.RESTORED, ProfileCopyStatus.RESTORED)
        waitFor("Your data is back")
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.onNodeWithTag("profile-name-edit").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntilExactlyOneExists(hasSetTextAction(), WAIT_MILLIS)
        rule.onNode(hasSetTextAction()).performTextReplacement("May")
        google.found.value = FoundProfile("Maya T")
        waitFor("Hi, May")
        tap("Start tracking")
        waitForHome()
        assertEquals("May", saved().name)
    }

    // C4 (R6, R7): what was typed and picked stays when Google answers later.
    @Test
    fun aLateAnswer_neverReplacesTheUsersOwnChoices() {
        openProfileStep(GoogleProfileState.SignedOut())
        rule.onNode(hasSetTextAction()).performTextReplacement("Ana")
        tap("GBP")
        google.found.value = FoundProfile("Maya", ProfilePicture.None, "EUR")
        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.RESTORED)
        waitFor("Your profile is back")
        rule.onNodeWithText("Hi, Ana").assertExists()
        rule.onNodeWithText("Tracking in British Pound · GBP").assertExists()

        tap("Start tracking")
        waitForHome()
        assertEquals(FoundProfile("Ana", ProfilePicture.None, "GBP"), saved())
        assertEquals(listOf(ProfileChoices(name = true, picture = false)), google.saves)
    }

    // R24: an answer that comes after the sheet was closed brings it back; opened anew, it is clean.
    @Test
    fun aProblemAfterTheSheetWasClosed_isStillTold() {
        openProfileStep(GoogleProfileState.SignedOut())
        rule.onNodeWithTag("google-card").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntilExactlyOneExists(hasTestTag("google-sign-in"), WAIT_MILLIS)
        rule.onNodeWithTag("google-sign-in").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("Opening Google…")
        tap("Not now")
        rule.waitUntilDoesNotExist(hasTestTag("google-sign-in"), WAIT_MILLIS)

        google.state.value = GoogleProfileState.SignedOut(problem = GoogleSignInProblem.OFFLINE)
        waitFor(UNREACHABLE)
        tap("Not now")
        rule.waitUntilDoesNotExist(hasTestTag("google-sign-in"), WAIT_MILLIS)
        rule.onNodeWithTag("google-card").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntilExactlyOneExists(hasTestTag("google-sign-in"), WAIT_MILLIS)
        rule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
    }

    // R25: Home says so when the copy fails after Start tracking.
    @Test
    fun aCopyThatMissesDrive_isToldOnHome() {
        openProfileStep(slowDrive)
        tap("Start tracking")
        waitForHome()
        google.copyMissed.tryEmit(ProfileCopyStatus.FAILED)
        waitFor("Saved on this phone, but not in Google Drive. See More, Your profile.")
    }

    // C7 (R1, R10): nothing is asked for: no Google, no name.
    @Test
    fun withoutGoogleOrAName_setupStillFinishes() {
        openProfileStep(GoogleProfileState.Unavailable)
        rule.onNodeWithTag("google-card").assertDoesNotExist()
        tap("Start tracking")
        waitForHome()
        assertEquals("", saved().name)
    }

    // C9 (R5): the photo and name may arrive after Start; an empty greeting is filled, nothing else moves.
    @Test
    fun aNameArrivingAfterStart_reachesHome() {
        openProfileStep(slowDrive)
        tap("Start tracking")
        waitForHome()
        runBlocking { storage.profileRepository.fillEmpty("Maya", ProfilePicture.None) }
        google.found.value = FoundProfile("Maya")
        waitFor("Hi, Maya")
        assertEquals(CurrencyCode("USD").code, saved().currencyCode)
    }

    private companion object {
        const val UNREACHABLE =
            "Couldn’t reach Google. Nothing was changed. Check your internet or VPN, then try again."
    }
}
