package com.arduia.expense.feature.sync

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** REQ-SYNC-4: the state matrix of TD-SYNC-5, with every state in between (AGENTS.md, Testing Contract rule 10). */
@OptIn(ExperimentalCoroutinesApi::class)
class GoogleDriveCloudStatusTest {
    private val waiting = CloudStatus.Waiting(WaitReason.NEXT_SYNC)
    private val synced = CloudStatus.Synced
    private val syncing = CloudStatus.Syncing

    private val access = FakeAccess()
    private val accounts = FakeAccounts()
    private val drive = FakeDrive()
    private val rows = FakeRows().apply { add("2026-12", "lunch") }
    private val status = FakeStatus().apply { setAuto(true) }
    private val connectivity = FakeConnectivity()
    private val seen = mutableListOf<CloudStatus>()
    private val failedTaps = mutableListOf<WaitReason>()
    private lateinit var engine: SyncEngine

    init {
        accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = false, recordsOn = true)
        access.answersLater = true
    }

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private suspend fun TestScope.controller(): GoogleDriveController {
        val scope = backgroundScope
        val phone = FakePhone()
        val connection = scope.driveConnection(access, accounts, MutableStateFlow(true), phone)
        val services = GoogleServices({ FakeFolder() }, { null }, MarkingCipher)
        val profile = GoogleProfileController(scope, connection, services, LocalProfile(phone, phone))
        val parts = fakeParts(rows)
        engine = SyncEngine({ RenewingDriveRemote(connection) { drive } }, parts, status, connection::recordsOn, connectivity) { 42L }
        val records = RecordSync(engine, status, CountingControl(), parts, MutableStateFlow(0))
        val controller = GoogleDriveController(scope, connection, profile, records, connectivity)
        scope.launch { controller.cloudStatus.toList(seen) }
        scope.launch { controller.tapFailed.toList(failedTaps) }
        settle()
        return controller
    }

    /** Suspends, so that everything waiting for this test runs too. */
    private suspend fun settle(millis: Long = 100) = delay(millis)

    /** Opens the app with everything already sent. */
    private suspend fun TestScope.syncedController(): GoogleDriveController {
        val controller = controller()
        engine.sync()
        settle()
        assertEquals(synced, controller.cloudStatus.value)
        seen.clear()
        seen += synced
        return controller
    }

    // C13
    @Test
    fun opening_showsNothing_thenTheRightSign() =
        test {
            status.recordSuccess(1, 0, 1L)
            accounts.readGate = CompletableDeferred()
            rows.askGate = CompletableDeferred()
            controller()
            assertEquals(listOf<CloudStatus>(CloudStatus.Unknown), seen)
            accounts.readGate?.complete(Unit)
            settle()
            assertEquals(listOf<CloudStatus>(CloudStatus.Unknown), seen)
            rows.askGate?.complete(Unit)
            settle()
            assertEquals(listOf(CloudStatus.Unknown, waiting), seen)
        }

    // C2: from the save to the check, with "waiting" only before the sync.
    @Test
    fun aSavedExpense_waits_syncs_andIsSynced() =
        test {
            syncedController()
            rows.add("2026-12", "tea")
            settle()
            drive.listGate = CompletableDeferred()
            val sync = launch { engine.sync() }
            settle()
            rows.askGate = CompletableDeferred()
            drive.listGate?.complete(Unit)
            sync.join()
            settle()
            assertEquals(listOf(synced, waiting, syncing), seen)
            rows.askGate?.complete(Unit)
            settle()
            assertEquals(listOf(synced, waiting, syncing, synced), seen)
        }

    // C3
    @Test
    fun aChangeThatTheRunningSyncMissed_isNeverCalledSynced() =
        test {
            syncedController()
            rows.add("2026-12", "tea")
            settle()
            // Saved after its month went out, before the sync has ended.
            drive.beforeUpload = { rows.add("2026-10", "late") }
            engine.sync()
            settle()
            assertEquals(listOf(synced, waiting, syncing, waiting), seen)
        }

    // C4
    @Test
    fun aTapWithoutConnection_turnsTheArrows_thenWaits_andSaysWhy() =
        test {
            val controller = syncedController()
            rows.add("2026-12", "tea")
            settle()
            drive.listError = OFFLINE
            controller.tapSync()
            settle()
            assertEquals(syncing, controller.cloudStatus.value)
            assertEquals(emptyList(), failedTaps)
            settle(TAP_SHOWN_MILLIS)
            assertEquals(listOf(synced, waiting, syncing, CloudStatus.Waiting(WaitReason.NO_CONNECTION)), seen)
            assertEquals(listOf(WaitReason.NO_CONNECTION), failedTaps)
        }

    @Test
    fun aTapThatDriveRefused_saysSo() =
        test {
            val controller = syncedController()
            drive.listError = REFUSED
            controller.tapSync()
            settle(TAP_SHOWN_MILLIS + 1)
            assertEquals(listOf(synced, syncing, CloudStatus.Waiting(WaitReason.REFUSED)), seen)
            assertEquals(listOf(WaitReason.REFUSED), failedTaps)
        }

    // C5
    @Test
    fun anAutomaticSyncThatFails_saysNothing() =
        test {
            syncedController()
            drive.listError = OFFLINE
            engine.sync()
            settle()
            assertEquals(CloudStatus.Waiting(WaitReason.NO_CONNECTION), seen.last())
            assertEquals(emptyList(), failedTaps)
        }

    // C6, C7
    @Test
    fun aTapOnSynced_showsTheArrowsLongEnough_andASecondTapDoesNothing() =
        test {
            val controller = syncedController()
            val before = engine.ended.value
            controller.tapSync()
            controller.tapSync()
            settle(TAP_SHOWN_MILLIS - 1)
            assertEquals(listOf(synced, syncing), seen)
            controller.tapSync()
            settle(2)
            assertEquals(listOf(synced, syncing, synced), seen)
            assertEquals(before + 1, engine.ended.value)
            assertEquals(emptyList(), failedTaps)
        }

    // R9
    @Test
    fun aTapSyncs_alsoWithAutomaticSyncOff() =
        test {
            val controller = syncedController()
            status.setAuto(false)
            rows.add("2026-12", "tea")
            settle()
            assertEquals(CloudStatus.Waiting(WaitReason.TAP), controller.cloudStatus.value)
            controller.tapSync()
            settle(TAP_SHOWN_MILLIS + 1)
            assertEquals(synced, controller.cloudStatus.value)
            assertFalse(access.asked.any { it }, "a tap opens no window")
        }

    // R12: off, or waiting for the user, a tap starts nothing here.
    @Test
    fun aTapThatCannotSync_doesNothing() =
        test {
            val controller = syncedController()
            val before = engine.ended.value
            controller.setOffline(true)
            controller.tapSync()
            controller.setOffline(false)
            status.recordFailure(SyncFailureKind.PIN_NEEDED, 1L)
            controller.tapSync()
            settle(TAP_SHOWN_MILLIS)
            assertEquals(before, engine.ended.value)
            assertFalse(syncing in seen)
        }

    @Test
    fun theRightPin_goesStraightToSyncing_thenSynced() =
        test {
            status.recordFailure(SyncFailureKind.PIN_NEEDED, 1L)
            val controller = controller()
            controller.pinEntered()
            settle()
            val pin = CloudStatus.NeedsUser(UserNeed.PIN)
            assertEquals(listOf(pin, syncing, synced), seen)
        }

    // C12
    @Test
    fun onlineModeOff_isOffAtOnce_andBack() =
        test {
            val controller = syncedController()
            rows.add("2026-12", "tea")
            settle()
            controller.setOffline(true)
            settle()
            controller.setOffline(false)
            settle()
            assertEquals(listOf(synced, waiting, CloudStatus.Off(OffReason.PAUSED), waiting), seen)
        }

    // Off to synced: never synced before the first sync has ended.
    @Test
    fun turningRecordsOn_syncs_thenIsSynced() =
        test {
            accounts.stored = accounts.stored?.copy(copyOn = true, recordsOn = false)
            val controller = controller()
            controller.setRecords(true)
            settle()
            assertEquals(listOf(CloudStatus.Off(OffReason.RECORDS_OFF), syncing, synced), seen)
        }

    @Test
    fun removingTheAccount_goesFromSyncedToOff() =
        test {
            val controller = syncedController()
            controller.removeAccount()
            settle()
            assertEquals(listOf(synced, CloudStatus.Off(OffReason.NOT_CONNECTED)), seen)
        }

    @Test
    fun aQuestionThatFails_countsAsWaiting() =
        test {
            syncedController()
            rows.askError = IllegalStateException("database")
            rows.changes.value++
            settle()
            assertEquals(listOf(synced, waiting), seen)
        }

    @Test
    fun manyQuickChanges_areAskedAboutTogether() =
        test {
            syncedController()
            rows.askGate = CompletableDeferred()
            val before = rows.asked
            repeat(50) { rows.add("2026-12", "tea $it") }
            settle()
            rows.askGate?.complete(Unit)
            settle()
            assertEquals(before + 2, rows.asked)
            assertEquals(listOf(synced, waiting), seen)
        }

    private companion object {
        val OFFLINE = Result.Error("offline", DriveOfflineException())
        val REFUSED = Result.Error("full", DriveApiException(403))
    }
}
