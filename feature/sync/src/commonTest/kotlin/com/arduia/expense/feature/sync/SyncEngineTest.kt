package com.arduia.expense.feature.sync

import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatus
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class FakeDrive : DriveRemoteDataSource {
    val files = mutableMapOf<String, String>()
    val uploads = mutableListOf<String>()
    var listError: Result.Error? = null
    var uploadError: Result.Error? = null
    var listGate: CompletableDeferred<Unit>? = null

    override suspend fun listFiles(): Result<List<RemoteFile>> {
        listGate?.await()
        return listError ?: Result.Success(files.keys.map { RemoteFile("id-$it", it) })
    }

    override suspend fun download(fileId: String): Result<ByteArray> =
        Result.Success(files.getValue(fileId.removePrefix("id-")).encodeToByteArray())

    override suspend fun upload(
        name: String,
        existingFileId: String?,
        bytes: ByteArray,
    ): Result<RemoteFile> {
        uploadError?.let { return it }
        uploads += name
        files[name] = bytes.decodeToString()
        return Result.Success(RemoteFile("id-$name", name))
    }
}

internal class FakeData(
    var local: Map<String, String> = mapOf("expenses.csv" to "a", "debts.csv" to "b"),
) : SyncDataRepository {
    var merged: Map<String, String>? = null
    var mergeGate: CompletableDeferred<Unit>? = null

    override suspend fun exportFiles(): Result<Map<String, String>> = Result.Success(local)

    override suspend fun mergeRemote(files: Map<String, String>): Result<MergeReport> {
        mergeGate?.await()
        merged = files
        return Result.Success(MergeReport(received = files.size, toSend = local.size))
    }

    override fun observeChangeToken(): Flow<Long> = emptyFlow()
}

internal class FakeStatus : SyncStatusRepository {
    private val flow = MutableStateFlow(SyncStatus())
    override val status: StateFlow<SyncStatus> = flow
    var success: Triple<Int, Int, Long>? = null
    var failure: SyncFailureKind? = null

    override fun setAuto(enabled: Boolean) {
        flow.value = flow.value.copy(autoEnabled = enabled)
    }

    override fun setWifiOnly(wifiOnly: Boolean) {
        flow.value = flow.value.copy(wifiOnly = wifiOnly)
    }

    override fun recordSuccess(
        sent: Int,
        received: Int,
        atEpochMillis: Long,
    ) {
        success = Triple(sent, received, atEpochMillis)
        val isFirst = flow.value.lastSuccessAtEpochMillis == null && received > 0
        flow.value =
            flow.value.copy(
                lastSuccessAtEpochMillis = atEpochMillis,
                lastSent = sent,
                lastReceived = received,
                lastWasFirstSync = isFirst,
                lastFailure = null,
            )
    }

    override fun recordFailure(
        kind: SyncFailureKind,
        atEpochMillis: Long,
    ) {
        failure = kind
        flow.value = flow.value.copy(lastFailure = kind, lastFailureAtEpochMillis = atEpochMillis)
    }

    override fun reset() {
        flow.value = SyncStatus()
    }

