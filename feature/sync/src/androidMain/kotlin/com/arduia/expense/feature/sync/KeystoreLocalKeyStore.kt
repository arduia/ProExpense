package com.arduia.expense.feature.sync

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException

/** The key to the copy in Drive, sealed with a Keystore key. Without it the phone asks like a new one. */
class KeystoreLocalKeyStore(
    context: Context,
    private val box: KeystoreBox = KeystoreBox(KEY_ALIAS),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : LocalKeyStore {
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

    internal companion object {
        const val PREFS_NAME = "proexpense_drive_key"
        const val KEY_ALIAS = "proexpense_drive_key_wrap"
        private const val KEY = "key"

        fun encode(key: HeldKey): ByteArray = "${key.number},${key.hasPin},".encodeToByteArray() + key.dataKey

        fun decode(bytes: ByteArray): HeldKey {
            val keyAt = bytes.size - SegmentCipher.KEY_BYTES
            require(keyAt > 0) { "Too short" }
            val (number, hasPin) = bytes.copyOf(keyAt).decodeToString().split(",")
            return HeldKey(bytes.copyOfRange(keyAt, bytes.size), number.toInt(), hasPin.toBoolean())
        }
    }
}
