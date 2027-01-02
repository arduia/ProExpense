package com.arduia.expense.ui.more

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.loan.photo.PickedPhoto
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeGoogleProfile
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.account.rememberAccountPages
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.sampleCropPhoto
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/** REQ-MORE-3: from the corner of More to Your account, and changing name and picture there, on the real [MoreFlow]. */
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

    /** The shape of ExpenseApp: the editor and the page above the gate, More replaced by the PIN lock. */
    private fun show(name: String = "Maya") {
        repo.name = name
        homeName = name
        rule.setContent {
            KoinApplication(application = { modules(moreFlowTestModule(repo, google)) }) {
                ProExpenseTheme {
                    editor = rememberProfileEditor()
                    val pages = rememberAccountPages()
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
                            account = AccountInMore(pages),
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

    private fun openAccount(name: String = "Maya") = tapLabel("Open your account, $name")

    private fun openName() {
        openAccount()
        editName()
    }

    private fun editName() = tapTag("account-name-edit")

    private fun tapTag(tag: String) {
        rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun assertField(name: String) = rule.onNode(hasSetTextAction()).assertTextContains(name)

    private fun type(name: String) = rule.onNode(hasSetTextAction()).performTextReplacement(name)

    // REQ-ONB-2 C1, C5 (R2, R3): the sheet explains first; back closes it, then the page; a yes is passed on as chosen.
    @Test
    fun googleSheet_opensFromYourAccount_backClosesIt_andSignInCarriesTheChoice() {
        google.state.value = GoogleProfileState.SignedOut()
        show()
        openAccount()
        rule.onNodeWithTag("account-sign-in").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithTag("google-sign-in").assertIsEnabled()
        systemBack()
        rule.onNodeWithTag("google-sign-in").assertDoesNotExist()
        rule.onNodeWithTag("account-name-edit").assertIsDisplayed()

        rule.onNodeWithTag("account-sign-in").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithTag("drive-records").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithTag("google-sign-in").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(true to false), google.signIns)
        rule.waitForIdle()
        rule.onNodeWithTag("google-sign-in").assertIsNotEnabled()

        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.OFF)
        rule.waitForIdle()
        rule.onNodeWithTag("google-sign-in").assertDoesNotExist()
    }

    // REQ-ONB-2 C10 (R8): a saved change reaches the copy, with what the user changed.
    @Test
    fun savingTheProfile_updatesTheCopy() {
        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON)
        show()
        openName()
        type("Lin")
        tapTag("profile-save")
        assertEquals(listOf(ProfileChoices(name = true, picture = false)), google.saves)
        rule.runOnUiThread { editor.pickAvatar(3) }
        rule.waitForIdle()
        assertEquals(ProfileChoices(name = false, picture = true), google.saves.last())
    }

    // C1, C2 (R1, R2, R4, R8): one page; the pencil opens the name in place, ready to type.
    @Test
    fun c1_c2_changedName_showsOnThePage_inTheCorner_andIsHandedToHome() {
        show()
        openName()
        rule.onNodeWithText("Your account").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).assertIsFocused()
        rule.onNodeWithTag("profile-save").assertIsNotEnabled()
        type("Lin")
        rule.onNodeWithTag("profile-save").assertIsEnabled()
        tapText("Save")
        rule.waitForIdle()

        rule.onNodeWithTag("profile-save").assertDoesNotExist()
        rule.onNodeWithText("Your account").assertIsDisplayed()
        rule.onNodeWithText("Lin").assertIsDisplayed()
        rule.onNodeWithText("Profile saved").assertIsDisplayed()
        systemBack()
        rule.onNodeWithContentDescription("Open your account, Lin").assertIsDisplayed()
        assertEquals("Lin", homeName)
        assertEquals("Lin", repo.name)
    }

    // C4 (R3, R8)
    @Test
    fun c4_withoutAName_theCornerStillOpens_andTheFieldIsEmpty() {
        show(name = "")
        tapLabel("Open your account")
        rule.onNodeWithText("No name yet").assertIsDisplayed()
        editName()
        rule.onNodeWithText("Your name").assertIsDisplayed()
    }

    // C7 (R6): back leaves the name, then the page, then More is where it was; nothing is changed.
    @Test
    fun c7_backLeavesTheName_thenThePage_withoutSaving() {
        show()
        rule.onNodeWithText("App version").performScrollTo()
        rule.waitForIdle()
        val before = rule.onNodeWithText("App version").fetchSemanticsNode().positionInRoot
        listOf(::systemBack, { tapLabel("Back") }).forEach { back ->
            openName()
            type("Lin")
            back()
            rule.onNodeWithTag("account-name-edit").assertIsDisplayed()
            rule.onNodeWithText("Maya").assertIsDisplayed()
            back()
            rule.onNodeWithContentDescription("Open your account, Maya").assertIsDisplayed()
            assertEquals(before, rule.onNodeWithText("App version").fetchSemanticsNode().positionInRoot)
        }
        openName()
        type("Lin")
        tapTag("profile-cancel")
        rule.onNodeWithText("Maya").assertIsDisplayed()
        assertEquals(0, repo.saves)
    }

    // C12 (R6): with the sheet open, back closes only the sheet.
    @Test
    fun c12_backClosesTheSheetFirst() {
        show()
        openAccount()
        tapLabel(PICTURE)
        rule.onNodeWithText("Your picture").assertIsDisplayed()
        systemBack()
        rule.onNodeWithText("Your picture").assertDoesNotExist()
        rule.onNodeWithTag("account-name-edit").assertIsDisplayed()
    }

    // C8 (R4, R7): a picked picture is kept without another tap.
    @Test
    fun c8_aPickedPicture_isKeptAtOnce() {
        show()
        openAccount()
        tapLabel(PICTURE)
        rule.runOnUiThread { editor.pickAvatar(4) }
        rule.waitForIdle()
        rule.onNodeWithText("Your picture").assertDoesNotExist()
        rule.onNodeWithText("Profile saved").assertIsDisplayed()
        assertEquals(ProfilePicture.Avatar(4), repo.picture.value)
        assertEquals("Maya", repo.name)
    }

    @Test
    fun aPictureThatCannotBeKept_saysSo() {
        show()
        openAccount()
        repo.failure = true
        rule.runOnUiThread { editor.pickAvatar(4) }
        rule.waitForIdle()
        rule.onNodeWithText("Couldn’t save your profile. Try again.").assertIsDisplayed()
        assertTrue(editor.state.value.picture.isEmpty)
    }

    // C13 (R7, R10): the lock replaces More while a photo is prepared; the photo survives it.
    @Test
    fun c13_theLockKeepsAPhotoFinishedBehindIt() {
        show()
        openAccount()
        val read = CompletableDeferred<PickedPhoto?>()
        rule.runOnUiThread { editor.photoPicked { read.await() } }
        locked = true
        rule.waitForIdle()
        rule.onNodeWithTag("account-name-edit").assertDoesNotExist()
        val jpeg =
            ByteArrayOutputStream()
                .also {
                    Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
                }.toByteArray()
        val part = CropSquare(0f, 0f, 0.5f)
        var cut: CropSquare? = null
        read.complete(photo(jpeg) { cut = it })
        rule.waitUntil { editor.state.value.crop != null }
        rule.onNodeWithTag("picture-crop").assertDoesNotExist()
        locked = false
        rule.waitForIdle()
        rule.onNodeWithTag("picture-crop").assertIsDisplayed()
        rule.runOnUiThread { editor.cropChanged(part) }
        locked = true
        rule.waitForIdle()
        rule.onNodeWithTag("picture-crop").assertDoesNotExist()
        locked = false
        rule.waitForIdle()
        tapText("Use this picture")
        rule.waitUntil { editor.state.value.crop == null }
        rule.waitForIdle()
        assertEquals(part, cut)

        assertArrayEquals(jpeg, (repo.picture.value as ProfilePicture.Photo).jpeg)
        systemBack()
        rule.onNodeWithContentDescription("Open your account, Maya").assertIsDisplayed()
    }

    // C13 (R6, R10): what was typed is there after unlocking.
    @Test
    fun c13_theLockKeepsTheTypedName() {
        show()
        openName()
        type("Lin")
        locked = true
        rule.waitForIdle()
        rule.onNodeWithTag("profile-name").assertDoesNotExist()
        locked = false
        rule.waitForIdle()
        assertField("Lin")
    }

    private fun photo(
        jpeg: ByteArray,
        onCut: (CropSquare) -> Unit = {},
    ) = PickedPhoto(sampleCropPhoto()) {
        onCut(it)
        PhotoResult.Ready(jpeg)
    }

    // C16 (R6, R7): both backs lead from the crop to the sheet, then to the page, and the picture stays.
    @Test
    fun c16_backFromTheCrop_returnsToTheSheet_thenToThePage() {
        show()
        openAccount()
        tapLabel(PICTURE)
        val tapBack = { rule.onAllNodesWithContentDescription("Back").onLast().performClick() }
        listOf(::systemBack, tapBack).forEach { back ->
            rule.runOnUiThread { editor.photoPicked { photo(byteArrayOf()) } }
            rule.waitForIdle()
            rule.onNodeWithText("Crop your picture").assertIsDisplayed()
            back()
            rule.waitForIdle()
            rule.onNodeWithText("Crop your picture").assertDoesNotExist()
            rule.onNodeWithText("Your picture").assertIsDisplayed()
        }
        systemBack()
        rule.onNodeWithText("Your picture").assertDoesNotExist()
        assertEquals(0, repo.saves)
    }

    // C17 (R2): the pencil was tapped, so the name is open to type, with Google too.
    @Test
    fun c17_theNameIsOpen_alsoWithGoogle() {
        google.state.value = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON)
        show()
        openName()
        type("Maya T")
        assertField("Maya T")
    }

    // C10 (R8): a stored photo that cannot be read falls back to the initial.
    @Test
    fun c10_anUnreadableStoredPhoto_showsTheInitial() {
        repo.picture.value = ProfilePicture.Photo(byteArrayOf(1, 2, 3))
        show()
        assertTrue(editor.state.value.savedPicture.isEmpty)
        rule.onNodeWithContentDescription("Open your account, Maya").assertIsDisplayed()
    }

    // State matrix, save: frame by frame, the page never shows the old name again.
    @Test
    fun save_neverShowsTheOldName() {
        show()
        openName()
        type("Lin")
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        tapText("Save")
        var sawName = false
        repeat(40) {
            rule.mainClock.advanceTimeByFrame()
            val texts =
                rule
                    .onAllNodes(isRoot(), useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .flatMap { root -> root.allTexts() }
            assertFalse("frame $it: $texts", "Maya" in texts)
            sawName = sawName || "Lin" in texts
        }
        rule.mainClock.autoAdvance = true
        assertTrue(sawName)
    }

    private fun SemanticsNode.allTexts(): List<String> =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + children.flatMap { it.allTexts() }

    private companion object {
        const val PICTURE = "Change your picture"
    }
}
