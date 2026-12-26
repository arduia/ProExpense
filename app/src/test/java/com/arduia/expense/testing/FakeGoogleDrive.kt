package com.arduia.expense.testing

import com.arduia.expense.feature.sync.DriveDeclined
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleDriveUiState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Google Drive as the screens see it; a test moves [shown] itself and verifies the calls. */
internal fun fakeGoogleDrive(
    shown: MutableStateFlow<GoogleDriveUiState> = MutableStateFlow(GoogleDriveUiState.SignedOut()),
    declined: MutableSharedFlow<DriveDeclined> = MutableSharedFlow(extraBufferCapacity = 1),
): GoogleDriveController {
    val controller = mockk<GoogleDriveController>(relaxed = true)
    every { controller.state } returns shown
    every { controller.declined } returns declined
    return controller
}
