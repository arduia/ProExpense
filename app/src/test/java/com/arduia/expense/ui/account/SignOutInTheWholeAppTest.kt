package com.arduia.expense.ui.account

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFile
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeAccountCloud
import com.arduia.expense.testing.FakeCloudRecords
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.home.testRecord
import com.arduia.expense.ui.preview.previewQuestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 in the real shell: signing out from Your account, with the real records underneath. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class SignOutInTheWholeAppTest : WholeAppTest() {
    private val records = FakeCloudRecords(on = true)
    private val accountCloud = FakeAccountCloud()
    private val item = DriveItem(on = true, line = DriveLine.DONE)
    private val drive = MutableStateFlow<GoogleDriveUiState>(GoogleDriveUiState.SignedIn("maya@example.com", item, item))

    private val cloud =
        object : CloudBackup {
            override val place = MutableStateFlow<CloudPlace>(CloudPlace.SignedIn("maya@example.com"))
            var answer: CloudSave = CloudSave.Saved

            override suspend fun signIn(keepRecords: Boolean) = Unit

            /** What is sent is then known to be in Drive. */
            override suspend fun saveNow(): CloudSave {
                if (answer == CloudSave.Saved) markEverythingSent()
                return answer
            }

            override suspend fun otherPhones() = emptyList<String>()

            override suspend fun deleteCopy() = CloudDeletion.DONE
        }

    private fun markEverythingSent() =
        runBlocking {
            val rows = storage.syncRowRepository
            rows.segmentsToSend().forEach { segment ->
                val through = rows.read(segment).through
                rows.saveFile(SyncFile("$segment-$through", rows.phoneId(), segment, sentThrough = through))
            }
        }

    private fun openSignOut(isSent: Boolean = true) {
        val fakes =
            module {
                single<CloudBackup> { cloud }
                single<CloudRecords> { records }
                single<AccountCloud> { accountCloud }
                single { fakeGoogleDrive(drive) }
            }
        open(overrides = fakes) {
            profileRepository.saveProfile("Maya", null)
            financeRecordRepository.upsert(testRecord("Groceries", 1_420))
            financeRecordRepository.upsert(testRecord("Coffee", 450))
        }
        if (isSent) markEverythingSent()
        waitFor("More")
        tap(hasText("More"))
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your account, Maya"), WAIT_MILLIS)
        tap(hasContentDescription("Open your account, Maya"))
        rule.waitUntilAtLeastOneExists(hasTestTag("account-sign-out"), WAIT_MILLIS)
        tap(hasTestTag("account-sign-out"))
    }

    private fun tap(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)

    private fun count() = runBlocking { (storage.financeRecordRepository.getAll() as Result.Success).data.size }

    // C11, C15 (R12, R16): everything is saved, so the records leave, and the app starts a new account on Home.
    @Test
    fun everythingSaved_removesTheRecords_andStartsANewAccount() {
        openSignOut()
        waitFor("Remove records from this phone")
        rule.onNodeWithTag("sign-out-remove").assertIsOn()
        tap(hasTestTag("sign-out"))
        waitForHome()
        assertEquals(0, count())
        assertFalse(records.signedIn)
        assertEquals(Result.Success("Maya"), runBlocking { storage.profileRepository.getDisplayName() })
    }

    // C12 (R14): what is only here is said, nothing is removed, and saving it does not turn the switch on.
    @Test
    fun somethingIsOnlyHere_isSaid_andKept() {
        openSignOut(isSent = false)
        waitFor("Not everything is saved yet")
        rule.onNodeWithTag("sign-out-remove").assertIsOff()
        cloud.answer = CloudSave.NotPossible(CloudNeed.CONNECTION)
        tap(hasTestTag("sign-out-save"))
        waitFor("Couldn’t save them")
        cloud.answer = CloudSave.Saved
        tap(hasTestTag("sign-out-save"))
        waitFor("Everything is saved in your Google Drive and comes back when you sign in.")
        rule.onNodeWithTag("sign-out-remove").assertIsOff()
        tap(hasTestTag("sign-out"))
        waitForHome()
        assertEquals(2, count())
        assertFalse(records.signedIn)
    }

    // R7: wherever the app is, the question after signing in comes up over it.
    @Test
    fun theSignInQuestion_comesUpOverTheApp() {
        openSignOut()
        waitFor("Remove records from this phone")
        tap(hasText("Cancel"))
        accountCloud.question.value = previewQuestion
        waitFor("Welcome back, Ken")
        tap(hasTestTag("merge-add"))
        rule.waitUntil(WAIT_MILLIS) { accountCloud.answers == listOf("add") }
        assertEquals(2, count())
    }
}
