package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeConnectivity(
    offline: Boolean = false,
) : ConnectivityModeRepository {
    private val state = MutableStateFlow(offline)
    override val offline: StateFlow<Boolean> = state

    override fun setOffline(offline: Boolean) {
        state.value = offline
    }
}
