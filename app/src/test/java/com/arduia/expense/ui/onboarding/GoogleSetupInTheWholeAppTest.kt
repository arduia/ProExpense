package com.arduia.expense.ui.onboarding

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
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
    private fun openProfileStep(state: GoogleProfileState) {
        google.state.value = state
        open(setUp = false)
        waitFor("Skip")
        tap("Skip")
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
        assertEquals(listOf(true), google.signIns)

        google.found.value = FoundProfile("Maya", ProfilePicture.Avatar(3), "EUR")
        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.RESTORED)
        waitFor("Hi, Maya")
        waitFor("Tracking in Euro · EUR")
        assertEquals("", saved().name)

        tap("Start tracking")
        waitForHome()
        waitFor("Hi, Maya")
        assertEquals(FoundProfile("Maya", ProfilePicture.Avatar(3), "EUR"), saved())
        assertEquals(listOf(ProfileChoices()), google.saves)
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
        openProfileStep(GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.CHECKING))
        tap("Start tracking")
        waitForHome()
        runBlocking { storage.profileRepository.fillEmpty("Maya", ProfilePicture.None) }
        google.found.value = FoundProfile("Maya")
        waitFor("Hi, Maya")
        assertEquals(CurrencyCode("USD").code, saved().currencyCode)
    }
}
