package com.arduia.expense.ui.cleardata

import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudClearing
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.NewCloudBackup
import com.arduia.expense.data.Result
import com.arduia.expense.feature.auth.PIN_RECOVERY_MAX_ATTEMPTS
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.onboarding.GetOnboardingStatusUseCase
import com.arduia.expense.feature.onboarding.OnboardingStatus
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.home.testLoan
import com.arduia.expense.ui.home.testRecord
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.zip.ZipFile

/** REQ-MORE-5 in the real shell: from More to the result, with the lock, Cloud sync and a real file around it. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ClearDataInTheWholeAppTest : WholeAppTest() {
    private val target by lazy { File(context.cacheDir, "chosen-by-the-user.zip") }

    private val cloud =
        object : CloudBackup {
            override val place = MutableStateFlow<CloudPlace>(CloudPlace.SignedOut())
            var deletions = 0

            override suspend fun signIn(keepRecords: Boolean) = Unit

            override suspend fun saveNow(): CloudSave = CloudSave.Saved

            override suspend fun otherPhones() = listOf("Pixel 7")

            override suspend fun deleteCopy(): CloudDeletion {
                deletions++
                return CloudDeletion.DONE
            }
        }

    private val clearing =
        object : CloudClearing {
            var answer = CloudDeletion.DONE
            val calls = mutableListOf<Pair<String, Pair<Int, Int>>>()

            override suspend fun prepare() = CloudCheck.Ready(listOf("Pixel 7"))

            override suspend fun clearEverything(): CloudDeletion {
                calls += "everything" to amounts()
                return answer
            }

            override suspend fun sendDeletions(): Boolean {
                calls += "deletions" to amounts()
                return true
            }
        }

    /** The user's Drive: it keeps what the app really made. */
    private val files =
        object : CloudBackupFiles {
            val kept = mutableListOf<Pair<CloudBackupFile, ByteArray>>()

            override suspend fun list(mayAsk: Boolean) = CloudBackups.Found(kept.map { it.first })

            override suspend fun save(backup: NewCloudBackup): CloudSave {
                val file = CloudBackupFile("${kept.size}", backup.name, SAVED_AT, backup.records, backup.hasPassword)
                kept += file to backup.content
                return CloudSave.Saved
            }

            override suspend fun open(id: String) = Result.Success(kept.first { it.first.id == id }.second)

            override suspend fun delete(id: String) = kept.removeAll { it.first.id == id }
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

    private fun fakes(hasPin: Boolean = false): Module {
        val item = DriveItem(on = true, line = DriveLine.DONE)
        val shown = MutableStateFlow<GoogleDriveUiState>(GoogleDriveUiState.SignedIn("maya@example.com", item, item))
        return module {
            single<CloudBackup> { cloud }
            single<CloudClearing> { clearing }
            single<CloudBackupFiles> { files }
            single { push }
            single { fakeGoogleDrive(shown) }
            if (hasPin) single { pin }
        }
    }

    private fun openMore(hasPin: Boolean = false) {
        openHome(hasPin)
        tap(hasText("More"))
    }

    private fun openHome(hasPin: Boolean = false) {
        open(overrides = fakes(hasPin)) {
            profileRepository.saveProfile("Maya", null)
            financeRecordRepository.upsert(testRecord("Groceries", 1_420))
            financeRecordRepository.upsert(testRecord("Coffee", 450))
            loanRepository.upsert(testLoan("lunch", "Lin"))
        }
        if (hasPin) enterPin()
        waitFor("More")
    }

    private fun openClearData(hasPin: Boolean = false) {
        openMore(hasPin)
        waitFor("Clear data")
        tap(hasText("Clear data"))
        waitFor("2 entries, and recent searches")
    }

    private fun tap(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)

    private fun enterPin() {
        waitFor("5")
        repeat(PIN_DIGITS) { tap(hasText("5")) }
    }

    /** What Android's save window gives back: a place, or nothing. */
    private fun closeSaveWindow(place: Uri?) {
        rule.waitUntil(WAIT_MILLIS) { shadowOf(rule.activity).peekNextStartedActivityForResult() != null }
        val asked = shadowOf(rule.activity).nextStartedActivityForResult
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, asked.intent.action)
        val answer = if (place == null) Activity.RESULT_CANCELED else Activity.RESULT_OK
        rule.runOnUiThread {
            shadowOf(rule.activity).receiveResult(asked.intent, answer, place?.let { Intent().setData(it) })
        }
    }

    private fun askForAFile() {
        waitFor("Save a file")
        tap(hasText("Save a file"))
        rule.waitUntilExactlyOneExists(hasTestTag("protect-file"), WAIT_MILLIS)
        rule.onNode(isToggleable()).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntilDoesNotExist(hasTestTag("protect-first"), WAIT_MILLIS)
        tap(hasText("Choose where to save"))
    }

    private fun saveAFile() {
        askForAFile()
        closeSaveWindow(Uri.fromFile(target))
        waitFor("Your data is saved")
    }

    private fun amounts() =
        runBlocking {
            val records = storage.financeRecordRepository.getAll() as Result.Success
            val loans = storage.loanRepository.getAll() as Result.Success
            records.data.size to loans.data.size
        }

    private fun reviewExpenses() {
        tap(hasTestTag("clear-EXPENSES"))
        tap(hasText("Review"))
        waitFor("Check before clearing")
        assertEquals(2 to 1, amounts())
        tap(hasText("Continue"))
        waitFor("Save your data first")
    }

    // C1, C3, C5, C12
    @Test
    fun someKinds_goOnlyAfterAFileWasSaved_andTheRestStays() {
        openClearData()
        reviewExpenses()
        rule.onNodeWithText("Continue").assertIsNotEnabled()

        askForAFile()
        closeSaveWindow(null)
        waitFor("Nothing is removed until your data is saved in at least one place.")
        rule.onNodeWithText("Continue").assertIsNotEnabled()

        saveAFile()
        assertTrue(ZipFile(target).use { zip -> zip.entries().asSequence().any { it.name.endsWith(".csv") } })
        tap(hasText("Continue"))
        waitFor("Clear now?")
        assertEquals(2 to 1, amounts())
        tap(hasTestTag("clear-now"))

        waitFor("Cleared")
        waitFor("2 expenses were removed from this phone.")
        assertEquals(0 to 1, amounts())
        tap(hasText("Done"))
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your account, Maya"), WAIT_MILLIS)
        assertEquals(0, restarts)
    }

    // The steps lead back one by one, by the arrow and by the phone's own back; nothing is removed on the way.
    @Test
    fun back_goesStepByStep_andNothingIsRemoved() {
        openClearData()
        reviewExpenses()
        saveAFile()
        tap(hasText("Continue"))
        waitFor("Clear now?")
        back()
        waitFor("Save your data first")
        tap(hasContentDescription("Back"))
        waitFor("Check before clearing")
        back()
        rule.waitUntilExactlyOneExists(hasTestTag("clear-EXPENSES"), WAIT_MILLIS)
        back()
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your account, Maya"), WAIT_MILLIS)
        assertEquals(2 to 1, amounts())
    }

    // C9, R10: the save window locks the app; behind the lock the save goes on, and the last step asks for the PIN.
    @Test
    fun theLock_coversClearData_andTheSaveIsNotLost() {
        openClearData(hasPin = true)
        reviewExpenses()
        askForAFile()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        closeSaveWindow(Uri.fromFile(target))
        waitFor("5")
        rule.waitUntilDoesNotExist(hasText("Save your data first"), WAIT_MILLIS)
        enterPin()
        waitFor("Your data is saved")

        tap(hasText("Continue"))
        waitFor("Enter your app PIN to clear data")
        assertEquals(2 to 1, amounts())
        enterPin()
        waitFor("Clear now?")
        tap(hasTestTag("clear-now"))
        waitFor("Cleared")
        assertEquals(0 to 1, amounts())
    }

    // C2, R12: over the whole app, and only "Start" leads on, to a new start of the app.
    @Test
    fun startOver_emptiesThePhone_andStartsTheAppAgain() {
        leaveTraces()
        openClearData()
        tap(hasTestTag("clear-start-over"))
        waitFor("Check before starting over")
        tap(hasText("Continue"))
        saveAFile()
        tap(hasText("Continue"))
        waitFor("Start over now?")
        tap(hasTestTag("clear-now"))

        waitFor("Everything is removed")
        assertEquals(0 to 0, amounts())
        assertEquals(0, restarts)
        rule.waitUntilDoesNotExist(hasText("More"), WAIT_MILLIS)
        tap(hasText("Start"))
        rule.waitUntil(WAIT_MILLIS) { restarts == 1 }
        val name = runBlocking { storage.profileRepository.getDisplayName() } as Result.Success
        assertEquals("", name.data)
        val isSetUp = runBlocking { storage.profileRepository.isOnboardingComplete() } as Result.Success
        assertFalse(isSetUp.data)
        assertNoTraces()
    }

    // C20, R19: the last way out after a forgotten PIN removes the same, without offering a file.
    @Test
    fun resetApp_afterAForgottenPin_removesTheSameAsStartOver() {
        coEvery { pin.getSecurityQuestionId() } returns Result.Success(null)
        coEvery { pin.verifySecurityAnswer(any()) } returns Result.Success(false)
        leaveTraces()
        open(overrides = fakes(hasPin = true)) {
            profileRepository.saveProfile("Maya", null)
            financeRecordRepository.upsert(testRecord("Groceries", 1_420))
            loanRepository.upsert(testLoan("lunch", "Lin"))
        }
        waitFor("Forgot PIN?")
        tap(hasText("Forgot PIN?"))
        repeat(PIN_RECOVERY_MAX_ATTEMPTS) {
            rule.waitUntilAtLeastOneExists(hasSetTextAction(), WAIT_MILLIS)
            rule.onNode(hasSetTextAction()).performTextReplacement("wrong")
            tap(hasText("Verify & reset PIN"))
            rule.waitForIdle()
        }
        waitFor("Reset app (clear all data)")
        tap(hasText("Reset app (clear all data)"))
        waitFor("Reset app?")
        assertEquals(1 to 1, amounts())
        tap(hasText("Reset everything"))

        rule.waitUntil(WAIT_MILLIS) { restarts == 1 }
        assertEquals(0 to 0, amounts())
        val isSetUp = runBlocking { storage.profileRepository.isOnboardingComplete() } as Result.Success
        assertFalse(isSetUp.data)
        assertNoTraces()
    }

    /** Something in every place of the app outside its database (REQ-MORE-5 R12). */
    private fun leaveTraces() {
        val shown = Notification.Builder(context, "budget").setSmallIcon(android.R.drawable.ic_dialog_info).build()
        notifications.notify(7, shown)
        (PERSONAL_PLACES + "app").forEach { name ->
            preferences(name).edit().putString(TRACE, "Maya").commit()
        }
        listOf("backup", "exports", "reports").forEach { name ->
            File(context.cacheDir, "$name/old").apply { mkdirs() }.resolve("maya.csv").writeText("Maya")
        }
    }

    private val notifications get() = context.getSystemService(NotificationManager::class.java)

    private fun assertNoTraces() {
        assertEquals(0, notifications.activeNotifications.size)
        val left = PERSONAL_PLACES.filter { preferences(it).contains(TRACE) }
        assertEquals(emptyList<String>(), left)
        // The storage's own file is emptied key by key; nothing it writes itself may stay.
        assertEquals(setOf(TRACE), preferences("app").all.keys)
        val files =
            context.cacheDir
                .walkTopDown()
                .filter { it.name == "maya.csv" }
                .toList()
        assertEquals(emptyList<File>(), files)
        // Before its preferences went, or the push address would stay registered.
        coVerify { push.setEnabled(false) }
    }

    private val push =
        mockk<NotificationsController>(relaxed = true) {
            every { isEnabled() } answers { preferences("notification_prefs").contains(TRACE) }
        }

    private fun preferences(name: String) = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    // C11
    @Test
    fun anInterruptedStartOver_isFinishedAtTheNextStart_beforeAnythingElse() {
        storage.startOverMark.isSet = true
        open(overrides = fakes()) { financeRecordRepository.upsert(testRecord("Groceries", 1_420)) }
        waitFor("Everything is removed")
        rule.onNodeWithTag("home_list").assertDoesNotExist()
        assertEquals(0 to 0, amounts())
        assertFalse(storage.startOverMark.isSet)
    }

    // C11, when finishing is quicker than reading whether the app was set up.
    @Test
    fun anInterruptedStartOver_finishedBeforeTheSetupIsRead_stillShowsItsResult() {
        val isRead = CompletableDeferred<Unit>()
        var isAnswered = false
        val slowStatus =
            mockk<GetOnboardingStatusUseCase> {
                coEvery { this@mockk.invoke() } coAnswers {
                    isRead.await()
                    isAnswered = true
                    OnboardingStatus(isComplete = true, displayName = "Maya")
                }
            }
        storage.startOverMark.isSet = true
        open(overrides = module { includes(fakes(), module { single { slowStatus } }) }) {
            financeRecordRepository.upsert(testRecord("Groceries", 1_420))
        }
        waitFor("Everything is removed")

        rule.runOnUiThread { isRead.complete(Unit) }
        rule.waitUntil(WAIT_MILLIS) { isAnswered }
        rule.mainClock.advanceTimeBy(SETTLING_MILLIS)
        rule.waitForIdle()

        rule.onNodeWithText("Everything is removed").assertExists()
        rule.onNodeWithTag("home_list").assertDoesNotExist()
    }

    @Test
    fun cloudSync_openedWhileSaving_leadsBackToSaving() {
        cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.ONLINE_MODE)
        openClearData()
        reviewExpenses()
        waitFor("Open Cloud sync")
        tap(hasText("Open Cloud sync"))
        rule.waitUntilAtLeastOneExists(hasTestTag("drive-profile"), WAIT_MILLIS)
        cloud.place.value = CloudPlace.SignedIn("maya@example.com", waiting = 3)
        back()
        waitFor("Save to Drive")
        tap(hasText("Save to Drive"))
        waitFor("Your data is saved")
    }

    // C13, R15
    @Test
    fun deletingTheDriveCopy_needsAFileAndAQuestion_andLeadsBackToCloudSync() {
        cloud.place.value = CloudPlace.SignedIn("maya@example.com")
        openMore()
        waitFor("Cloud sync")
        tap(hasText("Cloud sync"))
        openTheDriveCopy()
        back()
        openTheDriveCopy()

        saveAFileForTheCopy()
        tap(hasTestTag("drive-copy-delete"))
        waitFor("Delete the Drive copy?")
        back()
        rule.waitUntilDoesNotExist(hasText("Delete the Drive copy?"), WAIT_MILLIS)
        assertEquals(0, cloud.deletions)
        tap(hasTestTag("drive-copy-delete"))
        waitFor("Delete the Drive copy?")
        rule.onAllNodes(hasText("Delete the copy") and hasClickAction())[1].performSemanticsAction(SemanticsActions.OnClick)

        waitFor("The Drive copy is deleted")
        assertEquals(1, cloud.deletions)
        assertEquals(2 to 1, amounts())
        tap(hasText("Done"))
        rule.waitUntilAtLeastOneExists(hasTestTag("drive-profile"), WAIT_MILLIS)
        rule.onNodeWithText("The Drive copy is deleted").assertDoesNotExist()
    }

    // The same way from the cloud on Home, and back there; the lock does not lose the file.
    @Test
    fun deletingTheDriveCopy_fromHome_leadsBackHome() {
        cloud.place.value = CloudPlace.SignedIn("maya@example.com")
        openHome(hasPin = true)
        rule.waitUntilAtLeastOneExists(hasTestTag("cloud-sign"), WAIT_MILLIS)
        rule.onNodeWithTag("cloud-sign").performSemanticsAction(SemanticsActions.OnLongClick)
        openTheDriveCopy()
        askForAFile()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        closeSaveWindow(Uri.fromFile(target))
        waitFor("5")
        rule.waitUntilDoesNotExist(hasText("Phones that used this copy"), WAIT_MILLIS)
        enterPin()
        waitFor("The copy is deleted for good. It can’t be brought back.")
        back()
        rule.waitUntilAtLeastOneExists(hasTestTag("drive-delete-copy"), WAIT_MILLIS)
        back()
        rule.waitUntilAtLeastOneExists(hasTestTag("cloud-sign"), WAIT_MILLIS)
        assertEquals(0, cloud.deletions)
    }

    private fun openTheDriveCopy() {
        rule.waitUntilAtLeastOneExists(hasTestTag("drive-delete-copy"), WAIT_MILLIS)
        tap(hasTestTag("drive-delete-copy"))
        waitFor("Phones that used this copy")
    }

    private fun saveAFileForTheCopy() {
        askForAFile()
        closeSaveWindow(Uri.fromFile(target))
        waitFor("The copy is deleted for good. It can’t be brought back.")
    }

    private fun turnDriveOn() {
        waitFor("Clear Google Drive too")
        tap(hasTestTag("clear-cloud"))
        waitFor("Your other phone")
    }

    private fun saveInDrive(password: String? = null) {
        waitFor("Save a backup first")
        rule.onNodeWithText("Continue").assertIsNotEnabled()
        tap(hasText("Save to Google Drive"))
        rule.waitUntilExactlyOneExists(hasTestTag("protect-file"), WAIT_MILLIS)
        if (password == null) {
            val password = rule.onNode(isToggleable() and hasAnyAncestor(hasTestTag("protect-file")))
            password.performSemanticsAction(SemanticsActions.OnClick)
            rule.waitUntilDoesNotExist(hasTestTag("protect-first"), WAIT_MILLIS)
        } else {
            repeat(2) { rule.onAllNodes(hasSetTextAction())[it].performTextReplacement(password) }
        }
        tap(hasText("Save to Google Drive") and hasAnyAncestor(hasTestTag("protect-file")))
        waitFor("Your data is saved")
    }

    // C22, C25, C27: Drive first, then the phone; the backup in Drive is what is left.
    @Test
    fun startOver_withDrive_clearsDriveFirst_andKeepsTheBackup() {
        cloud.place.value = CloudPlace.SignedIn("maya@example.com")
        openClearData()
        tap(hasTestTag("clear-start-over"))
        turnDriveOn()
        tap(hasText("Continue"))
        saveInDrive()
        assertEquals(1, files.kept.size)
        assertEquals(emptyList<Any>(), clearing.calls)
        tap(hasText("Continue"))
        waitFor("Start over now?")
        waitFor("Deleted for good. Your backup there stays.")
        tap(hasTestTag("clear-now"))

        waitFor("Everything is removed")
        waitFor("From this phone and from Google Drive. The app starts like the first time.")
        assertEquals(listOf("everything" to (2 to 1)), clearing.calls)
        assertEquals(0 to 0, amounts())
        assertEquals(1, files.kept.size)
        assertEquals(0, cloud.deletions)
    }

    // C28: without Drive nothing goes on this phone either.
    @Test
    fun startOver_whenDriveCannotBeCleared_removesNothing() {
        clearing.answer = CloudDeletion.REFUSED
        cloud.place.value = CloudPlace.SignedIn("maya@example.com")
        openClearData()
        tap(hasTestTag("clear-start-over"))
        turnDriveOn()
        tap(hasText("Continue"))
        saveInDrive()
        tap(hasText("Continue"))
        waitFor("Start over now?")
        tap(hasTestTag("clear-now"))
        waitFor("Nothing was removed")
        assertEquals(2 to 1, amounts())
        assertEquals(1, files.kept.size)
    }

    // C23, C30, C31: some kinds go in both places, and come back from the backup in Drive with its password.
    @Test
    fun someKinds_withDrive_comeBackFromTheBackupThere() {
        cloud.place.value = CloudPlace.SignedIn("maya@example.com")
        openClearData()
        tap(hasTestTag("clear-EXPENSES"))
        tap(hasText("Review"))
        turnDriveOn()
        tap(hasText("Continue"))
        saveInDrive(password = "12345678")
        tap(hasText("Continue"))
        waitFor("Clear now?")
        tap(hasTestTag("clear-now"))
        waitFor("Cleared")
        assertEquals(listOf("deletions" to (0 to 1)), clearing.calls)
        assertEquals(0 to 1, amounts())
        tap(hasText("Done"))

        openRestore()
        rule.waitUntilExactlyOneExists(hasTestTag("cloud-backup"), WAIT_MILLIS)
        tap(hasTestTag("cloud-backup"))
        rule.waitUntilAtLeastOneExists(hasSetTextAction(), WAIT_MILLIS)
        // Back leads to the list, not out of the page, by the phone and by the arrow.
        back()
        rule.waitUntilExactlyOneExists(hasTestTag("cloud-backup"), WAIT_MILLIS)
        tap(hasTestTag("cloud-backup"))
        rule.waitUntilAtLeastOneExists(hasSetTextAction(), WAIT_MILLIS)
        tap(hasContentDescription("Back"))
        rule.waitUntilExactlyOneExists(hasTestTag("cloud-backup"), WAIT_MILLIS)
        tap(hasTestTag("cloud-backup"))
        rule.waitUntilAtLeastOneExists(hasSetTextAction(), WAIT_MILLIS)
        rule.onNode(hasSetTextAction()).performTextReplacement("12345678")
        tap(hasText("Open"))
        rule.waitUntilAtLeastOneExists(hasTestTag("restore-start"), WAIT_MILLIS)
        waitFor("Restore 2 records")
        assertEquals(0 to 1, amounts())
        tap(hasTestTag("restore-start"))
        waitFor("2 records are back")
        assertEquals(2 to 1, amounts())
        back()
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your account, Maya"), WAIT_MILLIS)
    }

    private fun openRestore() {
        waitFor("Backup")
        tap(hasText("Backup"))
        waitFor("Restore")
        tap(hasText("Restore"))
        waitFor("Choose a file")
    }

    // C33: a backup goes only after the question; the phone's own back answers no.
    @Test
    fun deletingABackup_asksFirst() {
        files.kept += CloudBackupFile("7", "proexpense-2026-12-29.zip", SAVED_AT, records = 3) to ByteArray(1)
        cloud.place.value = CloudPlace.SignedIn("maya@example.com")
        openMore()
        openRestore()
        val bin = hasContentDescription("Delete the backup of", substring = true)
        rule.waitUntilAtLeastOneExists(bin, WAIT_MILLIS)
        tap(bin)
        waitFor("Delete this backup?")
        back()
        rule.waitUntilDoesNotExist(hasText("Delete this backup?"), WAIT_MILLIS)
        assertEquals(1, files.kept.size)
        tap(bin)
        waitFor("Delete this backup?")
        tap(hasText("Delete backup"))
        waitFor("No backup yet")
        assertEquals(0, files.kept.size)
        assertEquals(2 to 1, amounts())
    }

    @Test
    fun cloudSync_openedFromRestore_leadsBackToIt() {
        cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.ONLINE_MODE)
        openMore()
        openRestore()
        tap(hasText("Open Cloud sync"))
        rule.waitUntilAtLeastOneExists(hasTestTag("drive-profile"), WAIT_MILLIS)
        cloud.place.value = CloudPlace.SignedIn("maya@example.com")
        back()
        waitFor("No backup yet")
        back()
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your account, Maya"), WAIT_MILLIS)
    }

    private companion object {
        const val SETTLING_MILLIS = 1_000L
        const val PIN_DIGITS = 6
        const val SAVED_AT = 1_798_540_920_000L
        const val TRACE = "left-behind"
    }
}
