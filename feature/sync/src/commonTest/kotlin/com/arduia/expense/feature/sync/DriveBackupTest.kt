package com.arduia.expense.feature.sync

import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.feature.sync.profile.FakeAccess
import com.arduia.expense.feature.sync.profile.FakeAccounts
import com.arduia.expense.feature.sync.profile.FakeFolder
import com.arduia.expense.feature.sync.profile.FakePhone
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import com.arduia.expense.feature.sync.profile.GoogleServices
import com.arduia.expense.feature.sync.profile.LocalProfile
import com.arduia.expense.feature.sync.profile.MarkingCipher
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import com.arduia.expense.feature.sync.profile.driveConnection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** REQ-MORE-5 R5, R14, R15, R16 and R21: Google Drive as the proof, and deleting the copy in it. */
@OptIn(ExperimentalCoroutinesApi::class)
class DriveBackupTest {
    private val access = FakeAccess()
    private val accounts = FakeAccounts()
    private val drive = FakeDrive()
    private val rows = FakeRows().apply { add("2026-12", "lunch") }
    private val keys = FakeLocalKeys()
    private val parts = fakeParts(rows, local = keys)
    private val status = FakeStatus()
    private val connectivity = FakeConnectivity()
    private val online = MutableStateFlow(true)
    private val phone = FakePhone(name = "Maya", setUp = true)
    private val account =
        StoredGoogleAccount("maya@example.com", "1001", copyOn = false, recordsOn = true, checked = true)
    private lateinit var engine: SyncEngine
    private lateinit var connection: DriveConnection

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private fun TestScope.backup(stored: StoredGoogleAccount? = account): DriveBackup {
        accounts.stored = stored
        connection = backgroundScope.driveConnection(access, accounts, online, phone)
        val profile =
            GoogleProfileController(
                backgroundScope,
                connection,
                GoogleServices({ FakeFolder() }, { null }, MarkingCipher),
                LocalProfile(phone, phone),
            )
        val remote = { RenewingDriveRemote(connection) { drive } }
        engine = SyncEngine(remote, parts, status, connection.recordsSwitch, connectivity) { 42L }
        val records = RecordSync(engine, status, CountingControl(), parts, MutableStateFlow(0))
        val controller = GoogleDriveController(backgroundScope, connection, profile, records, connectivity)
        return DriveBackup(backgroundScope, controller, connection, records, remote)
    }

    /** Another phone of the same account. */
    private inner class OtherPhone(
        id: String = "phone-b",
    ) {
        val rows = FakeRows(id).apply { add("2026-11", "rent") }
        val keys = FakeLocalKeys()
        val status = FakeStatus()
        var isOn = true
        private val switch =
            object : RecordsSwitch {
                override suspend fun isOn() = this@OtherPhone.isOn

                override suspend fun turnOff() {
                    this@OtherPhone.isOn = false
                }
            }
        val engine =
            SyncEngine(
                { drive },
                fakeParts(rows, local = keys, cipher = FakeCipher(id.hashCode())),
                status,
                switch,
                FakeConnectivity(),
            ) { 1L }
    }

    // R5
    @Test
    fun saved_meansSentAndNothingWaits() =
        test {
            val backup = backup()
            assertEquals(CloudPlace.SignedIn("maya@example.com", waiting = 1), backup.place.first())
            assertEquals(CloudSave.Saved, backup.saveNow())
            assertFalse(rows.hasSomethingToSend())
            assertEquals(CloudPlace.SignedIn("maya@example.com"), backup.place.first())
        }

    // R5, C4
    @Test
    fun whatDriveDoesNotTake_isNotSaved() =
        test {
            val backup = backup()
            drive.uploadError = Result.Error("full", DriveApiException(403))
            assertEquals(CloudSave.Failed, backup.saveNow())
            drive.uploadError = Result.Error("gone", DriveOfflineException())
            assertEquals(CloudSave.NotPossible(CloudNeed.CONNECTION), backup.saveNow())
        }

