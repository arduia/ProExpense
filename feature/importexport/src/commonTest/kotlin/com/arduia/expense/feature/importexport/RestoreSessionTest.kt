package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-IE-2 R13 to R18: from an opened backup to its result, and what is never shown in between. */
class RestoreSessionTest {
    private val phone = FakePhoneData()
    private val cloudFiles = FakeCloudFiles()
    private val cloud = FakeCloudBackup()
    private val account = FakeAccountBackup()
    private val reader = FakeReader()
    private val repository = FakeImportExportRepository()
    private val seen = mutableListOf<RestoreState>()
    private val file = BackupSource.ChosenFile("a.zip", "content://a")
    private lateinit var session: RestoreSession
    private val now get() = session.state.value
    private val steps get() = seen.map { it.step }.distinct()

    private fun test(body: suspend TestScope.() -> Unit) =
        runTest {
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
            session = RestoreSession(scope, repository, reader, phone, FakeLastBackup(), account, cloud, cloudFiles)
            scope.launch { session.state.toList(seen) }
            body()
            scope.coroutineContext[Job]?.cancel()
        }

    private fun open() {
        session.chooseFile()
        session.fileChosen(file)
    }

    // C10, state matrix: Restore, tap a backup
    @Test
    fun aBackup_isReadAndCompared_beforeAnythingIsSaidAboutIt() =
        test {
            reader.hold = CompletableDeferred()
            repository.hold = CompletableDeferred()
            open()
            assertEquals(RestoreStep.READING, now.step)
            reader.hold?.complete(Unit)
            assertEquals(RestoreStep.READING, now.step)
            repository.hold?.complete(Unit)
            assertEquals(listOf(RestoreStep.LIST, RestoreStep.READING, RestoreStep.REVIEW), steps)
            assertEquals(NEW to HERE, now.comparison?.let { it.new to it.alreadyHere })
            assertFalse(now.withSettings, "what is on a phone in use stays")
            assertTrue(now.canRestore)
        }

    @Test
    fun anotherBackup_neverShowsTheOneBefore() =
        test {
            open()
            seen.clear()
            reader.read = BackupRead.Unreadable
            open()
            assertEquals(RestoreStep.UNREADABLE, now.step)
            assertTrue(seen.drop(2).none { it.comparison != null })
        }

    // State matrix: Review, password
    @Test
    fun aWrongPassword_isSaid_andTheRightOneIsForgottenAfterwards() =
        test {
            reader.password = "s3cret"
            open()
            assertEquals(RestoreStep.PASSWORD to false, now.step to now.isPasswordWrong)
            session.unlock()
            assertEquals(1, reader.sources.size)

            session.setPassword("nope")
            session.unlock()
            assertEquals(Triple(RestoreStep.PASSWORD, true, "nope"), Triple(now.step, now.isPasswordWrong, now.password))

            session.setPassword("s3cret")
            session.unlock()
            assertEquals(Triple(RestoreStep.REVIEW, true, ""), Triple(now.step, now.isUnlocked, now.password))
            assertTrue(RestoreStep.UNREADABLE !in steps)
        }

    // C16, C19
    @Test
    fun whatCannotBeUsed_changesNothing_andLeadsBack() =
        test {
            reader.read = BackupRead.NewerApp
            open()
            assertEquals(RestoreStep.NEWER_APP, now.step)
            session.leave()
            reader.read = BackupRead.Opened(emptyMap())
            repository.comparison = Result.Success(BackupComparison(BackupContents(), BackupContents(), BackupContents(expenses = 3)))
            open()
            assertEquals(RestoreStep.UNREADABLE, now.step)
            repository.comparison = Result.Error("x")
            open()
            assertEquals(RestoreStep.UNREADABLE, now.step)
            session.restore()
            assertFalse(session.back())
            assertEquals(RestoreState(), now)
            assertTrue(repository.restores.isEmpty())
        }

    // C18
    @Test
    fun onAnEmptyPhone_theSettingsComeToo() {
        phone.amounts.value = DataAmounts()
        test {
            open()
            assertTrue(now.withSettings)
            session.restore()
            assertEquals(true, repository.restores.single().second)
        }
    }

