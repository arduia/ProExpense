package com.arduia.expense.feature.importexport

import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-MORE-5 R4 to R8: when everything on this phone counts as saved, and every state on the way there. */
@OptIn(ExperimentalCoroutinesApi::class)
class BackupCheckTest {
    private val data = FakePhoneData()
    private val cloud = FakeCloudBackup()
    private val files = FakeBackupFiles()
    private val cloudFiles = FakeCloudFiles()
    private val seen = mutableListOf<BackupState>()
    private lateinit var check: BackupCheck

    private fun test(block: suspend TestScope.() -> Unit) =
        runTest(UnconfinedTestDispatcher()) {
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            check = check(scope)
            check.open()
            scope.launch { check.state.toList(seen) }
            block()
            scope.cancel()
        }

    private fun check(scope: CoroutineScope): BackupCheck {
        val export = ExportGroupedDataUseCase(FakeImportExportRepository())
        return BackupCheck(scope, data, export, cloud, files, cloudFiles)
    }

    private val now get() = check.state.value

    // C3
    @Test
    fun atFirst_nothingIsSaved() =
        test {
            assertFalse(now.isSaved)
            assertFalse(now.isChanged)
        }

    // R5
    @Test
    fun cloud_isSavedOnlyAfterTheCheckEnded() =
        test {
            cloud.hold = CompletableDeferred()
            check.saveInCloud()
            assertEquals(BackupPlace.CLOUD, now.saving)
            check.saveInCloud()
            assertEquals(1, cloud.saves)
            cloud.hold?.complete(Unit)
            assertTrue(now.isInCloud)
            assertTrue(seen.none { it.saving != null && it.isSaved })
        }

    // C4
    @Test
    fun cloud_failedOrDamaged_doesNotCount_andSaysWhy() =
        test {
            listOf(CloudSave.Failed, CloudSave.Damaged, CloudSave.NotPossible(CloudNeed.CONNECTION)).forEach {
                cloud.answer = it
                check.saveInCloud()
                assertFalse(now.isSaved)
                assertEquals(it, now.cloudProblem)
            }
            assertEquals(CloudNeed.CONNECTION, now.need)
            cloud.answer = CloudSave.Saved
            check.saveInCloud()
            assertTrue(now.isSaved)
            assertEquals(null, now.cloudProblem)
        }

    // C21
    @Test
    fun entriesThatArriveWhileSaving_areSavedToo() =
        test {
            cloud.whileSaving = { if (cloud.saves == 1) data.change() }
            check.saveInCloud()
            assertEquals(2, cloud.saves)
            assertTrue(now.isInCloud)
        }

    @Test
    fun dataThatNeverSettles_isNotSaved() =
        test {
            cloud.whileSaving = data::change
            check.saveInCloud()
            assertFalse(now.isSaved)
            assertEquals(CloudSave.Failed, now.cloudProblem)
        }

    // R7, C6
    @Test
    fun aChangeAfterSaving_undoesIt_untilSavedAgain() =
        test {
            check.saveInCloud()
            data.change()
            assertFalse(now.isSaved)
            assertTrue(now.isChanged)
            assertFalse(check.isStillSaved())
            check.saveInCloud()
            assertTrue(check.isStillSaved())
            assertFalse(now.isChanged)
        }

