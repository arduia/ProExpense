package com.arduia.expense.feature.sync

import com.arduia.expense.data.SyncFailureKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CountingControl : AutoSyncControl {
    var scheduled = 0
    val applied = mutableListOf<Boolean>()

    override fun apply(
        autoEnabled: Boolean,
        wifiOnly: Boolean,
    ) {
        applied += autoEnabled
    }

    override fun scheduleSoon(wifiOnly: Boolean) {
        scheduled++
    }
}

/** REQ-MORE-2 C4, C5: Offline queues no automatic sync; going back online queues exactly one. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoSyncCoordinatorTest {
    private val rows = FakeRows()
    private val drive = FakeDrive()
    private val status = FakeStatus().also { it.setAuto(true) }
    private val control = CountingControl()
    private lateinit var engine: SyncEngine
    private var recordsOn = true

    private fun TestScope.coordinator(connectivity: FakeConnectivity): AutoSyncCoordinator {
        engine = SyncEngine({ drive }, fakeParts(rows), status, { recordsOn }, connectivity) { 0L }
        return AutoSyncCoordinator(backgroundScope, rows, status, { recordsOn }, engine, control, connectivity) { 0L }
    }

    @Test
    fun c4_localChangeWhileOffline_queuesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            coordinator(FakeConnectivity(offline = true)).start()

            rows.changes.value = 1L

            assertEquals(0, control.scheduled)
        }

    @Test
    fun c5_goingBackOnline_queuesOneSync() =
        runTest(UnconfinedTestDispatcher()) {
            val connectivity = FakeConnectivity(offline = true)
            coordinator(connectivity).start()

            connectivity.setOffline(false)

            assertEquals(1, control.scheduled)
        }

    @Test
    fun localChangeWhileOnline_stillQueuesOneSync() =
        runTest(UnconfinedTestDispatcher()) {
            coordinator(FakeConnectivity(offline = false)).start()

            rows.changes.value = 1L

            assertEquals(1, control.scheduled)
        }

    // REQ-SYNC-2 R10: automatic sync belongs to the records.
    @Test
    fun recordsOff_queuesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            recordsOn = false
            coordinator(FakeConnectivity(offline = false)).start()

            rows.changes.value = 1L

            assertEquals(0, control.scheduled)
            assertEquals(listOf(false), control.applied)
        }

    // REQ-SYNC-3: a change made while a sync runs is not lost and not sent twice.
    @Test
    fun aChangeDuringASync_isSentAfterIt() =
        runTest(UnconfinedTestDispatcher()) {
            rows.add("2026-12", "lunch")
            coordinator(FakeConnectivity(offline = false)).start()
            var isOpen = true
            drive.beforeUpload = {
                if (isOpen) {
                    isOpen = false
                    rows.add("2026-11", "rent")
                }
            }
            drive.uploadError = null

            engine.sync()
            assertEquals(0, control.scheduled)

            drive.beforeUpload = { if ("format.json" !in drive.names) rows.add("2026-10", "late") }
            drive.remove("format.json")
            rows.add("2026-12", "tea")
            control.scheduled = 0
            engine.sync()
            assertEquals(1, control.scheduled)
        }

    // REQ-SYNC-3 R44, C78: the app was closed before the change was sent, or an update left something to send.
    @Test
    fun openingTheApp_sendsWhatWaits_evenRightAfterASync() =
        runTest(UnconfinedTestDispatcher()) {
            status.recordSuccess(sent = 1, received = 0, atEpochMillis = 0L)
            val auto = coordinator(FakeConnectivity(offline = false))
            auto.onAppOpen()
            assertEquals(0, control.scheduled)

            rows.add("2026-12", "lunch")
            auto.onAppOpen()
            assertEquals(1, control.scheduled)

            status.setAuto(false)
            auto.onAppOpen()
            assertEquals(1, control.scheduled)
        }

    // REQ-SYNC-3 R44, C79
    @Test
    fun turningAutomaticSyncOn_sendsWhatWaits() =
        runTest(UnconfinedTestDispatcher()) {
            status.setAuto(false)
            coordinator(FakeConnectivity(offline = false)).start()
            rows.add("2026-12", "lunch")
            assertEquals(0, control.scheduled)

            status.setAuto(true)
            assertEquals(1, control.scheduled)

            // The waiting sync has to follow the other network too.
            status.setWifiOnly(true)
            assertEquals(2, control.scheduled)
        }

    // REQ-SYNC-3 C79
    @Test
    fun turningAutomaticSyncOn_withNothingToSend_queuesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            status.setAuto(false)
            coordinator(FakeConnectivity(offline = false)).start()
            status.setAuto(true)
            assertEquals(0, control.scheduled)
        }

    // REQ-SYNC-3 R44, C80: only what may pass by itself is tried again.
    @Test
    fun onlyConnectionProblems_areTriedAgain() {
        val passing = SyncFailureKind.entries.filter { SyncOutcome.Failed(it).isWorthARetry(triesBefore = 0) }
        assertEquals(listOf(SyncFailureKind.OFFLINE, SyncFailureKind.DRIVE_ERROR), passing)
        assertEquals(false, SyncOutcome.Done(1, 0).isWorthARetry(0) || SyncOutcome.Skipped.isWorthARetry(0))
        val tries = generateSequence(0) { it + 1 }.takeWhile { SyncOutcome.Failed(SyncFailureKind.OFFLINE).isWorthARetry(it) }
        assertEquals(8, tries.count())
    }
}
