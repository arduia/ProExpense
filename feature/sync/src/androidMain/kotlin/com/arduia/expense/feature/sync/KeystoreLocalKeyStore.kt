package com.arduia.expense.feature.sync

import android.content.Context
import android.util.Base64
import com.arduia.expense.data.KeystoreBox
import com.arduia.expense.data.SegmentCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException

/** The key to the copy in Drive, sealed with a Keystore key. Without it the phone asks like a new one. */
class KeystoreLocalKeyStore(
    context: Context,
    private val box: KeystoreBox = KeystoreBox(KEY_ALIAS),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : LocalKeyStore,
    PinTryStore {
    private val prefs by lazy { context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    override suspend fun read(): HeldKey? =
        withContext(io) {
            try {
                prefs.getString(KEY, null)?.let { decode(box.open(Base64.decode(it, Base64.NO_WRAP))) }
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }

    override suspend fun write(key: HeldKey): Boolean =
        withContext(io) {
            try {
                prefs.edit().putString(KEY, Base64.encodeToString(box.seal(encode(key)), Base64.NO_WRAP)).commit()
            } catch (_: GeneralSecurityException) {
                false
            }
        }

    override suspend fun clear() {
        withContext(io) { prefs.edit().remove(KEY).commit() }
    }

    override suspend fun tries(): PinTries =
        withContext(io) {
            PinTries(prefs.getInt(WRONG_TRIES, 0), prefs.getLong(WAIT_UNTIL, 0))
        }

    override suspend fun keepTries(tries: PinTries) {
        withContext(io) {
            prefs
                .edit()
                .putInt(WRONG_TRIES, tries.wrong)
                .putLong(WAIT_UNTIL, tries.waitUntilEpochMillis)
                .commit()
        }
    }

    internal companion object {
        const val PREFS_NAME = "proexpense_drive_key"
        const val KEY_ALIAS = "proexpense_drive_key_wrap"
        private const val KEY = "key"
        private const val WRONG_TRIES = "wrong_tries"
        private const val WAIT_UNTIL = "wait_until"

        fun encode(key: HeldKey): ByteArray =
            "${key.number},${key.hasPin},${key.hint.orEmpty()}"
                .encodeToByteArray() + key.dataKey

        fun decode(bytes: ByteArray): HeldKey {
            val keyAt = bytes.size - SegmentCipher.KEY_BYTES
            require(keyAt > 0) { "Too short" }
            val (number, hasPin, hint) = bytes.copyOf(keyAt).decodeToString().split(",", limit = 3)
            return HeldKey(
                bytes.copyOfRange(keyAt, bytes.size),
                number.toInt(),
                hasPin.toBoolean(),
                hint.ifEmpty { null },
            )
        }
    }
}
