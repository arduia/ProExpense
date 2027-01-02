package com.arduia.expense.feature.sync

import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-MORE-5 R22 to R28: clearing Google Drive together with this phone. */
class DriveClearingTest : DriveBackupHarness() {
    private lateinit var backup: DriveBackup

    private fun TestScope.clearing(stored: StoredGoogleAccount = account): DriveClearing {
        backup = backup(stored)
        return DriveClearing(backgroundScope, backup, connection, profile, records, remote)
    }

    // R26, C27
    @Test
    fun prepare_bringsWhatOtherPhonesSent_andNamesThem() =
        test {
            OtherPhone().engine.sync()
            rows.others = listOf("Galaxy A54")
            val clearing = clearing()
            assertEquals(CloudCheck.Ready(listOf("Galaxy A54")), clearing.prepare())
            assertEquals(listOf("rent"), rows.received)
            assertTrue(drive.names.isNotEmpty())
        }

    // R26: a copy that this phone does not follow would otherwise be deleted without having been saved.
    @Test
    fun recordsOff_butThereIsACopy_itComesFirst() =
        test {
            OtherPhone().engine.sync()
            assertEquals(CloudCheck.Ready(), clearing(account.copy(recordsOn = false)).prepare())
            assertEquals(listOf("rent"), rows.received)
        }

    // R22
    @Test
    fun recordsOff_andNoCopy_thereIsNothing_andNothingIsSent() =
        test {
            val clearing = clearing(account.copy(recordsOn = false))
            drive.put("profile.enc", "profile")
            assertEquals(CloudCheck.NotPossible(CloudNeed.RECORDS), clearing.prepare())
            assertFalse(connection.recordsOn())
            assertEquals(listOf("profile.enc"), drive.names)
        }

    // R22
    @Test
    fun whatIsMissing_isNamed() =
        test {
            listOf(true, false).forEach { recordsOn ->
                val clearing = clearing(account.copy(recordsOn = recordsOn))
                connectivity.setOffline(true)
                assertEquals(CloudCheck.NotPossible(CloudNeed.ONLINE_MODE), clearing.prepare())
                connectivity.setOffline(false)
                online.value = false
                assertEquals(CloudCheck.NotPossible(CloudNeed.CONNECTION), clearing.prepare())
                online.value = true
                access.standing = DriveAccessResult.NotGiven
                assertEquals(CloudCheck.NotPossible(CloudNeed.ACCESS), clearing.prepare())
                access.standing = DriveAccessResult.Granted("token")
                drive.listError = Result.Error("x", DriveApiException(500))
                assertEquals(CloudCheck.Failed, clearing.prepare())
                drive.listError = null
            }
        }

    // R26
    @Test
    fun aDamagedFile_endsIt() =
        test {
            OtherPhone().engine.sync()
            drive.damage(drive.segmentIds.single()) { it.copyOf(it.size - 1) }
            assertEquals(CloudCheck.Damaged, clearing().prepare())
        }

    // R23, R27, C22: only what the user saved is left.
    @Test
    fun clearing_deletesCopyAndProfile_andKeepsBackups() =
        test {
            val clearing = clearing(account.copy(copyOn = true))
            clearing.prepare()
            drive.put("profile.enc", "profile")
            drive.uploadLarge("a.zip", byteArrayOf(1), BackupMark(1, false))

            assertEquals(CloudDeletion.DONE, clearing.clearEverything())

            assertEquals(setOf("format.json", "a.zip"), drive.names.toSet())
            assertFalse(connection.recordsOn())
            assertEquals(false, connection.account?.copyOn)
            assertEquals(listOf("lunch"), rows.segments.getValue("2026-12"))
        }

    // REQ-PRD-5: the account goes with everything else, and with it the key it was locked with.
    @Test
    fun clearing_deletesTheAccountToo() =
        test {
            val clearing = clearing()
            clearing.prepare()
            drive.put("account-1", "sealed")
            drive.put("account-2", "sealed")
            assertEquals(CloudDeletion.DONE, clearing.clearEverything())
            assertEquals(listOf("format.json"), drive.names)
        }

    // REQ-PRD-5: an account with its key is not a copy of the records.
    @Test
    fun recordsOff_andOnlyTheAccount_isNoCopy() =
        test {
            val clearing = clearing(account.copy(recordsOn = false))
            drive.put("key-1", "key")
            drive.put("account-1", "sealed")
            assertEquals(CloudCheck.NotPossible(CloudNeed.RECORDS), clearing.prepare())
            assertFalse(connection.recordsOn())
        }

    // R28, C28
    @Test
    fun interruptedAnywhere_isNotFinished_andGoesOnFromThere() =
        test {
            val clearing = clearing()
            clearing.prepare()
            drive.put("profile.enc", "profile")
            var broken = "profile.enc"
            drive.beforeDelete = { name ->
                drive.deleteError = Result.Error("x", DriveApiException(500)).takeIf { broken == "" || name == broken }
            }
            assertEquals(CloudDeletion.NOT_FINISHED, clearing.clearEverything())
            broken = "none"
            assertEquals(CloudDeletion.DONE, clearing.clearEverything())
            assertEquals(listOf("format.json"), drive.names)
        }

    // R28: bringing "everything" again would send the entries back into the copy that is being deleted.
    @Test
    fun aHalfDeletedCopy_isNotJoinedAgain() =
        test {
            val clearing = clearing()
            clearing.prepare()
            drive.deleteError = Result.Error("x", DriveApiException(500))
            assertEquals(CloudDeletion.NOT_FINISHED, clearing.clearEverything())
            val uploads = drive.uploads.size
            assertEquals(CloudCheck.Ready(), clearing.prepare())
            assertEquals(uploads, drive.uploads.size)
            assertFalse(connection.recordsOn())
        }

    @Test
    fun refused_changesNothing() =
        test {
            val clearing = clearing()
            clearing.prepare()
            drive.put("profile.enc", "profile")
            drive.uploadError = Result.Error("x", DriveApiException(500))
            assertEquals(CloudDeletion.REFUSED, clearing.clearEverything())
            assertTrue(connection.recordsOn())
            assertEquals("profile", drive.text("profile.enc"))
        }

    // R24, C29
    @Test
    fun deletions_areSent_orFollowLater() =
        test {
            val clearing = clearing()
            clearing.prepare()
            rows.add("2026-12", "deleted")
            online.value = false
            assertFalse(clearing.sendDeletions())
            online.value = true
            drive.uploadError = Result.Error("x", DriveApiException(500))
            assertFalse(clearing.sendDeletions())
            drive.uploadError = null
            assertTrue(clearing.sendDeletions())
            assertFalse(rows.hasSomethingToSend())
            assertEquals(CloudSave.Saved, backup.saveNow())
        }
}
