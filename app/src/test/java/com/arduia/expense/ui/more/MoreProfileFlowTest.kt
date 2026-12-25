package com.arduia.expense.ui.more

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeGoogleProfile
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/** REQ-MORE-3: from the corner of More to Your profile and back, on the real [MoreFlow]. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreProfileFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val repo = FakeProfileRepository()
    private val google = FakeGoogleProfile()
    private var locked by mutableStateOf(false)
    private var homeName = "Maya"
    private lateinit var editor: ProfileEditor

    /** The shape of ExpenseApp: the editor above the gate, More replaced by the PIN lock. */
    private fun show(name: String = "Maya") {
        repo.name = name
        homeName = name
        rule.setContent {
            KoinApplication(application = { modules(moreFlowTestModule(repo, google)) }) {
                ProExpenseTheme {
                    editor = rememberProfileEditor()
                    if (!locked) {
                        MoreFlow(
                            features = FeatureUiRegistry(),
                            selectedTab = HomeNavTab.More,
                            onTabSelected = { error("must stay on More") },
                            onAddClick = {},
                            onLoanClick = {},
                            onSharedClick = {},
                            pinConfigured = false,
                            initialDisplayName = homeName,
                            onDisplayNameChanged = { homeName = it },
                            profileEditor = editor,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun tapText(text: String) = rule.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)

    private fun tapLabel(label: String) {
        rule.onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun openProfile(name: String = "Maya") = tapLabel("Open your profile, $name")

    private fun type(name: String) = rule.onNode(hasSetTextAction()).performTextReplacement(name)

    // REQ-ONB-2 C1, C5 (R2, R3): the sheet explains first; back closes it, then the page; a yes is passed on as chosen.
    @Test
    fun googleSheet_opensFromTheCard_backClosesIt_andSignInCarriesTheChoice() {
        google.state.value = GoogleProfileState.SignedOut()
        show()
        openProfile()
        rule.onNodeWithTag("google-card").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithTag("google-sign-in").assertIsEnabled()
        systemBack()
        rule.onNodeWithTag("google-sign-in").assertDoesNotExist()
        rule.onNodeWithTag("profile-save").assertIsDisplayed()

        rule.onNodeWithTag("google-card").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithTag("google-keep-copy").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithTag("google-sign-in").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(false), google.signIns)
        rule.waitForIdle()
        rule.onNodeWithTag("google-sign-in").assertIsNotEnabled()

        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.OFF)
        rule.waitForIdle()
        rule.onNodeWithTag("google-sign-in").assertDoesNotExist()
        tapText("Turn on")
        assertEquals(1, google.turnedOn)
    }

    // REQ-ONB-2 C14 (R14): removing asks first; back and Cancel change nothing.
    @Test
    fun removingTheAccount_asksFirst() {
        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON)
        show()
        openProfile()
        rule.onNodeWithTag("google-remove").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Remove Google account?").assertIsDisplayed()
        systemBack()
        rule.onNodeWithText("Remove Google account?").assertDoesNotExist()
        assertTrue(google.state.value is GoogleProfileState.SignedIn)

        rule.onNodeWithTag("google-remove").performSemanticsAction(SemanticsActions.OnClick)
        tapText("Remove account")
        rule.waitForIdle()
        assertEquals(GoogleProfileState.SignedOut(), google.state.value)
        assertEquals("Maya", repo.name)
    }

    // REQ-ONB-2 C10 (R8): a saved change reaches the copy, with what the user changed.
    @Test
    fun savingTheProfile_updatesTheCopy() {
        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON)
        show()
        openProfile()
        type("Lin")
        rule.onNodeWithTag("profile-save").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertEquals(listOf(ProfileChoices(name = true, picture = false)), google.saves)
    }

    // C1, C2 (R1, R4, R8)
    @Test
    fun c1_c2_changedName_showsInTheCorner_andIsHandedToHome() {
        show()
        openProfile()
        rule.onNodeWithTag("profile-save").assertIsNotEnabled()
        type("Lin")
        rule.onNodeWithText("Hi, Lin").assertIsDisplayed()
        rule.onNodeWithTag("profile-save").assertIsEnabled()
        tapText("Save")
        rule.waitForIdle()

        rule.onNodeWithContentDescription("Open your profile, Lin").assertIsDisplayed()
        rule.onNodeWithText("Profile saved").assertIsDisplayed()
        assertEquals("Lin", homeName)
        assertEquals("Lin", repo.name)
    }

    // C4 (R3, R8)
    @Test
    fun c4_withoutAName_theCornerStillOpens_andTheGreetingIsNeutral() {
        show(name = "")
        tapLabel("Open your profile")
        rule.onNodeWithText("Hi there").assertIsDisplayed()
        rule.onNodeWithText("Your name").assertIsDisplayed()
    }

    // C7 (R6): both backs reach More, where it was left, and change nothing.
    @Test
    fun c7_backReturnsToMore_atTheSamePlace_withoutSaving() {
        show()
        rule.onNodeWithText("App version").performScrollTo()
        rule.waitForIdle()
        val before = rule.onNodeWithText("App version").fetchSemanticsNode().positionInRoot
        openProfile()
        type("Lin")
        systemBack()
        rule.onNodeWithContentDescription("Open your profile, Maya").assertIsDisplayed()
        assertEquals(before, rule.onNodeWithText("App version").fetchSemanticsNode().positionInRoot)

        openProfile()
        rule.onNodeWithText("Hi, Maya").assertIsDisplayed()
        tapLabel("Back")
        rule.onNodeWithContentDescription("Open your profile, Maya").assertIsDisplayed()
        assertEquals(0, repo.saves)
    }

    // C12 (R6): with the sheet open, back closes only the sheet.
    @Test
    fun c12_backClosesTheSheetFirst_andKeepsTheEdits() {
        show()
        openProfile()
        type("Lin")
        tapLabel("Change your picture")
        rule.onNodeWithText("Your picture").assertIsDisplayed()
        systemBack()
        rule.onNodeWithText("Your picture").assertDoesNotExist()
        rule.onNodeWithText("Hi, Lin").assertIsDisplayed()
    }

    // C13 (R7, R10): the lock replaces More while a photo is prepared; the name and the photo survive it.
    @Test
    fun c13_theLockKeepsTheDraft_andAPhotoFinishedBehindIt() {
        show()
        openProfile()
        type("Lin")
        val read = CompletableDeferred<PhotoResult>()
        rule.runOnUiThread { editor.photoPicked { read.await() } }
        locked = true
        rule.waitForIdle()
        rule.onNodeWithTag("profile-save").assertDoesNotExist()
        val jpeg =
            ByteArrayOutputStream()
                .also {
                    Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
                }.toByteArray()
        read.complete(PhotoResult.Ready(jpeg))
        rule.waitUntil { !editor.state.value.processing }
        locked = false
        rule.waitForIdle()

        rule.onNodeWithText("Hi, Lin").assertIsDisplayed()
        assertNotNull(editor.state.value.picture.photo)
        tapText("Save")
        rule.waitForIdle()
        assertArrayEquals(jpeg, (repo.picture.value as ProfilePicture.Photo).jpeg)
        rule.onNodeWithContentDescription("Open your profile, Lin").assertIsDisplayed()
    }

    // C10 (R8): a stored photo that cannot be read falls back to the initial.
    @Test
    fun c10_anUnreadableStoredPhoto_showsTheInitial() {
        repo.picture.value = ProfilePicture.Photo(byteArrayOf(1, 2, 3))
        show()
        assertTrue(editor.state.value.savedPicture.isEmpty)
        rule.onNodeWithContentDescription("Open your profile, Maya").assertIsDisplayed()
    }

    // State matrix, save → More: frame by frame, the corner never names the old profile.
    @Test
    fun save_neverShowsTheOldProfileOnMore() {
        show()
        openProfile()
        type("Lin")
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        tapText("Save")
        var sawMore = false
        repeat(40) {
            rule.mainClock.advanceTimeByFrame()
            val labels =
                rule
                    .onAllNodes(isRoot(), useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .flatMap { root -> root.allDescriptions() }
            assertFalse("frame $it: $labels", "Open your profile, Maya" in labels)
            sawMore = sawMore || "Open your profile, Lin" in labels
        }
        rule.mainClock.autoAdvance = true
        assertTrue(sawMore)
    }

    private fun androidx.compose.ui.semantics.SemanticsNode.allDescriptions(): List<String> =
        config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + children.flatMap { it.allDescriptions() }
}