    // R5, C4
    @Test
    fun aDamagedFile_isNoProof() =
        test {
            OtherPhone().engine.sync()
            drive.damage(drive.segmentIds.single()) { it.copyOf(it.size - 1) }
            assertEquals(CloudSave.Damaged, backup().saveNow())
        }

    // R7: a sync that already runs may have begun before the latest entry.
    @Test
    fun aRunningSync_isWaitedFor_andOneMoreRuns() =
        test {
            val backup = backup()
            drive.listGate = CompletableDeferred()
            val earlier = async { engine.sync() }
            val saving = async { backup.saveNow() }
            assertFalse(saving.isCompleted)
            rows.add("2026-10", "late")
            drive.listGate?.complete(Unit)
            assertIs<SyncOutcome.Done>(earlier.await())
            assertEquals(CloudSave.Saved, saving.await())
            assertFalse(rows.hasSomethingToSend())
        }

    // R21, C21
    @Test
    fun withRecordsOff_anEarlierCopyComesFirst_thenEverythingIsSaved() =
        test {
            OtherPhone().engine.sync()
            val backup = backup(account.copy(recordsOn = false))
            assertEquals(CloudNeed.RECORDS, assertIs<CloudPlace.SignedIn>(backup.place.first()).need)
            assertEquals(CloudSave.Saved, backup.saveNow())
            assertTrue(connection.recordsOn())
            assertEquals(listOf("rent"), rows.received)
        }

    // R21
    @Test
    fun whatIsMissing_isNamed() =
        test {
            val backup = backup()
            connectivity.setOffline(true)
            assertEquals(CloudNeed.ONLINE_MODE, assertIs<CloudPlace.SignedIn>(backup.place.first()).need)
            assertEquals(CloudSave.NotPossible(CloudNeed.ONLINE_MODE), backup.saveNow())
            connectivity.setOffline(false)
            online.value = false
            assertEquals(CloudNeed.CONNECTION, assertIs<CloudPlace.SignedIn>(backup.place.first()).need)
            assertEquals(CloudSave.NotPossible(CloudNeed.CONNECTION), backup.saveNow())
            online.value = true
            mapOf(
                SyncFailureKind.ACCESS_NEEDED to CloudNeed.ACCESS,
                SyncFailureKind.PIN_NEEDED to CloudNeed.COPY_PIN,
                SyncFailureKind.NEWER_VERSION to CloudNeed.APP_UPDATE,
            ).forEach { (kind, need) ->
                status.reset()
                status.recordFailure(kind, 1)
                assertEquals(need, assertIs<CloudPlace.SignedIn>(backup.place.first()).need, "$kind")
            }
        }

    @Test
    fun signedOut_offersTheSignIn_andNothingIsSaved() =
        test {
            val backup = backup(stored = null)
            assertEquals(CloudPlace.SignedOut(), backup.place.first())
            assertEquals(CloudSave.NotPossible(CloudNeed.ACCESS), backup.saveNow())
        }

    // R15, C13: only this phone and Drive change; the other phone finds out and keeps its entries.
    @Test
    fun deleting_leavesNothingToRead_andStopsTheOtherPhone() =
        test {
            val other = OtherPhone().also { it.engine.sync() }
            val backup = backup()
            backup.saveNow()
            other.engine.sync()
            drive.put("profile.enc", "profile")
            val uploads = drive.uploads.size

            assertEquals(CloudDeletion.DONE, backup.deleteCopy())

            assertEquals(setOf("format.json", "profile.enc"), drive.names.toSet())
            assertFalse(connection.recordsOn())
            assertEquals(null, keys.held)
            assertFalse(status.status.value.isDeletionOpen)
            assertEquals(listOf("lunch"), rows.segments.getValue("2026-12"))
            assertEquals(uploads + 1, drive.uploads.size)

            assertEquals(SyncOutcome.Failed(SyncFailureKind.COPY_DELETED), other.engine.sync())
            assertFalse(other.isOn)
            assertTrue(other.keys.held == null)
            assertTrue(other.status.status.value.isCopyDeleted)
            assertEquals(listOf("rent"), other.rows.segments.getValue("2026-11"))
            assertEquals(SyncOutcome.Skipped, other.engine.sync())
            assertEquals(uploads + 1, drive.uploads.size)
        }

