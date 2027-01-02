package com.arduia.expense.ui.backup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.NewCloudBackup
import com.arduia.expense.data.Result
import com.arduia.expense.feature.auth.PinAuthRepository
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
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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

/** REQ-IE-2 in the real shell: from More to a real ZIP and back, with Android's windows and the lock around it. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class BackupInTheWholeAppTest : WholeAppTest() {
    private val target by lazy { File(context.cacheDir, "chosen-by-the-user.zip") }

    private val cloud =
        object : CloudBackup {
            override val place = MutableStateFlow<CloudPlace>(CloudPlace.SignedOut())

            override suspend fun signIn(keepRecords: Boolean) = Unit

            override suspend fun saveNow(): CloudSave = CloudSave.Saved

            override suspend fun otherPhones() = emptyList<String>()

            override suspend fun deleteCopy() = CloudDeletion.DONE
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
            single<CloudBackupFiles> { files }
            single { fakeGoogleDrive(shown) }
            if (hasPin) single { pin }
        }
    }

    private fun openBackup(
        hasPin: Boolean = false,
        name: String = "Maya",
        isEmpty: Boolean = false,
    ) {
        open(overrides = fakes(hasPin)) {
            profileRepository.saveProfile(name, null)
            if (!isEmpty) {
                financeRecordRepository.upsert(testRecord("Groceries", 1_420))
                financeRecordRepository.upsert(testRecord("Coffee", 450))
                loanRepository.upsert(testLoan("lunch", "Lin"))
            }
        }
        if (hasPin) enterPin()
        waitFor("More")
        tap(hasText("More"))
        waitFor("Backup")
        tap(hasText("Backup"))
        waitFor("Restore")
    }

    // A control can come later than the words beside it, such as the button after the records are counted.
    private fun tap(matcher: SemanticsMatcher) {
        val target = matcher and hasClickAction()
        rule.waitUntilAtLeastOneExists(target, WAIT_MILLIS)
        rule.onAllNodes(target)[0].performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun enterPin() {
        waitFor("5")
        repeat(PIN_DIGITS) { tap(hasText("5")) }
    }

    /** What Android's window gives back: a place, or nothing. */
    private fun closeWindow(
        action: String,
        place: Uri?,
    ) {
        rule.waitUntil(WAIT_MILLIS) { shadowOf(rule.activity).peekNextStartedActivityForResult() != null }
        val asked = shadowOf(rule.activity).nextStartedActivityForResult
        assertEquals(action, asked.intent.action)
        val answer = if (place == null) Activity.RESULT_CANCELED else Activity.RESULT_OK
        rule.runOnUiThread {
            shadowOf(rule.activity).receiveResult(asked.intent, answer, place?.let { Intent().setData(it) })
        }
    }

    private fun askForAFile(password: String? = null) {
        tap(hasTestTag("back-up"))
        rule.waitUntilExactlyOneExists(hasTestTag("protect-file"), WAIT_MILLIS)
        if (password != null) {
            rule.onNode(isToggleable()).performSemanticsAction(SemanticsActions.OnClick)
            rule.waitUntilExactlyOneExists(hasTestTag("protect-first"), WAIT_MILLIS)
            repeat(2) { rule.onAllNodes(hasSetTextAction())[it].performTextReplacement(password) }
        }
        tap(hasText("Choose where to save"))
    }

    private fun saveAFile(password: String? = null) {
        askForAFile(password)
        closeWindow(Intent.ACTION_CREATE_DOCUMENT, Uri.fromFile(target))
        waitFor("Your backup is saved")
    }

    private fun chooseTheFile() {
        tap(hasText("Restore"))
        rule.waitUntilAtLeastOneExists(hasTestTag("restore-file"), WAIT_MILLIS)
        tap(hasTestTag("restore-file"))
        closeWindow(Intent.ACTION_OPEN_DOCUMENT, Uri.fromFile(target))
    }

    private fun clearRecords() =
        runBlocking {
            val records = storage.financeRecordRepository.getAll() as Result.Success
            records.data.forEach { storage.financeRecordRepository.delete(it.id) }
        }

    private fun amounts() =
        runBlocking {
            val records = storage.financeRecordRepository.getAll() as Result.Success
            val loans = storage.loanRepository.getAll() as Result.Success
            records.data.size to loans.data.size
        }

    // C1, C4, C7, C12, C14: out as a locked ZIP without a password, and back again.
    @Test
    fun aFileWithoutAPassword_isLocked_andBringsTheRecordsBack() {
        openBackup()
        saveAFile()
        assertTrue(
            runCatching { ZipFile(target).close() }
                .exceptionOrNull()
                ?.message
                .orEmpty()
                .contains("encrypted"),
        )
        waitFor("Only Pro Expense can open it")
        tap(hasText("Share the file"))
        rule.waitUntil(WAIT_MILLIS) { shadowOf(rule.activity).peekNextStartedActivityForResult() != null }
        assertEquals(Intent.ACTION_CHOOSER, shadowOf(rule.activity).nextStartedActivityForResult.intent.action)
        tap(hasText("Done"))
        waitFor("Nothing changed since then", isPart = true)

        clearRecords()
        waitFor("Changed since then", isPart = true)
        chooseTheFile()
        waitFor("Restore 2 records")
        assertEquals(0 to 1, amounts())
        tap(hasTestTag("restore-start"))
        waitFor("2 records are back")
        assertEquals(2 to 1, amounts())
        tap(hasText("Done"))
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your profile, Maya"), WAIT_MILLIS)
    }

    // C8, C13: closing the window saves nothing; the password is asked for before anything is said about the file.
    @Test
    fun aPassword_isAskedForAgain_andAClosedWindowSavesNothing() {
        openBackup()
        askForAFile()
        closeWindow(Intent.ACTION_CREATE_DOCUMENT, null)
        waitFor("No backup yet")
        waitFor("Back up to a file")

        saveAFile(password = "12345678")
        tap(hasText("Done"))
        waitFor("Nothing changed since then", isPart = true)
        chooseTheFile()
        rule.waitUntilExactlyOneExists(hasTestTag("restore-password"), WAIT_MILLIS)
        rule.onNode(hasSetTextAction()).performTextReplacement("1234")
        tap(hasText("Open"))
        waitFor("This password doesn’t open the backup.")
        rule.onNode(hasSetTextAction()).performTextReplacement("12345678")
        tap(hasText("Open"))
        waitFor("Everything is already here")
        assertEquals(2 to 1, amounts())
    }

    // TD-IE-1, navigation: every page leads back to where it was opened, by the arrow and by the phone's own back.
    @Test
    fun back_goesStepByStep() {
        openBackup()
        saveAFile()
        back()
        waitFor("IN THIS BACKUP")
        chooseTheFile()
        waitFor("Everything is already here")
        back()
        rule.waitUntilAtLeastOneExists(hasTestTag("restore-file"), WAIT_MILLIS)
        tap(hasTestTag("restore-file"))
        closeWindow(Intent.ACTION_OPEN_DOCUMENT, Uri.fromFile(target))
        waitFor("Everything is already here")
        tap(hasContentDescription("Back"))
        rule.waitUntilAtLeastOneExists(hasTestTag("restore-file"), WAIT_MILLIS)
        back()
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your profile, Maya"), WAIT_MILLIS)
        back()
        rule.waitUntilDoesNotExist(hasContentDescription("Open your profile, Maya"), WAIT_MILLIS)
    }

    // C9: the save window locks the app; the result waits behind the lock.
    @Test
    fun theLock_coversBackup_andTheSaveIsNotLost() {
        openBackup(hasPin = true)
        askForAFile()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        closeWindow(Intent.ACTION_CREATE_DOCUMENT, Uri.fromFile(target))
        waitFor("5")
        rule.waitUntilDoesNotExist(hasText("Your backup is saved"), WAIT_MILLIS)
        enterPin()
        waitFor("Your backup is saved")
    }

    // C16, C17: an empty phone starts on Restore, takes the settings too, and shows the name at once.
    @Test
    fun anEmptyPhone_getsEverything_andTheNameWithIt() {
        openBackup()
        saveAFile()
        val made = target.readBytes()
        tap(hasText("Done"))
        waitFor("IN THIS BACKUP")
        clearRecords()
        runBlocking {
            storage.loanRepository.delete((storage.loanRepository.getAll() as Result.Success).data.single().id)
            storage.profileRepository.saveProfile("Someone", null)
        }
        waitFor("Nothing to back up yet")
        target.writeBytes(made)
        chooseTheFile()
        waitFor("They replace what is on this phone.", isPart = true)
        tap(hasTestTag("restore-start"))
        waitFor("records are back", isPart = true)
        assertEquals(2 to 1, amounts())
        tap(hasText("Done"))
        rule.waitUntilAtLeastOneExists(hasContentDescription("Open your profile, Maya"), WAIT_MILLIS)
    }

    private fun waitFor(
        text: String,
        isPart: Boolean,
    ) = rule.waitUntilAtLeastOneExists(hasText(text, substring = isPart), WAIT_MILLIS)

    private companion object {
        const val PIN_DIGITS = 6
        const val SAVED_AT = 1_798_540_920_000L
    }
}
