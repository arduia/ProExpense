package com.arduia.expense.feature.importexport

import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-IE-2 R12: every state of the backups in Google Drive, and what is never shown in between. */
class CloudImportControllerTest {
    private val cloud = FakeCloudBackup()
    private val files = FakeCloudFiles()
    private val opened = mutableListOf<String>()
    private val seen = mutableListOf<CloudImportState>()
    private val newest = CloudBackupFile("2", "new.zip", savedAtEpochMillis = 2, records = 450, hasPassword = true)
    private val older = CloudBackupFile("1", "old.zip", savedAtEpochMillis = 1, records = 398)
    private lateinit var controller: CloudImportController
    private val now get() = controller.state.value

    private fun test(body: suspend TestScope.() -> Unit) =
        runTest {
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
            files.found = CloudBackups.Found(listOf(newest, older))
            controller = CloudImportController(scope, cloud, files) { file, _ -> opened += file.name }
            controller.follow()
            scope.launch { controller.state.toList(seen) }
            body()
            scope.coroutineContext[Job]?.cancel()
        }

    // State matrix: Restore, tab opened
    @Test
    fun theList_isShownWhenTheCloudAnswered_andNeverAsEmptyBefore() =
        test {
            cloud.place.value = CloudPlace.SignedOut()
            files.hold = CompletableDeferred()
            seen.clear()
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            assertNull(now.files)
            files.hold?.complete(Unit)
            assertEquals(listOf(newest, older), now.files)
            assertTrue(seen.none { it.files?.isEmpty() == true || it.hasFailed || it.need != null })
            assertEquals(false, files.asked.last())
        }

    // C32
    @Test
    fun noBackup_noConnection_andNoAnswer_areThreeThings() =
        test {
            cloud.place.value = CloudPlace.SignedOut()
            files.found = CloudBackups.Found(emptyList())
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            assertEquals(emptyList(), now.files)

            cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.CONNECTION)
            assertEquals(null to CloudNeed.CONNECTION, now.files to now.need)

            files.found = CloudBackups.Failed
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            assertTrue(now.hasFailed && now.need == null && now.files == null)

            files.found = CloudBackups.NotPossible(CloudNeed.ACCESS)
            controller.tryAgain()
            assertEquals(CloudNeed.ACCESS, now.need)
            assertEquals(true, files.asked.last())
        }

    @Test
    fun signedOut_nothingIsAskedOfTheCloud_andTheListOfTheAccountGoes() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            assertEquals(2, now.files?.size)
            val before = files.asked.size
            cloud.place.value = CloudPlace.SignedOut()
            assertNull(now.files)
            assertEquals(before, files.asked.size)
        }

    @Test
    fun beforeItIsOpened_andAfterItIsClosed_nothingIsAsked() =
        test {
            controller.close()
            val before = files.asked.size
            cloud.place.value = CloudPlace.SignedIn("other@example.com")
            assertEquals(before, files.asked.size)
            assertEquals(CloudImportState(), now)
        }

    // Only the account: nothing is synced because of it, and Google's question comes with it.
    @Test
    fun signingIn_keepsNoRecords_andAsksForThePermissionOnce() =
        test {
            cloud.place.value = CloudPlace.SignedOut()
            controller.signIn()
            assertEquals(false, cloud.isRecordsAsked)
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            assertEquals(true, files.asked.last())
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.CONNECTION)
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            assertEquals(false, files.asked.last())
        }

    @Test
    fun aNewBackup_isLookedForTheNextTime() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            controller.forgetList()
            assertNull(now.files)
            val before = files.asked.size
            controller.follow()
            assertEquals(before + 1, files.asked.size)
            assertEquals(2, now.files?.size)
        }

    // What only concerns the synced copy does not hide the backups.
    @Test
    fun withoutSyncedRecords_theBackupsAreThere() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.RECORDS)
            assertEquals(2, now.files?.size)
            val before = files.asked.size
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.COPY_PIN, waiting = 4)
            assertEquals(before, files.asked.size)
        }

    // State matrix: Tap a backup
    @Test
    fun opening_keepsTheOthersWaiting_andGivesTheFileOnce() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            files.hold = CompletableDeferred()
            controller.open(newest)
            assertEquals(newest, now.busy)
            controller.open(older)
            controller.askToDelete(older)
            assertEquals(newest to null, now.busy to now.asked)
            files.hold?.complete(Unit)
            assertEquals(listOf("new.zip"), opened)
            assertNull(now.busy)
        }

    @Test
    fun aFailedDownload_saysSoAtItsRow_untilTheNextTry() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            files.content = Result.Error("x")
            files.hold = CompletableDeferred()
            seen.clear()
            controller.open(newest)
            files.hold?.complete(Unit)
            assertTrue(seen.none { it.notOpened != null && it.busy != null })
            assertEquals(newest, now.notOpened)
            assertTrue(opened.isEmpty())
            files.hold = CompletableDeferred()
            controller.open(older)
            assertNull(now.notOpened)
        }

    @Test
    fun anotherFileWasChosen_theDownloadNoLongerCounts() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            files.hold = CompletableDeferred()
            controller.open(newest)
            controller.stopOpening()
            files.hold?.complete(Unit)
            assertNull(now.busy)
            assertTrue(opened.isEmpty())
        }

    // C33, state matrix: Delete, confirm
    @Test
    fun deleting_asksFirst_andTheRowGoesWhenItIsGone() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            controller.askToDelete(older)
            controller.askToDelete(null)
            controller.delete()
            assertEquals(2, now.files?.size)

            controller.askToDelete(older)
            files.hold = CompletableDeferred()
            seen.clear()
            controller.delete()
            assertEquals(older to 2, now.busy to now.files?.size)
            files.hold?.complete(Unit)
            assertEquals(listOf(newest), now.files)
            assertTrue(seen.none { it.files?.isEmpty() == true })

            files.canDelete = false
            controller.askToDelete(newest)
            controller.delete()
            assertEquals(newest, now.notDeleted)
            assertEquals(listOf(newest), now.files)
        }
}