    // C14: an earlier version reads the number and stops before it writes anything.
    @Test
    fun theNote_isANewerVersionForEarlierApps() =
        test {
            val backup = backup()
            backup.saveNow()
            backup.deleteCopy()
            val version = Regex("\"version\"\\s*:\\s*(\\d+)").find(drive.text("format.json").orEmpty())
            assertTrue(checkNotNull(version).groupValues[1].toInt() > SyncRun.FORMAT_VERSION)
        }

    // R16
    @Test
    fun turningRecordsOnAgain_makesANewCopy() =
        test {
            val other = OtherPhone().also { it.engine.sync() }
            val backup = backup()
            backup.saveNow()
            backup.deleteCopy()
            other.engine.sync()

            assertEquals(CloudSave.Saved, backup.saveNow())
            assertEquals("{\"version\":4}", drive.text("format.json"))
            other.isOn = true
            assertIs<SyncOutcome.Done>(other.engine.sync())
            assertTrue("lunch" in other.rows.received)
        }

    // R15, C15
    @Test
    fun interrupted_isNotFinished_andTryingAgainEndsIt() =
        test {
            val backup = backup()
            backup.saveNow()
            drive.deleteError = Result.Error("x", DriveApiException(500))
            assertEquals(CloudDeletion.NOT_FINISHED, backup.deleteCopy())
            assertTrue(status.status.value.isDeletionOpen)
            assertFalse(connection.recordsOn())
            online.value = false
            assertEquals(CloudDeletion.NOT_FINISHED, backup.deleteCopy())
            online.value = true
            drive.deleteError = null
            assertEquals(CloudDeletion.DONE, backup.deleteCopy())
            assertEquals(listOf("format.json"), drive.names)
            assertFalse(status.status.value.isDeletionOpen)
        }

    // C15: records turned on instead of trying again must not join what is left.
    @Test
    fun aHalfDeletedCopy_isClearedBeforeANewOneIsMade() =
        test {
            val backup = backup()
            backup.saveNow()
            val old = drive.names.toSet() - "format.json"
            drive.deleteError = Result.Error("x", DriveApiException(500))
            backup.deleteCopy()
            drive.deleteError = null
            assertEquals(CloudSave.Saved, backup.saveNow())
            assertEquals("{\"version\":4}", drive.text("format.json"))
            assertEquals(1, drive.names.count { it.startsWith("key-") })
            assertTrue((drive.names.toSet() intersect (old - "key-1")).isEmpty())
        }

    @Test
    fun nothingDeletedYet_leavesEverythingOn() =
        test {
            val backup = backup()
            backup.saveNow()
            drive.uploadError = Result.Error("x", DriveApiException(500))
            assertEquals(CloudDeletion.REFUSED, backup.deleteCopy())
            assertTrue(connection.recordsOn())
            assertTrue(keys.held != null)
            online.value = false
            assertEquals(CloudDeletion.OFFLINE, backup.deleteCopy())
            assertTrue(connection.recordsOn())
        }

    // A phone that was sending while the copy was deleted.
    @Test
    fun aFileThatArrivesMeanwhile_isDeletedToo() =
        test {
            val backup = backup()
            backup.saveNow()
            var isLate = true
            drive.beforeDelete = {
                if (isLate) {
                    isLate = false
                    drive.upload("late", null, byteArrayOf(1), "label")
                }
            }
            assertEquals(CloudDeletion.DONE, backup.deleteCopy())
            assertEquals(listOf("format.json"), drive.names)
        }
}
