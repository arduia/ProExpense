package com.arduia.expense.testing

import com.arduia.expense.feature.sync.DrivePin
import com.arduia.expense.feature.sync.DrivePinController
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.feature.sync.SyncKeyStore
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow

/** The Drive PIN with its real steps; [pins] answers in Drive's place and [lock] is what this phone knows. */
internal class FakeDrivePin(
    hint: String? = null,
    onOpen: () -> Unit = {},
) {
    val lock = MutableStateFlow<LockInfo?>(null)
    val pins =
        mockk<DrivePin> {
            coEvery { waitMillis() } returns 0
            coEvery { hint() } returns hint
        }
    var opened = 0
        private set
    val controller =
        DrivePinController(
            scope = CoroutineScope(Dispatchers.Unconfined),
            pins = pins,
            keys = mockk<SyncKeyStore> { every { lock } returns this@FakeDrivePin.lock },
            onOpen = {
                opened++
                onOpen()
            },
        )
}
