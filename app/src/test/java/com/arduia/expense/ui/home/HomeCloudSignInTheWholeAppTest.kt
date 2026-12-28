package com.arduia.expense.ui.home

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.OffReason
import com.arduia.expense.feature.sync.UserNeed
import com.arduia.expense.feature.sync.WaitReason
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeDrivePin
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.verify
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-SYNC-4 R11 to R14: where the cloud on Home leads, and the way back. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeCloudSignInTheWholeAppTest : WholeAppTest() {
    private val item = DriveItem(on = true, line = DriveLine.DONE)
    private val drive =
        MutableStateFlow<GoogleDriveUiState>(
            GoogleDriveUiState.SignedIn("maya@example.com", item, item, hasRecordSettings = true),
        )
    private val cloud = MutableStateFlow<CloudStatus>(CloudStatus.Synced)
    private val tapFailed = MutableSharedFlow<WaitReason>(extraBufferCapacity = 1)
    private val controller = fakeGoogleDrive(drive, cloud = cloud, tapFailed = tapFailed)
    private val drivePin = FakeDrivePin {}

    private fun openApp() {
        val fakes =
            module {
                single { controller }
                single { drivePin.controller }
            }
        open(overrides = fakes) { profileRepository.saveProfile("Maya", null) }
        waitForTag(SIGN)
    }

    private fun waitForTag(tag: String) = rule.waitUntilAtLeastOneExists(hasTestTag(tag), WAIT_MILLIS)

    private fun show(
        status: CloudStatus,
        spoken: String,
    ) {
        cloud.value = status
        rule.waitUntilExactlyOneExists(hasTestTag(SIGN) and hasStateDescription(spoken), WAIT_MILLIS)
    }

    private fun tap() {
        rule.onNodeWithTag(SIGN).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun hold() {
        rule.onNodeWithTag(SIGN).performSemanticsAction(SemanticsActions.OnLongClick)
        rule.waitForIdle()
    }

    // C16, C10: opened by holding, or by a tap on "off"; both backs lead to Home and nothing was turned on.
    @Test
    fun cloudSync_opensOverHome_andBackLeadsHome() {
        openApp()
        hold()
        waitForTag(PAGE)
        rule.onNodeWithTag("home_list").assertDoesNotExist()
        back()
        waitForTag(SIGN)
        show(CloudStatus.Off(OffReason.PAUSED), "Off")
        tap()
        waitForTag(PAGE)
        rule.onNode(hasContentDescription("Back")).performSemanticsAction(SemanticsActions.OnClick)
        waitForTag(SIGN)
        verify(exactly = 0) { controller.tapSync() }
        verify(exactly = 0) { controller.setOffline(any()) }
    }

    // C4: one short message, only for a tap.
    @Test
    fun aTap_syncs_andAFailureIsSaid() {
        openApp()
        tap()
        verify(exactly = 1) { controller.tapSync() }
        tapFailed.tryEmit(WaitReason.NO_CONNECTION)
        waitFor("No connection. Nothing was lost.")
    }

    // C8
    @Test
    fun aTapWhileThePinIsMissing_opensThePin_andBackLeadsHome() {
        openApp()
        show(CloudStatus.NeedsUser(UserNeed.PIN), "Needs your attention")
        tap()
        waitFor(PIN_PAGE)
        back()
        rule.waitUntilDoesNotExist(hasText(PIN_PAGE), WAIT_MILLIS)
        waitForTag(SIGN)
    }

    // C20
    @Test
    fun aTappedPush_closesCloudSync() {
        openApp()
        hold()
        waitForTag(PAGE)
        rule.runOnUiThread { pendingDestination = NotificationDestination.Home }
        rule.waitUntilDoesNotExist(hasTestTag(PAGE), WAIT_MILLIS)
        waitForTag(SIGN)
    }

    private companion object {
        const val SIGN = "cloud-sign"
        const val PAGE = "cloud-status-card"
        const val PIN_PAGE = "Enter your Drive PIN"
    }
}