    private fun openWithAccount(
        password: String = "s3cret",
        isEmpty: Boolean = true,
        place: CloudPlace = CloudPlace.SignedOut(),
    ) {
        reader.read = BackupRead.Opened(mapOf("expenses.csv" to "a", BackupEntries.ACCOUNT to "ken"))
        reader.password = password
        if (isEmpty) phone.amounts.value = DataAmounts()
        cloud.place.value = place
        open()
        session.setPassword(password)
        session.unlock()
    }

    // C19
    @Test
    fun aNewPhone_getsTheAccountOfTheBackup_onceItIsRestored() =
        test {
            openWithAccount()
            assertEquals(emptyList(), account.adopted)
            session.restore()
            assertEquals(listOf("ken"), account.adopted)
            assertFalse(BackupEntries.ACCOUNT in repository.restores.single().first)
        }

    @Test
    fun aPhoneThatHasAnAccountInUse_keepsIt() {
        test {
            openWithAccount(isEmpty = false)
            session.restore()
            openWithAccount(place = CloudPlace.SignedIn("maya@example.com"))
            session.restore()
            openWithAccount(password = "")
            session.restore()
            assertEquals(3, repository.restores.size)
            assertEquals(emptyList(), account.adopted)
        }
    }

    @Test
    fun aRestoreThatFailed_leavesTheAccount() =
        test {
            openWithAccount()
            repository.restored = Result.Error("full")
            session.restore()
            assertEquals(emptyList(), account.adopted)
        }

    @Test
    fun withNothingNew_onlyTheSettingsCanBeRestored() =
        test {
            repository.comparison =
                Result.Success(BackupComparison(BackupContents(hasSettings = true), HERE, BackupContents()))
            open()
            assertFalse(now.canRestore)
            session.restore()
            assertEquals(RestoreStep.REVIEW, now.step)
            session.setWithSettings(true)
            session.restore()
            assertEquals(RestoreStep.RESTORED, now.step)
        }

    // C10, state matrix: Review, restore
    @Test
    fun restoring_endsOnItsResult_andNeverShowsTheReviewAgain() =
        test {
            open()
            repository.hold = CompletableDeferred()
            seen.clear()
            session.restore()
            session.restore()
            assertFalse(session.back())
            session.leave()
            session.fileChosen(file)
            assertEquals(RestoreStep.RESTORING, now.step)
            repository.hold?.complete(Unit)
            assertEquals(listOf(RestoreStep.RESTORING, RestoreStep.RESTORED), steps)
            assertEquals(NEW, now.summary?.added)
            assertEquals(1, repository.restores.size)
            assertTrue(session.back(), "the whole page is left")
        }

    // C14
    @Test
    fun aFailure_changedNothing_andCanBeTriedAgain() =
        test {
            open()
            repository.restored = Result.Error("full")
            session.restore()
            assertEquals(RestoreStep.FAILED, now.step)
            session.restore()
            assertEquals(2, repository.restores.size)
            assertFalse(session.back())
            assertEquals(RestoreStep.REVIEW, now.step)
        }

    // R15
    @Test
    fun stopping_changedNothing_andLeadsBackToTheReview() =
        test {
            open()
            repository.hold = CompletableDeferred()
            session.stop()
            session.restore()
            session.stop()
            assertEquals(RestoreStep.STOPPED, now.step)
            assertNull(now.summary)
            session.back()
            assertEquals(RestoreStep.REVIEW to NEW, now.step to now.comparison?.new)
        }

    @Test
    fun aBackupFromTheCloud_isOpenedWithItsDate_andAFileChosenMeanwhileWins() =
        test {
            val backup = CloudBackupFile("2", "new.zip", savedAtEpochMillis = 7)
            cloudFiles.found = CloudBackups.Found(listOf(backup))
            session.follow()
            session.backups.open(backup)
            assertEquals(7L, (now.source as BackupSource.Fetched).savedAtEpochMillis)

            cloudFiles.hold = CompletableDeferred()
            session.leave()
            session.backups.open(backup)
            open()
            cloudFiles.hold?.complete(Unit)
            assertEquals(file, now.source)
        }

    // C3
    @Test
    fun closingTheFileWindow_changesNothing() =
        test {
            session.chooseFile()
            session.fileChosen(null)
            assertEquals(RestoreState(), now)
        }
}
