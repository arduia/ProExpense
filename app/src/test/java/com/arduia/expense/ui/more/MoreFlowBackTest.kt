package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.R
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeGoogleProfile
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Google Drive in More: its two ways in, the way back from each, and what More says about it (REQ-SYNC-2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreFlowBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val repo = FakeProfileRepository()
    private val google = FakeGoogleProfile(GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.ON))
    private val on = DriveItem(on = true, line = DriveLine.DONE)
    private val off = DriveItem(on = false, line = DriveLine.NONE)
    private val profileOnly = GoogleDriveUiState.SignedIn("maya@example.com", on, off)
    private val drive = MutableStateFlow<GoogleDriveUiState>(profileOnly)

    private fun show(ai: AiModelStatus? = null) {
        repo.name = "Maya"
        val fakes = moreFlowTestModule(repo, google, drive = fakeGoogleDrive(drive))
        rule.setContent {
            KoinApplication(application = { modules(fakes) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = { error("must stay on More") },
                        onAddClick = {},
                        onLoanClick = {},
                        onSharedClick = {},
                        pinConfigured = false,
                        initialDisplayName = "Maya",
                        aiModelStatus = ai,
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun headerBack() {
        rule.onNodeWithContentDescription("Back").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun assertOnMore() = rule.onNodeWithContentDescription("Open your profile, Maya").assertExists()

    // C10 (R1): from the row, both backs lead to More.
    @Test
    fun fromTheRow_backLeadsToMore() {
        show()
        listOf(::systemBack, ::headerBack).forEach { back ->
            rule.onNodeWithText("Google Drive").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            rule.waitForIdle()
            rule.onNodeWithTag("drive-profile").assertIsDisplayed()
            back()
            rule.onNodeWithTag("drive-profile").assertDoesNotExist()
            assertOnMore()
        }
    }

    // C10 (R9): from Your profile, both backs lead to Your profile with the unsaved name, then to More.
    @Test
    fun fromYourProfile_backKeepsTheEdits() {
        show()
        rule.onNodeWithContentDescription("Open your profile, Maya").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Edit your name").performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextReplacement("Lin")
        listOf(::systemBack, ::headerBack).forEach { back ->
            rule.onNodeWithTag("google-card").performScrollTo().performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("drive-profile").assertIsDisplayed()
            back()
            rule.onNodeWithText("Hi, Lin").assertExists()
        }
        systemBack()
        assertOnMore()
        rule.onNodeWithTag("drive-profile").assertDoesNotExist()
        assertEquals(0, repo.saves)
    }

    // C12 (R12): without Google nothing in More mentions it.
    @Test
    fun withoutGoogle_moreDoesNotMentionIt() {
        drive.value = GoogleDriveUiState.Unavailable
        google.state.value = GoogleProfileState.Unavailable
        show()
        rule.onNodeWithText("Google Drive").assertDoesNotExist()
        rule.onNodeWithText("App version").assertExists()
        rule.onNodeWithTag(DATA_SECURITY_BANNER_TAG).performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Google Drive", substring = true).assertCountEquals(0)
    }

    // C12 (R12): the row below Google Drive's stays when Google Drive's is not there.
    @Test
    fun withoutGoogle_theAiRowStays() {
        val aiRow = rule.activity.getString(R.string.more_ai_row)
        show(AiModelStatus.Unsupported)
        rule.onNodeWithText(aiRow).assertExists()
        drive.value = GoogleDriveUiState.Unavailable
        rule.waitForIdle()
        rule.onNodeWithText("Google Drive").assertDoesNotExist()
        rule.onNodeWithText(aiRow).assertExists()
    }

    // C13, C15 (R13, R15): the mode is "Drive Cloud" only with records, and unsaid until the account is read.
    @Test
    fun driveCloud_meansThatRecordsAreKept() {
        drive.value = GoogleDriveUiState.Loading
        show()
        rule.onAllNodesWithText("Local").assertCountEquals(0)
        rule.onAllNodesWithText("Not connected").assertCountEquals(0)
        drive.value = profileOnly
        rule.waitForIdle()
        rule.onAllNodesWithText("Local").assertCountEquals(2)
        rule.onNodeWithText("Profile only").assertExists()
        drive.value = profileOnly.copy(records = on, hasRecordSettings = true)
        rule.waitForIdle()
        rule.onAllNodesWithText("Drive Cloud").assertCountEquals(2)
    }
}
