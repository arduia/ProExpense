package com.arduia.expense.feature.importexport

import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupPlace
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val NOW = 1_000_000_000L
private const val RECORDS = 427

/** REQ-IE-2 R2 to R11: the Back up tab, every state between a tap and its result. */
class BackupSessionTest {
    private var phone = FakePhoneData()
    private val cloud = FakeCloudBackup().apply { place.value = CloudPlace.SignedIn("maya@example.com") }
    private val cloudFiles = FakeCloudFiles()
    private val files = FakeBackupFiles()
    private val last = FakeLastBackup()
    private val repository = FakeImportExportRepository()
    private val seen = mutableListOf<BackupPageState>()
    private lateinit var session: BackupSession
    private val now get() = session.state.value

    private fun TestScope.session(): Pair<BackupSession, CoroutineScope> {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        val restore = RestoreSession(scope, repository, FakeReader(), phone, last, FakeAccountBackup(), cloud, cloudFiles)
        val export = ExportGroupedDataUseCase(repository)
        return BackupSession(scope, phone, export, files, cloud, cloudFiles, last, restore) { NOW } to scope
    }

    private fun test(body: suspend TestScope.() -> Unit) =
        runTest {
            val (made, scope) = session()
            session = made
            scope.launch { session.state.toList(seen) }
            body()
            scope.coroutineContext[Job]?.cancel()
        }

    private fun saveFile(password: String = "") {
        session.choose(BackupPlace.FILE)
        session.backUp()
        session.save(password)
    }

    private fun saveInDrive(password: String = "") {
        session.choose(BackupPlace.CLOUD)
        session.backUp()
        session.save(password)
    }

    // R2, state matrix: Backup, opening
    @Test
    fun noTabIsChosenWhileCounting_andItNeverChangesByItselfAfterwards() {
        phone = FakePhoneData(amounts = null)
        test {
            session.open()
            assertNull(now.tab)
            assertFalse(now.isEmpty || now.canBackUp)

            phone.amounts.value = SOME
            assertEquals(BackupTab.BACK_UP, now.tab)
            phone.amounts.value = DataAmounts()
            assertEquals(BackupTab.BACK_UP, now.tab)
            assertEquals(listOf(null, BackupTab.BACK_UP), seen.map { it.tab }.distinct())
            assertTrue(cloudFiles.asked.isEmpty(), "Drive is not asked before someone wants to restore")
        }
    }

    // C8
    @Test
    fun withNothingRecorded_itOpensOnRestore_andTheButtonIsOff() {
        phone = FakePhoneData(DataAmounts())
        test {
            session.open()
            assertEquals(BackupTab.RESTORE, now.tab)
            assertEquals(1, cloudFiles.asked.size)
            session.show(BackupTab.BACK_UP)
            assertTrue(now.isEmpty)
            session.backUp()
            assertFalse(now.canBackUp || now.isAskingPassword)
        }
    }

    @Test
    fun aTabTheUserChoseWhileCounting_stays() {
        phone = FakePhoneData(amounts = null)
        test {
            session.open()
            session.show(BackupTab.RESTORE)
            phone.amounts.value = SOME
            assertEquals(BackupTab.RESTORE, now.tab)
        }
    }

    // R5
    @Test
    fun thePlace_isAFile_untilDriveWasUsed_andAlwaysWithoutGoogle() =
        test {
            session.open()
            assertEquals(BackupPlace.FILE, now.place)
            last.backup.value = LastBackup(1, 2, LastBackupPlace.DRIVE, "v0")
            assertEquals(BackupPlace.CLOUD, now.place)
            cloud.place.value = CloudPlace.Unavailable
            assertEquals(BackupPlace.FILE, now.place)
        }

