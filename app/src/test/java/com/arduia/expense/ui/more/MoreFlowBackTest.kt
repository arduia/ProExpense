package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.data.AccountKept
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeAccountCloud
import com.arduia.expense.testing.FakeGoogleProfile
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.verify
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

    private val kept = FakeAccountCloud()

    private var pinOpened = 0

    private fun show(appPin: String? = null): GoogleDriveController {
        repo.name = "Maya"
        val controller = fakeGoogleDrive(drive)
        val fakes = moreFlowTestModule(repo, google, drive = controller, appPin = appPin, accountCloud = kept)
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
                        pinConfigured = appPin != null,
                        initialDisplayName = "Maya",
                        onEnterDrivePin = { pinOpened++ },
                    )
                }
            }
        }
        rule.waitForIdle()
        return controller
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun headerBack() {
        rule.onNodeWithContentDescription("Back").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun assertOnMore() = rule.onNodeWithContentDescription("Open your account, Maya").assertExists()

    // C10 (R1): from the row, both backs lead to More.
    @Test
    fun fromTheRow_backLeadsToMore() {
        show()
        listOf(::systemBack, ::headerBack).forEach { back ->
            rule.onNodeWithText("Cloud sync").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            rule.waitForIdle()
            rule.onNodeWithTag("drive-profile").assertIsDisplayed()
            back()
            rule.onNodeWithTag("drive-profile").assertDoesNotExist()
            assertOnMore()
        }
    }

    private fun tapLabel(label: String) {
        rule.onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    // C10 (R9): from Your account, both backs lead to Your account, then to More.
    @Test
    fun fromYourAccount_backLeadsToYourAccount() {
        kept.kept.value = AccountKept.SAVED
        show()
        tapLabel("Open your account, Maya")
        listOf(::systemBack, ::headerBack).forEach { back ->
            rule.onNodeWithTag("account-kept").performSemanticsAction(SemanticsActions.OnClick)
            rule.waitForIdle()
            rule.onNodeWithTag("drive-profile").assertIsDisplayed()
            back()
            rule.onNodeWithText("Your account").assertIsDisplayed()
        }
        systemBack()
        assertOnMore()
        rule.onNodeWithTag("drive-profile").assertDoesNotExist()
    }

    // REQ-PRD-5: each page leads back to the one it was opened from, and the edits go with Edit profile.
    @Test
    fun whatFriendsSee_leadsToEditProfile_andBackStepByStep() {
        show()
        tapLabel("Open your account, Maya")
        listOf(::systemBack, ::headerBack).forEach { back ->
            rule.onNodeWithText("What friends see").performSemanticsAction(SemanticsActions.OnClick)
            rule.waitForIdle()
            rule.onNodeWithTag("visible-name").performSemanticsAction(SemanticsActions.OnClick)
            rule.waitForIdle()
            rule.onNode(hasSetTextAction()).performTextReplacement("Lin")
            back()
            rule.onNodeWithTag("visible-name").assertIsDisplayed()
            back()
            rule.onNodeWithTag("account-kept").assertIsDisplayed()
        }
        headerBack()
        assertOnMore()
        assertEquals(0, repo.saves)
    }

    // REQ-SYNC-3 R28: with an app lock, its PIN comes before the Drive PIN can be changed; back changes nothing.
    @Test
    fun changingTheDrivePin_asksForTheAppPinFirst() {
        drive.value =
            profileOnly.copy(
                records = on,
                hasRecordSettings = true,
                lock = LockInfo(hasPin = true, hint = null),
            )
        show(appPin = "135790")
        rule.onNodeWithText("Cloud sync").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithTag("drive-pin").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("Enter your app PIN to change the Drive PIN").assertIsDisplayed()
        systemBack()
        rule.onNodeWithTag("drive-pin").assertIsDisplayed()
        rule.onNodeWithTag("drive-pin-change").assertDoesNotExist()

        rule.onNodeWithTag("drive-pin").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        "135790".forEach { rule.onNodeWithText("$it").performSemanticsAction(SemanticsActions.OnClick) }
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithTag("drive-pin-change").fetchSemanticsNodes().isNotEmpty()
        }
    }

    // C12 (R12): without Google nothing in More mentions it.
    @Test
    fun withoutGoogle_moreDoesNotMentionIt() {
        drive.value = GoogleDriveUiState.Unavailable
        google.state.value = GoogleProfileState.Unavailable
        show()
        rule.onNodeWithText("Google Drive").assertDoesNotExist()
        rule.onNodeWithText("App version").assertExists()
        listOf("Cloud sync", "Online mode").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
        rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).assertDoesNotExist()
        rule.onNodeWithTag(CLOUD_SYNC_REMINDER_TAG).assertDoesNotExist()
    }

    /** Your data then lies clear of the bottom bar, which covers a row that is only just scrolled in. */
    private fun scrollToTheEnd() {
        rule.onNodeWithText("App version").performScrollTo()
        rule.waitForIdle()
    }

    // REQ-SYNC-3 C58 (R37): one place for the cloud; the card, the row and the screen it replaced are gone.
    @Test
    fun oneItemForTheCloud_firstOfYourData() {
        show()
        rule.onAllNodesWithText("Cloud sync").assertCountEquals(1)
        listOf("Data security", "Drive Cloud", "Local").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
        val rows = listOf("YOUR DATA", "Cloud sync", "Backup")
        val tops =
            rows.map {
                rule
                    .onNodeWithText(it)
                    .fetchSemanticsNode()
                    .positionInRoot.y
            }
        assertEquals(tops.sorted(), tops)
    }

    // C15 (R13): unsaid until the account is read, and no switch while there is nothing to pause.
    @Test
    fun theRow_saysNothingUntilTheAccountIsRead() {
        drive.value = GoogleDriveUiState.Loading
        show()
        rule.onNodeWithText("Not connected").assertDoesNotExist()
        rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).assertDoesNotExist()
        drive.value = GoogleDriveUiState.SignedOut()
        rule.waitForIdle()
        rule.onNodeWithText("Not connected").assertExists()
        rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).assertDoesNotExist()
        drive.value = profileOnly
        rule.waitForIdle()
        rule.onNodeWithText("Profile only").assertExists()
        rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).assertIsOn()
    }

    // REQ-SYNC-3 C66 (R40): the switch pauses and resumes; More stays, and Cloud sync does not open.
    @Test
    fun theSwitch_pausesWithoutLeavingMore() {
        val controller = show()
        scrollToTheEnd()
        rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).performClick()
        verify(exactly = 1) { controller.setOffline(true) }
        drive.value = profileOnly.copy(offline = true)
        rule.waitForIdle()
        rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).assertIsOff()
        rule.onNodeWithText("Paused").assertExists()
        rule.onNodeWithTag("drive-profile").assertDoesNotExist()
        rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).performClick()
        verify(exactly = 1) { controller.setOffline(false) }
    }

    // REQ-SYNC-3 C59, C67 (R37, R40): the strip asks for the PIN, stays through a sync, hides while offline.
    @Test
    fun theStrip_opensThePin_andGoesWithTheSwitch() {
        val waiting = profileOnly.copy(records = on, hasRecordSettings = true, pinNeeded = true)
        drive.value = waiting
        show()
        listOf("Cloud drive requires PIN", "Enter PIN").forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("Waiting for PIN").assertExists()
        scrollToTheEnd()
        rule.onNodeWithTag(CLOUD_SYNC_REMINDER_TAG).performClick()
        assertEquals(1, pinOpened)
        rule.onNodeWithTag("drive-profile").assertDoesNotExist()

        drive.value = waiting.copy(records = DriveItem(on = true, line = DriveLine.WORKING))
        rule.waitForIdle()
        rule.onNodeWithTag(CLOUD_SYNC_REMINDER_TAG).assertExists()
        drive.value = waiting.copy(offline = true)
        rule.waitForIdle()
        rule.onNodeWithTag(CLOUD_SYNC_REMINDER_TAG).assertDoesNotExist()
        rule.onNodeWithText("Paused").assertExists()
        drive.value = waiting
        rule.waitForIdle()
        rule.onNodeWithTag(CLOUD_SYNC_REMINDER_TAG).assertExists()
    }

    // REQ-SYNC-3 C60 (R37): Google's permission comes first; that strip leads to the screen that holds the button.
    @Test
    fun missingPermission_leadsToCloudSync() {
        drive.value = profileOnly.copy(records = on, hasRecordSettings = true, accessNeeded = true)
        show()
        rule.onNodeWithText("Waiting for permission").assertExists()
        rule.onNodeWithText("Enter PIN").assertDoesNotExist()
        scrollToTheEnd()
        rule.onNodeWithText("Cloud drive needs permission").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("drive-profile").assertIsDisplayed()
        assertEquals(0, pinOpened)
    }

    // A step saved by a version that still had Data security opens More.
    @Test
    fun aSavedStepThatIsGone_opensMore() {
        assertEquals(MoreStep.Hub, MoreStepSaver.restore("DataSecurity"))
        assertEquals(MoreStep.Budget, MoreStepSaver.restore("Budget"))
    }
}
