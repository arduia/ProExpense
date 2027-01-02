package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** REQ-SYNC-3 R1, R8, R14, R15, R20 and REQ-SYNC-2 R10: one phone's sync, step by step. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncEngineTest {
    private val drive = FakeDrive()
    private val rows = FakeRows().apply { add("2026-12", "lunch") }
    private val old = FakeOldCopy()
    private val local = FakeLocalKeys()
    private val status = FakeStatus()
    private var isOn = true
    private val connectivity = FakeConnectivity()
    private val engine = SyncEngine({ drive }, fakeParts(rows, old, local), status, { isOn }, connectivity) { 42L }

    /** Another phone of the same account. */
    private fun other(
        id: String,
        vararg entries: Pair<String, String>,
    ): Pair<SyncEngine, FakeRows> {
        val theirs = FakeRows(id).apply { entries.forEach { (segment, row) -> add(segment, row) } }
        val parts = fakeParts(theirs, cipher = FakeCipher(id.hashCode()))
        return SyncEngine({ drive }, parts, FakeStatus(), { true }, FakeConnectivity()) { 1L } to theirs
    }

    @Test
    fun firstSync_makesTheKey_sendsTheRows_andWritesTheFormatLast() =
        runTest {
            assertEquals(SyncOutcome.Done(sent = 1, received = 0), engine.sync())

            assertEquals("key-1", drive.uploads.first())
            assertEquals("format.json", drive.uploads.last())
            assertEquals("{\"version\":7}", drive.text("format.json"))
            assertEquals(3, drive.uploads.size)
            assertEquals(Triple(1, 0, 42L), status.success)
        }

    // C2: a sync with nothing new asks one question and moves no file.
    @Test
    fun nothingNew_movesNoFile() =
        runTest {
            engine.sync()
            engine.sync()
            drive.uploads.clear()
            drive.downloads.clear()
            drive.listings = 0

            assertEquals(SyncOutcome.Done(0, 0), engine.sync())

            assertTrue(drive.uploads.isEmpty() && drive.downloads.isEmpty())
            assertEquals(0, drive.listings)
        }

    // R1
    @Test
    fun oneChange_sendsItsSegment_andTheOtherPhoneReadsOnlyThat() =
        runTest {
            rows.add("2026-11", "rent")
            engine.sync()
            val (phoneB, rowsB) = other("phone-b")
            phoneB.sync()
            assertEquals(setOf("lunch", "rent"), rowsB.received.toSet())
            // The key and the format it wrote itself are looked at once more.
            engine.sync()
            drive.uploads.clear()
            drive.downloads.clear()
            rowsB.received.clear()

            rows.add("2026-12", "tea")
            engine.sync()
            phoneB.sync()

            assertEquals(1, drive.uploads.size)
            assertEquals(1, drive.downloads.size)
            assertEquals(listOf("lunch", "tea"), rowsB.received)
        }

    @Test
    fun aTokenDriveDoesNotKnow_readsTheWholeList() =
        runTest {
            engine.sync()
            other("phone-b", "2026-12" to "bus").first.sync()
            listOf(400, 404, 410).forEach { code ->
                rows.received.clear()
                rows.known.values.removeAll { it.owner == "phone-b" }
                drive.tokenError = Result.Error("x", DriveApiException(code))
                assertIs<SyncOutcome.Done>(engine.sync())
                assertEquals(listOf("bus"), rows.received)
            }
        }

    // R8, C9: the newest months first, and a sync that ends in between goes on where it was.
    @Test
    fun newPhone_getsTheNewestMonthsFirst_andContinuesAfterAnInterruption() =
        runTest(UnconfinedTestDispatcher()) {
            other("phone-b", "base" to "food", "photo-61" to "face", "2026-09" to "c", "2026-12" to "a", "2026-11" to "b").first.sync()
            drive.downloads.clear()
            // Key, format, base and two months arrive.
            var left = 5
            drive.beforeDownload = { if (left-- <= 0) throw SyncStopped(SyncFailureKind.OFFLINE) }
            val phases = mutableListOf<SyncPhase>()
            val job = launch { engine.phase.toList(phases) }

            assertEquals(SyncOutcome.Failed(SyncFailureKind.OFFLINE), engine.sync())
            assertEquals(listOf("food", "a", "b"), rows.received)
            assertTrue(SyncPhase.Running(RestoreProgress(listOf("2026-12", "2026-11"), 3)) in phases)

            phases.clear()
            drive.beforeDownload = { yield() }
            engine.sync()
            // REQ-SYNC-3 R43: photos come last and are not counted as months.
            assertEquals(listOf("food", "a", "b", "c", "face"), rows.received)
            val progress = phases.filterIsInstance<SyncPhase.Running>().mapNotNull { it.restore }
            assertEquals(listOf("2026-12", "2026-11"), progress.first().ready)
            assertEquals(3, progress.last().ready.size)

            phases.clear()
            other("phone-c", "2026-10" to "d").first.sync()
            engine.sync()
            assertTrue(phases.none { (it as? SyncPhase.Running)?.restore != null })
            job.cancel()
        }

    // R14, C15
    @Test
    fun aDamagedFile_isSkippedAndReported_andItsOwnerWritesItAgain() =
        runTest {
            val (phoneB, _) = other("phone-b", "2026-11" to "rent", "2026-12" to "bus")
            phoneB.sync()
            drive.damage(drive.segmentIds.first()) { it.copyOf().also { bytes -> bytes[60] = (bytes[60] + 1).toByte() } }

            assertEquals(SyncOutcome.Done(sent = 1, received = 1, damaged = 1), engine.sync())
            assertEquals(listOf("bus"), rows.received)
            assertEquals(1, status.status.value.damagedFiles)
            engine.sync()
            assertEquals(1, status.status.value.damagedFiles)

            phoneB.sync()
            engine.sync()
            assertEquals(setOf("bus", "rent"), rows.received.toSet())
            assertEquals(0, status.status.value.damagedFiles)
        }

    @Test
    fun aFileWithARowThatCannotBeUsed_isADamagedFile() =
        runTest {
            other("phone-b", "2026-11" to FakeRows.BAD_ROW, "2026-12" to "bus").first.sync()

            assertEquals(1, assertIs<SyncOutcome.Done>(engine.sync()).damaged)
            assertEquals(listOf("bus"), rows.received)
        }

    @Test
    fun ownFileThatIsGone_isWrittenAgain() =
        runTest {
            engine.sync()
            engine.sync()
            drive.removeId(drive.segmentIds.single())

            engine.sync()

            assertEquals(1, drive.segmentIds.size)
        }

    // The answer to an upload was lost, so this phone does not know that the file is there.
    @Test
    fun ownFileItDoesNotKnow_isTakenOver_notDoubled() =
        runTest {
            engine.sync()
            rows.known.clear()

            engine.sync()

            assertEquals(1, drive.segmentIds.size)
        }

    // R15, C46
    @Test
    fun aNewerFormat_stopsBeforeAnything() =
        runTest {
            drive.put("format.json", "{\"version\":8}")
            drive.put("expenses.csv", "x")

            assertEquals(SyncOutcome.Failed(SyncFailureKind.NEWER_VERSION), engine.sync())
            assertTrue(drive.uploads.isEmpty())
            assertEquals(null, old.merged)
        }

    @Test
    fun aFormatThatBecomesNewer_isSeenAtTheNextSync() =
        runTest {
            engine.sync()
            drive.put("format.json", "{\"version\":8}")

            repeat(2) { assertEquals(SyncOutcome.Failed(SyncFailureKind.NEWER_VERSION), engine.sync()) }
        }

    // REQ-SHC-3 R19, C22: an app that knows only version 4 stops before it meets a row of this one.
    @Test
    fun theVersionIsRaisedBeforeTheFirstRow() =
        runTest {
            drive.put("format.json", "{\"version\":4}")
            engine.sync()

            assertEquals("format.json", drive.uploads.first { !it.startsWith("key") })
            assertEquals("{\"version\":7}", drive.text("format.json"))
        }

    @Test
    fun anUnreadableFormat_changesNothing() =
        runTest {
            drive.put("format.json", "garbage")

            assertEquals(SyncOutcome.Failed(SyncFailureKind.UNREADABLE), engine.sync())
            assertTrue(drive.uploads.isEmpty())
        }

    // R20, C25: the readable files go only after everything is in the new ones.
    @Test
    fun theOldCopy_isMoved_andAnInterruptionLosesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            drive.put("format.json", "{\"version\":3}")
            drive.put("expenses.csv", "x")
            drive.put("debts.csv", "y")
            val phases = mutableListOf<SyncPhase>()
            val job = launch { engine.phase.toList(phases) }
            for (allowed in 0..2) {
                var left = allowed
                drive.beforeUpload = { if (left-- <= 0) throw SyncStopped(SyncFailureKind.OFFLINE) }
                assertEquals(SyncOutcome.Failed(SyncFailureKind.OFFLINE), engine.sync(), "after $allowed uploads")
                assertTrue(drive.names.containsAll(listOf("expenses.csv", "debts.csv")))
                assertEquals("{\"version\":3}", drive.text("format.json"))
                drive.beforeUpload = {}
                rows.add("2026-12", "row $allowed")
                local.held = null
                drive.remove("key-1")
            }

            assertEquals(2, assertIs<SyncOutcome.Done>(engine.sync()).sent)

            assertEquals(mapOf("expenses.csv" to "x", "debts.csv" to "y"), old.merged)
            assertTrue(drive.names.none { it.endsWith(".csv") })
            assertEquals("{\"version\":7}", drive.text("format.json"))
            assertTrue(SyncPhase.Running(updatePercent = 0) in phases)
            job.cancel()
        }

    @Test
    fun aReadableFileUploadedLater_isMovedToo() =
        runTest {
            engine.sync()
            engine.sync()
            drive.put("expenses.csv", "late")

            engine.sync()

            assertEquals(mapOf("expenses.csv" to "late"), old.merged)
            assertEquals(null, drive.text("expenses.csv"))
        }

    @Test
    fun transportFailures_mapToKinds() =
        runTest {
            drive.listError = Result.Error("x", DriveOfflineException())
            assertEquals(SyncOutcome.Failed(SyncFailureKind.OFFLINE), engine.sync())
            drive.listError = Result.Error("x", DriveAccessNeededException())
            assertEquals(SyncOutcome.Failed(SyncFailureKind.ACCESS_NEEDED), engine.sync())
            drive.listError = null
            drive.uploadError = Result.Error("x", DriveApiException(500))
            assertEquals(SyncOutcome.Failed(SyncFailureKind.DRIVE_ERROR), engine.sync())
            assertEquals(null, status.success)
        }

    // --- The key (R10, R24) ---

    @Test
    fun anotherAccount_cannotOpenTheCopy() =
        runTest {
            other("phone-b", "2026-12" to "bus").first.sync()
            val stranger = SyncEngine({ drive }, fakeParts(rows, accountId = "2002"), status, { true }, connectivity) { 1L }

            assertEquals(SyncOutcome.Failed(SyncFailureKind.UNREADABLE), stranger.sync())
            assertTrue(rows.received.isEmpty())
        }

    @Test
    fun twoPhonesMakeTheFirstKeyAtOnce_andEndWithOneKeyAndAllRows() =
        runTest {
            val (phoneB, rowsB) = other("phone-b", "2026-12" to "bus")
            var isOpen = true
            drive.beforeUpload = {
                if (isOpen) {
                    isOpen = false
                    phoneB.sync()
                }
            }

            repeat(2) {
                engine.sync()
                phoneB.sync()
            }

            assertEquals(1, drive.names.count { it.startsWith("key-") })
            assertEquals(listOf("bus"), rows.received)
            assertEquals(listOf("lunch"), rowsB.received)
        }

    // C40 on the other phones: the copy was deleted and started anew somewhere else.
    @Test
    fun aNewCopyWithAnotherKey_getsAllOwnRowsAgain() =
        runTest {
            engine.sync()
            engine.sync()
            drive.names.toList().forEach { drive.remove(it) }
            val (phoneB, rowsB) = other("phone-b", "2026-12" to "bus")
            phoneB.sync()

            engine.sync()
            phoneB.sync()

            assertEquals(listOf("bus"), rows.received)
            assertEquals(listOf("lunch"), rowsB.received)
            assertEquals(2, drive.segmentIds.size)
        }

    @Test
    fun aCopyWithAPin_asksForIt_andSendsNothing() =
        runTest {
            val cipher = FakeCipher(99)
            drive.put("key-2", KeyFile.make(cipher, "1001", cipher.random(32), 2, "482913", "Old locker").render().decodeToString())

            assertEquals(SyncOutcome.Failed(SyncFailureKind.PIN_NEEDED), engine.sync())
            assertTrue(drive.uploads.isEmpty())
        }

    // C30: a phone that already syncs carries on.
    @Test
    fun aPinAddedElsewhere_doesNotStopThisPhone() =
        runTest {
            engine.sync()
            val key = assertNotNull(local.held)
            drive.put("key-2", KeyFile.make(FakeCipher(99), "1001", key.dataKey, 2, "482913").render().decodeToString())
            rows.add("2026-12", "tea")

            assertIs<SyncOutcome.Done>(engine.sync())
            assertEquals(true, local.held?.hasPin)
        }

    // --- REQ-SYNC-2 and the offline switch (US-MORE-5) ---

    @Test
    fun offlineMode_skipsSync_andGoingBackOnlineLetsItRun() =
        runTest {
            connectivity.setOffline(true)
            assertEquals(SyncOutcome.Skipped, engine.sync())
            assertTrue(drive.uploads.isEmpty())
            assertEquals(null, status.failure)

            connectivity.setOffline(false)
            assertIs<SyncOutcome.Done>(engine.sync())
        }

    @Test
    fun recordsOff_nothingRuns_andNothingIsRecorded() =
        runTest {
            isOn = false

            assertEquals(SyncOutcome.Skipped, engine.sync())
            assertEquals(0, drive.listings)
            assertEquals(null, status.failure)
        }

    // C9: off during a sync ends it before anything is sent, and it is no failure.
    @Test
    fun stoppedSync_sendsNothing_andIsNoFailure() =
        runTest(UnconfinedTestDispatcher()) {
            drive.listGate = CompletableDeferred()
            var outcome: SyncOutcome? = null
            launch { outcome = engine.sync() }
            assertEquals(SyncPhase.Running(), engine.phase.value)

            isOn = false
            engine.stop()

            assertEquals(SyncOutcome.Skipped, outcome)
            assertEquals(SyncPhase.Idle, engine.phase.value)
            assertTrue(drive.uploads.isEmpty())
            assertEquals(null, status.failure)
            assertEquals(null, status.success)
        }

    // R10: records of the old copy that are being merged are all merged, then nothing is sent.
    @Test
    fun stopDuringTheMerge_waitsForAllRecords_andSendsNothing() =
        runTest(UnconfinedTestDispatcher()) {
            drive.put("expenses.csv", "a")
            old.mergeGate = CompletableDeferred()
            launch { engine.sync() }
            var isStopped = false
            launch {
                isOn = false
                engine.stop()
                isStopped = true
            }
            assertEquals(false, isStopped)

            old.mergeGate?.complete(Unit)

            assertTrue(isStopped)
            assertEquals(mapOf("expenses.csv" to "a"), old.merged)
            assertEquals(listOf("key-1"), drive.uploads)
        }

    @Test
    fun afterAStop_theNextSyncRuns() =
        runTest(UnconfinedTestDispatcher()) {
            drive.listGate = CompletableDeferred()
            launch { engine.sync() }
            engine.stop()
            drive.listGate = null

            assertIs<SyncOutcome.Done>(engine.sync())
        }
}