    // C1, state matrix: Back up, save
    @Test
    fun savingInDrive_isShownUntilItWasChecked_thenTheResult() =
        test {
            session.open()
            session.choose(BackupPlace.CLOUD)
            assertTrue(cloudFiles.asked.isEmpty() && cloudFiles.saved.isEmpty(), "choosing sends nothing")
            session.backUp()
            session.backUp()
            assertTrue(now.isAskingPassword)

            cloudFiles.hold = CompletableDeferred()
            seen.clear()
            session.save("s3cret")
            assertEquals(BackupPlace.CLOUD, now.saving)
            assertFalse(now.isAskingPassword || now.canBackUp)
            session.backUp()
            session.save("again")
            assertNull(last.backup.value)
            cloudFiles.found = CloudBackups.Found(listOf(CloudBackupFile("9", "a.zip", NOW - 5, RECORDS)))
            cloudFiles.hold?.complete(Unit)

            assertEquals(listOf("s3cret"), files.passwords)
            assertEquals(listOf(true), files.locked)
            assertEquals(RECORDS to true, cloudFiles.saved.single().let { it.records to it.hasPassword })
            val saved = assertNotNull(now.saved)
            assertEquals("maya@example.com" to RECORDS, saved.email to saved.records)
            assertEquals(LastBackup(NOW - 5, RECORDS, LastBackupPlace.DRIVE, "v1"), last.backup.value)
            val order = seen.map { Triple(it.saving != null, it.saved != null, it.failed != null) }.distinct()
            assertEquals(listOf(Triple(true, false, false), Triple(false, true, false)), order)

            session.back()
            assertTrue(now.isOpen && now.saved == null && now.tab == BackupTab.BACK_UP)
            assertFalse(now.isChanged)
            assertEquals(1, files.discarded.size)
            // C7
            phone.change()
            assertTrue(now.isChanged)
        }

    // C2
    @Test
    fun aFile_worksOfflineAndWithoutAnAccountOrPassword() =
        test {
            cloud.place.value = CloudPlace.SignedOut(need = CloudNeed.CONNECTION)
            session.open()
            assertTrue(now.canBackUp)
            saveFile()
            assertEquals("a.zip", now.toPlace?.name)
            session.placeChosen("content://here")
            assertEquals(false to null, now.saved?.let { it.file.hasPassword to it.email })
            assertEquals(LastBackup(NOW, RECORDS, LastBackupPlace.FILE, "v1"), last.backup.value)
        }

    // C3
    @Test
    fun closingAndroidsWindow_isNoError() =
        test {
            session.open()
            saveFile()
            session.placeChosen(null)
            assertNull(now.failed ?: now.saving ?: now.toPlace)
            assertTrue(now.canBackUp)
            assertEquals(1, files.discarded.size)
            session.backUp()
            assertTrue(now.isAskingPassword)
            assertNull(last.backup.value)
        }

    // C4: the same backup once more, without its password; a new one after a change.
    @Test
    fun whatCouldNotBeSaved_saysSo_andTheLastBackupStays() =
        test {
            val before = LastBackup(1, 2, LastBackupPlace.FILE, "v0")
            last.backup.value = before
            session.open()
            files.isSameAtPlace = false
            saveFile("s3cret")
            session.placeChosen("content://full")
            assertTrue(now.hasFailed)
            assertEquals(before, last.backup.value)

            session.backUp()
            assertFalse(now.isAskingPassword)
            assertEquals("a.zip", now.toPlace?.name)
            session.placeChosen("content://full")
            phone.change()
            session.backUp()
            assertTrue(now.isAskingPassword)
            assertEquals(listOf("s3cret"), files.passwords)

            session.closePassword()
            session.choose(BackupPlace.CLOUD)
            assertFalse(now.hasFailed, "the reason belongs to the place it concerns")
            cloudFiles.answer = CloudSave.Failed
            saveInDrive()
            assertTrue(now.hasFailed)
            cloudFiles.answer = CloudSave.Saved
            session.backUp()
            assertNotNull(now.saved)
        }

    @Test
    fun aBackupThatCannotBeWritten_isAFailureToo() =
        test {
            session.open()
            files.canMake = false
            saveFile()
            assertEquals(BackupPlace.FILE, now.failed)
            repository.exportGroupedResult = Result.Error("x")
            saveFile()
            assertEquals(BackupPlace.FILE, now.failed)
            files.canMake = true
            repository.exportGroupedResult = Result.Success(emptyMap())
            saveFile()
            session.placeNotOffered()
            assertEquals(BackupPlace.FILE to null, now.failed to now.saving)
        }

