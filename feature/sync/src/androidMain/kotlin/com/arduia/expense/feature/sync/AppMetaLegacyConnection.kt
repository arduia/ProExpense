package com.arduia.expense.feature.sync

import android.content.Context
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncAccountRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.KeyStore

/** The record connection of versions before REQ-SYNC-2: an address in the database and a sealed Drive token. */
class AppMetaLegacyConnection(
    private val context: Context,
    private val account: SyncAccountRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : LegacyConnection {
    override suspend fun email(): Result<String?> =
        when (val state = account.getState()) {
            is Result.Error -> state
            is Result.Success -> Result.Success(state.data.connectedAccountEmail.takeIf { state.data.isConnected })
        }

    override suspend fun clear() {
        val state = (account.getState() as? Result.Success)?.data
        if (state != null && (state.isConnected || state.connectedAccountEmail != null)) account.setDisconnected()
        withContext(io) { deleteToken() }
    }

    private fun deleteToken() {
        val prefs = context.getSharedPreferences(TOKEN_PREFS, Context.MODE_PRIVATE)
        if (prefs.all.isEmpty()) return
        try {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }.deleteEntry(TOKEN_KEY)
        } catch (_: GeneralSecurityException) {
            // Without its sealed token below, the key opens nothing.
        }
        prefs.edit().clear().commit()
    }

    private companion object {
        const val TOKEN_PREFS = "proexpense_sync_secure_store"
        const val TOKEN_KEY = "proexpense_sync_token_wrap"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }
}
