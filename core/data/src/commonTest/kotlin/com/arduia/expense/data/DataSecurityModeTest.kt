package com.arduia.expense.data

import kotlin.test.Test
import kotlin.test.assertEquals

// US-MORE-5 / Scenario 1 (mode label), Scenario 3 (offline wins)
class DataSecurityModeTest {
    @Test
    fun nothingConnectedIsLocal() = assertEquals(DataSecurityMode.LOCAL, resolveDataSecurityMode(false, false, false))

    @Test
    fun driveOnlyIsDriveCloud() = assertEquals(DataSecurityMode.DRIVE_CLOUD, resolveDataSecurityMode(false, true, false))

    @Test
    fun thirdPartyOnlyIsThirdPartyCloud() = assertEquals(DataSecurityMode.THIRD_PARTY_CLOUD, resolveDataSecurityMode(false, false, true))

    @Test
    fun bothCloudsIsHybrid() = assertEquals(DataSecurityMode.HYBRID, resolveDataSecurityMode(false, true, true))

    @Test
    fun offlineIsLocalWhateverIsConnected() = assertEquals(DataSecurityMode.LOCAL, resolveDataSecurityMode(true, true, true))
}