    // C5: only what keeps a file from being saved counts, and the choice stays.
    @Test
    fun whenDriveCannotBeUsed_theButtonIsOff_andTheChoiceStays() =
        test {
            session.open()
            session.choose(BackupPlace.CLOUD)
            for (need in listOf(CloudNeed.ONLINE_MODE, CloudNeed.CONNECTION, CloudNeed.ACCESS)) {
                cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = need)
                assertEquals(need to false, now.need to now.canBackUp)
                assertEquals(BackupPlace.CLOUD, now.place)
            }
            for (need in listOf(CloudNeed.RECORDS, CloudNeed.COPY_PIN, CloudNeed.APP_UPDATE)) {
                cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = need)
                assertTrue(now.canBackUp)
            }
            cloud.place.value = CloudPlace.SignedOut()
            assertFalse(now.canBackUp)
            session.signIn()
            assertEquals(false, cloud.isRecordsAsked)
        }

    @Test
    fun askingDriveAgain_showsWhatStillStandsInTheWay() =
        test {
            session.open()
            session.choose(BackupPlace.CLOUD)
            cloudFiles.answer = CloudSave.NotPossible(CloudNeed.ACCESS)
            saveInDrive()
            assertEquals(CloudNeed.ACCESS to null, now.need to now.failed)
            cloudFiles.found = CloudBackups.NotPossible(CloudNeed.CONNECTION)
            session.askCloud()
            assertEquals(CloudNeed.CONNECTION, now.need)
            cloudFiles.found = CloudBackups.Failed
            session.askCloud()
            assertEquals(CloudNeed.CONNECTION, now.need)
            cloudFiles.found = CloudBackups.Found(emptyList())
            session.askCloud()
            assertTrue(now.canBackUp)
            assertTrue(cloudFiles.asked.all { it })
        }

    // Annotation 4: the result of a save waits on the page.
    @Test
    fun leavingWhileSaving_goesOn_andTheResultWaits() =
        test {
            session.open()
            cloudFiles.hold = CompletableDeferred()
            saveInDrive()
            session.back()
            assertFalse(now.isOpen)
            cloudFiles.hold?.complete(Unit)
            assertNotNull(last.backup.value)
            session.open()
            assertNotNull(now.saved)
            session.back()
            session.back()
            assertEquals(BackupPageState(), now)
        }

    @Test
    fun leavingBeforeAndroidsWindow_opensNoneOverAnotherPage() =
        test {
            session.open()
            files.hold = CompletableDeferred()
            saveFile()
            session.back()
            files.hold?.complete(Unit)
            assertEquals(BackupPageState(), now)
        }

    // C20
    @Test
    fun deletingTheLastBackupInDrive_forgetsIt_andNoOther() =
        test {
            val newest = CloudBackupFile("2", "a.zip", NOW + 700, RECORDS)
            val older = CloudBackupFile("1", "a.zip", NOW - 9_000_000, RECORDS)
            cloudFiles.found = CloudBackups.Found(listOf(newest, older))
            last.backup.value = LastBackup(NOW, RECORDS, LastBackupPlace.DRIVE, "v1")
            session.open()
            session.show(BackupTab.RESTORE)
            val backups = session.restore.backups
            backups.askToDelete(older)
            backups.delete()
            assertNotNull(now.last)
            backups.askToDelete(newest)
            backups.delete()
            assertNull(now.last)
        }

    @Test
    fun behindAndroidsWindow_whatIsOpenIsKept_butNoPassword() =
        test {
            session.open()
            saveFile("s3cret")
            val words = session.snapshot()
            assertTrue(words.none { "s3cret" in it })
            val (next, scope) = session()
            next.restore(words)
            assertEquals(
                "a.zip" to BackupTab.BACK_UP,
                next.state.value.toPlace
                    ?.name to next.state.value.tab,
            )
            next.placeChosen("content://here")
            assertEquals(
                RECORDS,
                next.state.value.saved
                    ?.records,
            )
            scope.coroutineContext[Job]?.cancel()
            session.close()
            assertTrue(session.state.value.saving != null)
        }
}
