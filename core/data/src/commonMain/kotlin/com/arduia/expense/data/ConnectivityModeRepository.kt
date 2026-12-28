package com.arduia.expense.data

import kotlinx.coroutines.flow.StateFlow

/** The master Online / Offline switch for every cloud feature; online allows, it never connects anything. */
interface ConnectivityModeRepository {
    val offline: StateFlow<Boolean>

    fun setOffline(offline: Boolean)
}
