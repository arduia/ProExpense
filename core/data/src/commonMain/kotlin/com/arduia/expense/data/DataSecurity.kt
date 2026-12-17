package com.arduia.expense.data

import kotlinx.coroutines.flow.StateFlow

/** Where a user's data lives right now; [LOCAL] is the default and the source of truth. */
enum class DataSecurityMode {
    LOCAL,
    HYBRID,
    DRIVE_CLOUD,
    THIRD_PARTY_CLOUD,
}

/**
 * The effective mode. The master offline switch wins over every connection: nothing leaves the
 * device while it is on. Two cloud destinations at once is [DataSecurityMode.HYBRID].
 */
fun resolveDataSecurityMode(
    offline: Boolean,
    driveConnected: Boolean,
    thirdPartyConnected: Boolean,
): DataSecurityMode =
    when {
        offline -> DataSecurityMode.LOCAL
        driveConnected && thirdPartyConnected -> DataSecurityMode.HYBRID
        driveConnected -> DataSecurityMode.DRIVE_CLOUD
        thirdPartyConnected -> DataSecurityMode.THIRD_PARTY_CLOUD
        else -> DataSecurityMode.LOCAL
    }

/** The master Online / Offline switch for every cloud feature; online allows, it never connects anything. */
interface ConnectivityModeRepository {
    val offline: StateFlow<Boolean>

    fun setOffline(offline: Boolean)
}
