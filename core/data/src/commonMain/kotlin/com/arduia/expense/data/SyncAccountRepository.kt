package com.arduia.expense.data

/** Record sync's own connection of versions before REQ-SYNC-2; read once and then emptied. */
data class SyncAccountState(
    val isConnected: Boolean,
    val connectedAccountEmail: String?,
)

/** The app now has one Google account for the profile and the records; this only hands over the old one. */
interface SyncAccountRepository {
    suspend fun getState(): Result<SyncAccountState>

    /** Clears connection state only — never touches local or remote records (US-SYNC-6). */
    suspend fun setDisconnected(): Result<Unit>
}