    // R5: the copy was deleted, turned off, left or changed for another one, from Cloud sync or from another phone.
    @Test
    fun aSaveInTheCloud_endsWithItsCopy() =
        test {
            val withCopy = cloud.place.value
            val noLongerThere =
                listOf(
                    CloudPlace.SignedIn("maya@example.com", need = CloudNeed.RECORDS),
                    CloudPlace.SignedOut(),
                    CloudPlace.SignedIn("other@example.com"),
                )
            noLongerThere.forEach { place ->
                check.saveInCloud()
                assertTrue(now.isInCloud)
                cloud.place.value = place
                assertFalse(now.isSaved, "$place")
                cloud.place.value = withCopy
                assertFalse(check.isStillSaved(), "$place")
            }
            check.saveInCloud()
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.CONNECTION)
            assertTrue(now.isInCloud)
        }

    // R7: the file stays old when only the cloud has the change.
    @Test
    fun eachPlaceCountsForItself() =
        test {
            check.makeFile("secret")
            check.placeChosen("content://place")
            assertTrue(now.isInFile)
            data.change()
            check.saveInCloud()
            assertTrue(now.isInCloud)
            assertFalse(now.isInFile)
            assertFalse(now.isChanged)
        }

    // R6, R8
    @Test
    fun aFile_isSavedOnceItIsTheSameAtItsPlace() =
        test {
            files.hold = CompletableDeferred()
            check.askPassword(true)
            assertTrue(now.isAskingPassword)
            check.makeFile("secret")
            assertFalse(now.isAskingPassword)
            assertEquals(BackupPlace.FILE, now.saving)
            assertEquals(null, now.toPlace)
            files.hold?.complete(Unit)
            assertEquals("a.zip", now.toPlace?.name)
            files.hold = CompletableDeferred()
            check.placeChosen("content://place")
            assertFalse(now.isSaved)
            files.hold?.complete(Unit)
            assertTrue(now.isInFile)
            assertEquals(null, now.saving)
            assertEquals(1, files.discarded.size)
            assertEquals(listOf("secret"), files.passwords)
            assertTrue(seen.none { "secret" in it.toString() })
        }

    // C5
    @Test
    fun aFileThatIsNotTheSame_isNotSaved() =
        test {
            files.isSameAtPlace = false
            check.makeFile("")
            check.placeChosen("content://place")
            assertFalse(now.isSaved)
            assertTrue(now.hasFileFailed)
            assertEquals(null, now.saving)
        }

    // C5
    @Test
    fun aFileThatCannotBeMade_isNotSaved() =
        test {
            files.canMake = false
            check.makeFile("")
            assertTrue(now.hasFileFailed)
            assertEquals(null, now.toPlace)
            files.canMake = true
            check.makeFile("")
            assertFalse(now.hasFileFailed)
            check.placeNotOffered()
            assertTrue(now.hasFileFailed)
        }

    // C5: that is a choice, not an error.
    @Test
    fun closingTheSaveWindow_savesNothing_andSaysNothing() =
        test {
            check.makeFile("")
            check.placeChosen(null)
            assertFalse(now.isSaved)
            assertFalse(now.hasFileFailed)
            assertEquals(null, now.saving)
            assertEquals(1, files.discarded.size)
        }

    // C6: the file holds what was there when it was written.
    @Test
    fun aChangeWhileTheSaveWindowIsOpen_isNotInTheFile() =
        test {
            check.makeFile("")
            data.change()
            check.placeChosen("content://place")
            assertFalse(now.isInFile)
            assertTrue(now.isChanged)
        }

    @Test
    fun leavingTheScreen_stopsWaiting() =
        test {
            cloud.hold = CompletableDeferred()
            check.saveInCloud()
            check.stopWaiting()
            assertEquals(null, now.saving)
            cloud.hold?.complete(Unit)
            assertFalse(now.isSaved)
        }

    // The process can end behind Android's save window; the place still comes back.
    @Test
    fun afterARestart_thePlaceIsStillTaken_andThePasswordWasNotKept() =
        test {
            check.makeFile("secret")
            val kept = check.snapshot()
            assertTrue("secret" !in kept)
            val second = check(CoroutineScope(UnconfinedTestDispatcher(testScheduler)))
            second.restore(kept)
            second.open()
            assertEquals(BackupPlace.FILE, second.state.value.saving)
            second.placeChosen("content://place")
            assertTrue(second.state.value.isInFile)
            assertTrue(
                second.state.value.file
                    ?.hasPassword == true,
            )
            second.close()
        }

    @Test
    fun closing_forgetsTheProof() =
        test {
            check.saveInCloud()
            check.close()
            check.open()
            assertFalse(now.isSaved)
            assertFalse(now.isChanged)
        }

    // R21
    @Test
    fun theAccountsOwnNeed_comesBeforeTheLastTry() =
        test {
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", CloudNeed.RECORDS)
            assertEquals(CloudNeed.RECORDS, now.need)
            cloud.place.value = CloudPlace.SignedOut(need = CloudNeed.CONNECTION)
            assertEquals(CloudNeed.CONNECTION, now.need)
            check.signIn()
            assertEquals(1, cloud.signIns)
        }

    @Test
    fun aFailedExport_isNoFile() =
        runTest(UnconfinedTestDispatcher()) {
            val broken = FakeImportExportRepository(exportGroupedResult = Result.Error("x"))
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            val check = BackupCheck(scope, data, ExportGroupedDataUseCase(broken), cloud, files, cloudFiles)
            check.makeFile("")
            assertTrue(check.state.value.hasFileFailed)
            scope.cancel()
        }

    // R25, C25, C26: what is synced will be cleared, so it is no backup any more.
    @Test
    fun clearingTheCloudToo_aFinishedSyncDoesNotCount() =
        test {
            check.saveInCloud()
            assertTrue(now.isSaved)
            seen.clear()
            check.setClearingCloud(true)
            assertFalse(now.isSaved)
            assertFalse(now.isChanged)
            assertTrue(seen.drop(1).none { it.isSaved })
            check.setClearingCloud(false)
            assertTrue(now.isSaved)
        }

    // R25, R27, C31
    @Test
    fun aFileInTheCloud_countsOnceItWasReadBack() =
        test {
            check.setClearingCloud(true)
            check.saveFile(BackupPlace.CLOUD)
            assertTrue(now.isAskingPassword)
            assertEquals(BackupPlace.CLOUD, now.askingFor)
            cloudFiles.hold = CompletableDeferred()
            seen.clear()
            check.makeFile("secret")
            assertEquals(BackupPlace.CLOUD, now.saving)
            cloudFiles.hold?.complete(Unit)
            assertTrue(now.isInCloud)
            assertTrue(seen.none { it.isSaved && it.saving != null })
            assertTrue(seen.none { it.toPlace != null || it.saving == BackupPlace.FILE })
            // 412 expenses, 6 loans and 9 friends.
            assertEquals(427 to true, cloudFiles.saved.single().let { it.records to it.hasPassword })
        }

    @Test
    fun theCloudDoesNotTakeTheFile_itIsNotSaved_andSaysWhy() =
        test {
            check.setClearingCloud(true)
            listOf(CloudSave.Failed, CloudSave.NotPossible(CloudNeed.CONNECTION)).forEach {
                cloudFiles.answer = it
                check.saveFile(BackupPlace.CLOUD)
                check.makeFile("")
                assertFalse(now.isSaved)
                assertEquals(it, now.cloudProblem)
            }
            files.canMake = false
            data.change()
            check.saveFile(BackupPlace.CLOUD)
            check.makeFile("")
            assertEquals(CloudSave.Failed, now.cloudProblem)
        }

    // ⑫: one file for both places, and one password.
    @Test
    fun theSecondPlace_getsTheSameFile_withoutAskingAgain() =
        test {
            check.setClearingCloud(true)
            check.saveFile(BackupPlace.CLOUD)
            check.makeFile("secret")
            check.saveFile(BackupPlace.FILE)
            assertFalse(now.isAskingPassword)
            assertEquals(now.made, now.toPlace)
            check.placeChosen(null)
            assertTrue(files.discarded.isEmpty())
            check.saveFile(BackupPlace.FILE)
            check.placeChosen("content://place")
            assertTrue(now.isInCloud && now.isInFile)
            assertEquals(listOf("secret"), files.passwords)
            check.stopFollowing()
            assertEquals(1, files.discarded.size)
        }

    // R7
    @Test
    fun aChange_undoesBoth_andNeedsAPasswordAgain() =
        test {
            check.setClearingCloud(true)
            check.saveFile(BackupPlace.CLOUD)
            check.makeFile("secret")
            data.change()
            assertTrue(now.isChanged)
            assertFalse(check.isStillSaved())
            check.saveFile(BackupPlace.CLOUD)
            assertTrue(now.isAskingPassword)
        }

    @Test
    fun aFileInTheCloud_staysWithoutRecords_butNotWithoutItsAccount() =
        test {
            check.setClearingCloud(true)
            check.saveFile(BackupPlace.CLOUD)
            check.makeFile("")
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", CloudNeed.RECORDS)
            assertTrue(now.isInCloud)
            assertEquals(null, now.need)
            cloud.place.value = CloudPlace.SignedOut()
            assertFalse(now.isInCloud)
        }

    @Test
    fun afterARestart_theCloudIsStillToBeCleared_andItsFileStillCounts() =
        test {
            check.setClearingCloud(true)
            check.saveFile(BackupPlace.CLOUD)
            check.makeFile("secret")
            check.saveFile(BackupPlace.FILE)
            val second = check(CoroutineScope(UnconfinedTestDispatcher(testScheduler)))
            second.restore(check.snapshot())
            second.open()
            assertTrue(second.state.value.isClearingCloud)
            assertTrue(second.state.value.isInCloud)
            second.placeChosen("content://place")
            assertTrue(second.state.value.isInFile)
            second.close()
        }
}
