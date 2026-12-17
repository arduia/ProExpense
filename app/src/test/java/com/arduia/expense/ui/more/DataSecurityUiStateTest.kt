package com.arduia.expense.ui.more

import com.arduia.expense.data.DataSecurityMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// US-MORE-5 / Scenario 1 (label per mode), Scenario 3 (offline wins), state matrix: no "Local" before Drive settles.
class DataSecurityUiStateTest {
    private fun mode(
        offline: Boolean,
        drive: DriveDestinationUi,
    ) = DataSecurityUiState(offline, drive).mode

    @Test
    fun whileDriveLoads_modeIsUnknown_notLocal() = assertNull(mode(false, DriveDestinationUi.Loading))

    @Test
    fun notConnected_isLocal() = assertEquals(DataSecurityMode.LOCAL, mode(false, DriveDestinationUi.NotConnected))

    @Test
    fun connected_isDriveCloud() =
        assertEquals(
            DataSecurityMode.DRIVE_CLOUD,
            DataSecurityUiState(false, DriveDestinationUi.Connected("a@b.c")).mode,
        )

    @Test
    fun offline_isLocalEvenWhileDriveLoadsOrIsConnected() {
        assertEquals(DataSecurityMode.LOCAL, DataSecurityUiState(true, DriveDestinationUi.Loading).mode)
        assertEquals(DataSecurityMode.LOCAL, DataSecurityUiState(true, DriveDestinationUi.Connected("a@b.c")).mode)
    }
}
