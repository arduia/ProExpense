package com.arduia.expense.feature.sync

import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.NewCloudBackup
import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** REQ-MORE-5 R27, R29 and R30: the user's ZIPs in Drive's private folder. */
class DriveBackupFilesTest : DriveBackupHarness() {
    private val content = byteArrayOf(1, 2, 3)
    private lateinit var backup: DriveBackup

    private fun TestScope.files(): DriveBackupFiles {
        backup = backup()
        return DriveBackupFiles(backgroundScope, backup, connection, remote)
    }

    private fun zip(
        name: String = "a.zip",
        hasPassword: Boolean = false,
    ) = NewCloudBackup(name, records = 450, hasPassword = hasPassword, content = content)

    private suspend fun DriveBackupFiles.found() = assertIs<CloudBackups.Found>(list()).files

    // R27, R29
    @Test
    fun saved_isReadBack_andListedNewestFirst() =
        test {
            val files = files()
            assertEquals(emptyList(), files.found())
            assertEquals(CloudSave.Saved, files.save(zip("a.zip")))
            assertEquals(CloudSave.Saved, files.save(zip("b.zip", hasPassword = true)))

            val found = files.found()
            assertEquals(listOf("b.zip", "a.zip"), found.map(CloudBackupFile::name))
            assertEquals(listOf(true, false), found.map(CloudBackupFile::hasPassword))
            assertTrue(found.all { it.records == 450 && it.savedAtEpochMillis > 1_700_000_000_000 })
            assertContentEquals(content, assertIs<Result.Success<ByteArray>>(files.open(found.first().id)).data)
        }

    // R27, C31
    @Test
    fun aFileThatDiffers_isNotSaved_andIsRemoved() =
        test {
            val files = files()
            drive.spoil = { it.copyOf(it.size - 1) }
            assertEquals(CloudSave.Failed, files.save(zip()))
            assertEquals(emptyList(), drive.names)
        }

    // C31
    @Test
    fun whatDriveDoesNotTake_isNotSaved() =
        test {
            val files = files()
            drive.uploadError = Result.Error("full", DriveApiException(403))
            assertEquals(CloudSave.Failed, files.save(zip()))
            drive.uploadError = Result.Error("gone", DriveOfflineException())
            assertEquals(CloudSave.NotPossible(CloudNeed.CONNECTION), files.save(zip()))
        }

    // R27: "Saved" is said only after the answer to the second question.
    @Test
    fun saving_lastsUntilTheFileWasReadBack() =
        test {
            val files = files()
            val gate = CompletableDeferred<Unit>()
            drive.beforeDownload = { gate.await() }
            val saving = async { files.save(zip()) }
            assertEquals(listOf("a.zip"), drive.names)
            assertFalse(saving.isCompleted)
            gate.complete(Unit)
            assertEquals(CloudSave.Saved, saving.await())
        }

    // C32
    @Test
    fun whatIsMissing_isNamed() =
        test {
            val files = files()
            connectivity.setOffline(true)
            assertEquals(CloudBackups.NotPossible(CloudNeed.ONLINE_MODE), files.list())
            connectivity.setOffline(false)
            online.value = false
            assertEquals(CloudBackups.NotPossible(CloudNeed.CONNECTION), files.list())
            online.value = true
            access.standing = DriveAccessResult.NotGiven
            assertEquals(CloudBackups.NotPossible(CloudNeed.ACCESS), files.list())
            assertFalse(access.asked.last())
            files.list(mayAsk = true)
            assertTrue(access.asked.last())
            access.standing = DriveAccessResult.Granted("token")
            drive.listError = Result.Error("x", DriveApiException(500))
            assertEquals(CloudBackups.Failed, files.list())
        }

    // R30, C33
    @Test
    fun deleting_removesThisBackupOnly() =
        test {
            val files = files()
            files.save(zip("a.zip"))
            files.save(zip("b.zip"))
            drive.deleteError = Result.Error("x", DriveApiException(500))
            assertFalse(files.delete(files.found().first().id))
            drive.deleteError = null
            assertTrue(files.delete(files.found().first().id))
            assertEquals(listOf("a.zip"), files.found().map { it.name })
        }

    // R27, C30: neither clearing nor making a new copy where one was deleted.
    @Test
    fun aBackup_outlivesTheCopy() =
        test {
            val files = files()
            backup.saveNow()
            files.save(zip())
            // It is news to the next sync, which must not take it for a file of the copy.
            assertEquals(CloudSave.Saved, backup.saveNow())
            assertEquals(CloudDeletion.DONE, backup.deleteCopy())
            assertEquals(listOf("a.zip"), files.found().map { it.name })
            assertEquals(CloudSave.Saved, backup.saveNow())
            assertEquals(listOf("a.zip"), files.found().map { it.name })
            assertEquals(CloudSave.Saved, backup.saveNow())
        }

    // The list of changes stays short: a backup does not make every phone read the whole folder.
    @Test
    fun aNewBackup_doesNotMakeTheSyncListEverything() =
        test {
            val files = files()
            // The second one has seen the first files of the copy itself.
            repeat(2) { engine.sync() }
            files.save(zip())
            val before = drive.listings
            engine.sync()
            assertEquals(before, drive.listings)
        }
}
