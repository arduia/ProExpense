package com.arduia.expense.storage.repository

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.storage.PlatformKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The master offline switch in the platform key-value store, readable synchronously by the sync worker. */
class KeyValueConnectivityModeRepository(
    private val store: PlatformKeyValueStore,
) : ConnectivityModeRepository {
    private val state = MutableStateFlow(store.getBoolean(KEY_OFFLINE, false))
    override val offline: StateFlow<Boolean> = state.asStateFlow()

    override fun setOffline(offline: Boolean) {
        store.putBoolean(KEY_OFFLINE, offline)
        state.value = offline
    }

    internal companion object {
        const val KEY_OFFLINE = "connectivity_offline"
    }
}
