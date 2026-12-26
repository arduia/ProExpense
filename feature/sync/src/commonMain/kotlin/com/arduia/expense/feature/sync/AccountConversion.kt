package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.profile.GoogleAccountStore
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount

/** Record sync's own connection, as versions before REQ-SYNC-2 kept it. */
interface LegacyConnection {
    /** The connected address, null when there was none; an error when it could not be read. */
    suspend fun email(): Result<String?>

    /** Empties the connection and deletes its token. Cheap when there is nothing left. */
    suspend fun clear()
}

/**
 * Turns the two accounts of earlier versions into one, once (REQ-SYNC-2 R14). The profile account stays. Records
 * stay on only when they used the same address, because their old connection does not name the Google account.
 */
class AccountConversion(
    private val accounts: GoogleAccountStore,
    private val legacy: LegacyConnection,
    private val onRecordsDropped: () -> Unit,
) {
    suspend fun read(): StoredGoogleAccount? {
        val stored = accounts.read()
        val old = legacy.email()
        return when {
            stored?.converted == true -> stored.also { legacy.clear() }
            // Not readable now: nothing is decided, and the next start tries again.
            old is Result.Success -> convert(stored, old.data)
            else -> stored
        }
    }

    private suspend fun convert(
        stored: StoredGoogleAccount?,
        recordsEmail: String?,
    ): StoredGoogleAccount? {
        val isSame = recordsEmail != null && recordsEmail.equals(stored?.email, ignoreCase = true)
        // Before the account is written, so that an interrupted start can simply be repeated.
        if (recordsEmail != null && !isSame) onRecordsDropped()
        val converted = stored?.copy(recordsOn = isSame, converted = true)
        val isKept = converted == null || accounts.write(converted) is Result.Success
        if (isKept) legacy.clear()
        return converted
    }
}
