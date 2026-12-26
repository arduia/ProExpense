package com.arduia.expense.feature.sync.profile

import android.content.Context
import android.util.Base64
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.KeystoreBox
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException

/** The signed-in account, sealed with a Keystore key. No token is ever stored. */
class KeystoreGoogleAccountStore(
    context: Context,
    private val box: KeystoreBox = KeystoreBox(KEY_ALIAS),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : GoogleAccountStore {
    private val prefs by lazy { context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    override suspend fun read(): StoredGoogleAccount? =
        withContext(io) {
            val sealed = prefs.getString(KEY_ACCOUNT, null)
            try {
                sealed?.let { decode(box.open(Base64.decode(it, Base64.NO_WRAP)).decodeToString()) }
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }

    override suspend fun write(account: StoredGoogleAccount): Result<Unit> =
        withContext(io) {
            try {
                val sealed = Base64.encodeToString(box.seal(encode(account).encodeToByteArray()), Base64.NO_WRAP)
                val stored = prefs.edit().putString(KEY_ACCOUNT, sealed).commit()
                if (stored) Result.Success(Unit) else Result.Error("not stored")
            } catch (e: GeneralSecurityException) {
                Result.Error("not stored", e)
            }
        }

    override suspend fun clear() {
        withContext(io) { prefs.edit().remove(KEY_ACCOUNT).commit() }
    }

    internal companion object {
        const val PREFS_NAME = "proexpense_google_profile"
        const val KEY_ALIAS = "proexpense_google_profile_wrap"
        const val KEY_ACCOUNT = "account"

        /** Before REQ-SYNC-2 there was no flag for the records. */
        private const val FLAGS_UNCONVERTED = 5
        private const val FLAGS = 6
        private const val LINES = 3

        fun encode(account: StoredGoogleAccount): String {
            val choices = account.choices
            val profile = listOf(account.copyOn, account.checked, account.pending, choices.name, choices.picture)
            val flags = if (account.converted) profile + account.recordsOn else profile
            return listOf(account.id, flags.joinToString("") { if (it) "1" else "0" }, account.email).joinToString("\n")
        }

        fun decode(text: String): StoredGoogleAccount? {
            val lines = text.split("\n")
            val flags = lines.getOrNull(1)?.map { it == '1' }
            return if (lines.size == LINES && (flags?.size == FLAGS || flags?.size == FLAGS_UNCONVERTED)) {
                StoredGoogleAccount(
                    email = lines[2],
                    id = lines[0],
                    copyOn = flags[0],
                    recordsOn = flags.size == FLAGS && flags.last(),
                    checked = flags[1],
                    pending = flags[2],
                    choices = ProfileChoices(name = flags[3], picture = flags[4]),
                    converted = flags.size == FLAGS,
                )
            } else {
                null
            }
        }
    }
}
