package com.arduia.expense.feature.sync

import com.arduia.expense.data.SyncDataRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class TokenData(
    val token: MutableStateFlow<Long> = MutableStateFlow(0L),
) : SyncDataRepository by FakeData() {
    override fun observeChangeToken(): Flow<Long> = token
}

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
    private val data = TokenData()
    private val status = FakeStatus().also { it.setAuto(true) }
    private val control = CountingControl()
    private var recordsOn = true

    private fun TestScope.coordinator(connectivity: FakeConnectivity): AutoSyncCoordinator {
        val engine = SyncEngine({ FakeDrive() }, data, status, { recordsOn }, connectivity) { 0L }
        return AutoSyncCoordinator(backgroundScope, data, status, { recordsOn }, engine, control, connectivity) { 0L }
    }

    @Test
    fun c4_localChangeWhileOffline_queuesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            coordinator(FakeConnectivity(offline = true)).start()

            data.token.value = 1L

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

            data.token.value = 1L

            assertEquals(1, control.scheduled)
        }

    // REQ-SYNC-2 R10: automatic sync belongs to the records.
    @Test
    fun recordsOff_queuesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            recordsOn = false
            coordinator(FakeConnectivity(offline = false)).start()

            data.token.value = 1L

            assertEquals(0, control.scheduled)
            assertEquals(listOf(false), control.applied)
        }
}
