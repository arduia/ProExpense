package com.arduia.expense.feature.sync.profile

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import com.arduia.expense.data.ConnectivityModeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** True with a connection and the app's own offline switch off. */
fun onlineState(
    context: Context,
    connectivity: ConnectivityModeRepository,
    scope: CoroutineScope,
): StateFlow<Boolean> {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val connected =
        callbackFlow {
            val callback =
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        trySend(true)
                    }

                    override fun onLost(network: Network) {
                        trySend(false)
                    }
                }
            send(manager.activeNetwork != null)
            manager.registerDefaultNetworkCallback(callback)
            awaitClose { manager.unregisterNetworkCallback(callback) }
        }
    return combine(connected, connectivity.offline) { isConnected, offline -> isConnected && !offline }
        .stateIn(scope, SharingStarted.Eagerly, manager.activeNetwork != null && !connectivity.offline.value)
}