    override fun keepEarlierDefaults() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class SyncEngineTest {
    private val drive = FakeDrive()
    private val data = FakeData()
    private val status = FakeStatus()
    private var isOn = true
    private val connectivity = FakeConnectivity()
    private val engine = SyncEngine({ drive }, data, status, { isOn }, connectivity) { 42L }

    // REQ-SYNC-1 R1/R3: first sync sends the file set and writes format.json last.
    @Test
    fun firstSync_uploadsFilesThenFormatJson() =
        runTest {
            val outcome = engine.sync()

            assertIs<SyncOutcome.Done>(outcome)
            assertEquals(listOf("expenses.csv", "debts.csv", "format.json"), drive.uploads)
            assertEquals("{\"version\":3}", drive.files["format.json"])
            assertEquals(Triple(2, 0, 42L), status.success)
        }

    // US-MORE-5 / Scenario 3: the master offline switch stops sync before any Drive call and records no failure.
    @Test
    fun offlineMode_skipsSyncWithoutTouchingDriveOrRecordingFailure() =
        runTest {
            connectivity.setOffline(true)

            val outcome = engine.sync()

            assertEquals(SyncOutcome.Skipped, outcome)
            assertTrue(drive.uploads.isEmpty())
            assertEquals(null, status.failure)
            assertEquals(null, status.success)
        }

    // US-MORE-5 / Scenario 5: going back online lets the next sync run.
    @Test
    fun backOnline_syncRunsAgain() =
        runTest {
            connectivity.setOffline(true)
            engine.sync()
            connectivity.setOffline(false)

            assertIs<SyncOutcome.Done>(engine.sync())
        }

    // R3: a repeat sync with nothing new uploads nothing.
    @Test
    fun repeatSync_uploadsNothing() =
        runTest {
            engine.sync()
            drive.uploads.clear()

            engine.sync()

            assertTrue(drive.uploads.isEmpty())
            assertEquals(data.local, data.merged?.filterKeys { it in data.local })
        }

    // R3: only the changed file is uploaded.
    @Test
    fun changedFile_isTheOnlyUpload() =
        runTest {
            engine.sync()
            drive.uploads.clear()
            data.local = data.local + ("debts.csv" to "b2")

            engine.sync()

            assertEquals(listOf("debts.csv"), drive.uploads)
        }

    // R6 / C6: a newer remote format changes nothing.
    @Test
    fun newerRemoteVersion_failsWithoutChanges() =
        runTest {
            drive.files["format.json"] = "{\"version\":4}"

            val outcome = engine.sync()

            assertEquals(SyncOutcome.Failed(SyncFailureKind.NEWER_VERSION), outcome)
            assertTrue(drive.uploads.isEmpty())
            assertEquals(null, data.merged)
            assertEquals(SyncFailureKind.NEWER_VERSION, status.failure)
        }

    // R6 / C7: an unparsable format.json is unreadable and changes nothing.
    @Test
    fun unreadableFormat_failsWithoutChanges() =
        runTest {
            drive.files["format.json"] = "garbage"

            assertEquals(SyncOutcome.Failed(SyncFailureKind.UNREADABLE), engine.sync())
            assertTrue(drive.uploads.isEmpty())
        }

    // R8 / C8-C10: transport failures map to their reasons and leave no success recorded.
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

    // R1: a lower remote version is rewritten to the current one after the data files.
    @Test
    fun versionOneRemote_isUpgradedLast() =
        runTest {
            drive.files["expenses.csv"] = "a"
            drive.files["debts.csv"] = "b"

            engine.sync()

            assertEquals(listOf("format.json"), drive.uploads)
        }

    // --- REQ-SYNC-2 ---

    @Test
    fun recordsOff_nothingRuns_andNothingIsRecorded() =
        runTest {
            isOn = false

            assertEquals(SyncOutcome.Skipped, engine.sync())
            assertEquals(null, data.merged)
            assertEquals(null, status.failure)
        }

    // C9: off during a sync ends it before anything is sent, and it is no failure.
    @Test
    fun stoppedSync_sendsNothing_andIsNoFailure() =
        runTest(UnconfinedTestDispatcher()) {
            drive.listGate = CompletableDeferred()
            var outcome: SyncOutcome? = null
            launch { outcome = engine.sync() }
            assertEquals(SyncPhase.Running, engine.phase.value)

            isOn = false
            engine.stop()

            assertEquals(SyncOutcome.Skipped, outcome)
            assertEquals(SyncPhase.Idle, engine.phase.value)
            assertTrue(drive.uploads.isEmpty())
            assertEquals(null, status.failure)
            assertEquals(null, status.success)
        }

    // R10: records that are being merged are all merged, then nothing is sent.
    @Test
    fun stopDuringTheMerge_waitsForAllRecords_andSendsNothing() =
        runTest(UnconfinedTestDispatcher()) {
            drive.files["expenses.csv"] = "a"
            data.mergeGate = CompletableDeferred()
            launch { engine.sync() }
            var isStopped = false
            launch {
                isOn = false
                engine.stop()
                isStopped = true
            }
            assertEquals(false, isStopped)

            data.mergeGate?.complete(Unit)

            assertTrue(isStopped)
            assertEquals(mapOf("expenses.csv" to "a"), data.merged)
            assertTrue(drive.uploads.isEmpty())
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
