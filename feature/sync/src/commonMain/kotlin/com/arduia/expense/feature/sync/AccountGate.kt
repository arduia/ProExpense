package com.arduia.expense.feature.sync

/** The account in Drive, as the record sync and the profile copy need it. Both stop with the reason a sync has. */
interface AccountGate {
    /** False while the user has not said what happens to the records that were here before the sign-in. */
    suspend fun mayGoOn(drive: DriveRemoteDataSource? = null): Boolean = true

    /** Saves the account when Drive does not have it yet; [hasNews] when another phone changed something about it. */
    suspend fun keep(
        drive: DriveRemoteDataSource? = null,
        hasNews: Boolean = false,
    ) = Unit

    companion object {
        /** Nothing to wait for. */
        val Open = object : AccountGate {}
    }
}
