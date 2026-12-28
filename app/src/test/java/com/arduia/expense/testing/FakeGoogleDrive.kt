package com.arduia.expense.testing

import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.DriveDeclined
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.WaitReason
import com.arduia.expense.feature.sync.settledCloudStatus
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Google Drive as the screens see it; a test moves [shown] itself and verifies the calls. */
internal fun fakeGoogleDrive(
    shown: MutableStateFlow<GoogleDriveUiState> = MutableStateFlow(GoogleDriveUiState.SignedOut()),
    declined: MutableSharedFlow<DriveDeclined> = MutableSharedFlow(extraBufferCapacity = 1),
    cloud: StateFlow<CloudStatus> = SettledStatus(shown),
    tapFailed: MutableSharedFlow<WaitReason> = MutableSharedFlow(extraBufferCapacity = 1),
): GoogleDriveController {
    val controller = mockk<GoogleDriveController>(relaxed = true)
    every { controller.state } returns shown
    every { controller.declined } returns declined
    every { controller.cloudStatus } returns cloud
    every { controller.tapFailed } returns tapFailed
    return controller
}

/** What the real controller says once nothing runs, following [shown]. */
private class SettledStatus(
    private val shown: StateFlow<GoogleDriveUiState>,
) : StateFlow<CloudStatus> {
    override val value get() = settledCloudStatus(shown.value)
    override val replayCache get() = listOf(value)

    override suspend fun collect(collector: FlowCollector<CloudStatus>): Nothing {
        shown.collect { collector.emit(settledCloudStatus(it)) }
    }
}
