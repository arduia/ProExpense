package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class RecordingControl : AutoSyncControl {
    val applied = mutableListOf<Pair<Boolean, Boolean>>()
    var scheduled = 0

    override fun apply(
        autoEnabled: Boolean,
        wifiOnly: Boolean,
    ) {
        applied += autoEnabled to wifiOnly
    }

    override fun scheduleSoon(wifiOnly: Boolean) {
        scheduled++
    }
}

private class SlowDrive : DriveRemoteDataSource {
    val gate = CompletableDeferred<Unit>()

    override suspend fun listFiles(): Result<List<RemoteFile>> {
        gate.await()
        return Result.Success(emptyList())
    }

    override suspend fun download(fileId: String): Result<ByteArray> = Result.Success(ByteArray(0))

    override suspend fun upload(
        name: String,
        existingFileId: String?,
        bytes: ByteArray,
    ): Result<RemoteFile> = Result.Success(RemoteFile("id", name))
}

@OptIn(ExperimentalCoroutinesApi::class)
class SyncControllerTest {
    private val account = FakeAccount()
    private val status = FakeStatus()
    private val control = RecordingControl()
    private val connectivity = FakeConnectivity()

    private fun controller(
        scope: CoroutineScope,
        drive: DriveRemoteDataSource,
    ): SyncController {
        val engine = SyncEngine(drive, FakeData(), status, account, connectivity) { 100L }
        val auth = FakeAuth()
        return SyncController(
            scope,
            account,
            status,
            engine,
            ConnectDriveAccountUseCase(auth, account),
            DisconnectDriveAccountUseCase(auth, account),
            control,
            connectivity,
        )
    }

    // State matrix (REQ-SYNC-1 R9): Loading -> Connected idle -> Syncing (result kept) -> Connected with result.
    @Test
    fun syncNow_neverShowsNotConnectedOrLoadingBetween() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val job = Job()
            val drive = SlowDrive()
            val c = controller(CoroutineScope(dispatcher + job), drive)
            val seen = mutableListOf<SyncUiState>()
            val collector = CoroutineScope(dispatcher + job).launch { c.state.collect { seen += it } }
            advanceUntilIdle()

            c.syncNow()
            drive.gate.complete(Unit)
            advanceUntilIdle()

            val firstConnected = seen.indexOfFirst { it is SyncUiState.Connected }
            assertTrue(seen.drop(firstConnected).all { it is SyncUiState.Connected })
            assertTrue(seen.any { it is SyncUiState.Connected && it.syncing })
            val last = seen.last()
            assertIs<SyncUiState.Connected>(last)
            assertEquals(100L, last.result.lastSuccessAtEpochMillis)
            collector.cancel()
            job.cancel()
        }

    // US-MORE-5 / Scenario 3: the sync screen learns the switch is on, and nothing is disconnected.
    @Test
    fun offlineSwitch_marksConnectedStateOffline() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val job = Job()
            val c = controller(CoroutineScope(dispatcher + job), SlowDrive())
            advanceUntilIdle()

            connectivity.setOffline(true)
            advanceUntilIdle()

            val state = c.state.value
            assertIs<SyncUiState.Connected>(state)
            assertTrue(state.offline)
            job.cancel()
        }

    // R8: a failure keeps the last success and shows the reason.
    @Test
    fun failedSync_keepsLastSuccessAndShowsReason() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val job = Job()
            val drive = SlowDrive()
            val c = controller(CoroutineScope(dispatcher + job), drive)
            status.recordSuccess(1, 1, 50L)
            status.recordFailure(SyncFailureKind.OFFLINE, 60L)
            advanceUntilIdle()

            val state = c.state.value
            assertIs<SyncUiState.Connected>(state)
            assertEquals(50L, state.result.lastSuccessAtEpochMillis)
            assertEquals(SyncFailureKind.OFFLINE, state.result.failure)
            job.cancel()
        }

    // R13: turning auto on schedules through the platform control; disconnect turns it off and forgets the result.
    @Test
    fun disconnect_turnsAutoOffAndResets() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val job = Job()
            val c = controller(CoroutineScope(dispatcher + job), SlowDrive())
            c.setAuto(true)
            c.setWifiOnly(false)
            assertEquals(listOf(true to true, true to false), control.applied)

            c.disconnect()
            advanceUntilIdle()

            assertEquals(SyncUiState.NotConnected, c.state.value)
            assertEquals(false, status.status.value.autoEnabled)
            assertEquals(false to true, control.applied.last())
            job.cancel()
        }
}

private class FakeAuth : DriveAuthManager {
    override suspend fun signIn(): Result<DriveAccount> = Result.Success(DriveAccount("a@b.c"))

    override suspend fun signOut(): Result<Unit> = Result.Success(Unit)
}
