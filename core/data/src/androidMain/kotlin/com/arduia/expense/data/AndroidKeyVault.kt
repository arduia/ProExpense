package com.arduia.expense.data

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException

/** Where the sealed bytes are kept; the tests use memory. */
interface SealedPlace {
    fun read(): ByteArray?

    fun write(plain: ByteArray): Boolean

    fun clear()
}

/** Preferences that only a key in the Android Keystore opens; they are excluded from Android's own backup. */
class KeystorePlace(
    context: Context,
    private val box: KeystoreBox = KeystoreBox(KEY_ALIAS),
) : SealedPlace {
    private val prefs by lazy { context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    override fun read(): ByteArray? =
        try {
            prefs.getString(KEY, null)?.let { box.open(Base64.decode(it, Base64.NO_WRAP)) }
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    override fun write(plain: ByteArray): Boolean =
        try {
            prefs.edit().putString(KEY, Base64.encodeToString(box.seal(plain), Base64.NO_WRAP)).commit()
        } catch (_: GeneralSecurityException) {
            false
        }

    override fun clear() {
        prefs.edit().clear().commit()
    }

    private companion object {
        const val PREFS_NAME = "proexpense_account_key"
        const val KEY_ALIAS = "proexpense_account_key_wrap"
        const val KEY = "key"
    }
}

/** Layout of the sealed bytes: version, signing secret, signing key, agreement secret, agreement key. */
class AndroidKeyVault(
    private val place: SealedPlace,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : KeyVault {
    private val lock = Mutex()

    private class Held(
        val signing: P256.Pair,
        val agreement: P256.Pair,
    ) {
        val public get() = PublicKeys(signing.public, agreement.public)
    }

    override suspend fun publicKeys(): PublicKeys? = locked { read()?.public }

    override suspend fun renew(): PublicKeys =
        locked {
            val held = Held(P256.newPair(), P256.newPair())
            check(write(held)) { "The account key was not stored" }
            held.public
        }

    override suspend fun sign(data: ByteArray): ByteArray? = locked { read()?.let { P256.sign(it.signing.secret, data) } }

    override fun signWith(
        keys: SecretKeys,
        data: ByteArray,
    ): ByteArray? = heldOf(keys)?.let { P256.sign(it.signing.secret, data) }

    override fun isSignedBy(
        signingKey: ByteArray,
        data: ByteArray,
        signature: ByteArray,
    ): Boolean = P256.isSignedBy(signingKey, data, signature)

    override suspend fun agree(agreementKey: ByteArray): ByteArray? =
        locked { read()?.let { P256.agree(it.agreement.secret, agreementKey) } }

    override fun agreeWith(
        agreementSecret: ByteArray,
        agreementKey: ByteArray,
    ): ByteArray? = unpacked(agreementSecret)?.let { P256.agree(it.secret, agreementKey) }

    override suspend fun secretKeys(): SecretKeys? = locked { read()?.let { SecretKeys(it.signing.packed(), it.agreement.packed()) } }

    override fun publicKeysOf(secret: SecretKeys): PublicKeys? = heldOf(secret)?.public

    override suspend fun replace(keys: SecretKeys): Boolean = locked { heldOf(keys)?.let(::write) == true }

    override suspend fun clear() = locked { place.clear() }

    private suspend fun <T> locked(block: () -> T): T = lock.withLock { withContext(io) { block() } }

    private fun heldOf(keys: SecretKeys): Held? {
        val signing = unpacked(keys.signing)
        val agreement = unpacked(keys.agreement)
        return if (signing != null && agreement != null) Held(signing, agreement) else null
    }

    private fun read(): Held? {
        val bytes = place.read()?.takeIf { it.size == 1 + 2 * PAIR_BYTES && it[0] == VERSION } ?: return null
        val signing = bytes.copyOfRange(1, 1 + PAIR_BYTES)
        return heldOf(SecretKeys(signing, bytes.copyOfRange(1 + PAIR_BYTES, bytes.size)))
    }

    private fun write(held: Held): Boolean = place.write(byteArrayOf(VERSION) + held.signing.packed() + held.agreement.packed())

    private fun P256.Pair.packed(): ByteArray = secret + public

    private fun unpacked(bytes: ByteArray): P256.Pair? {
        if (bytes.size != PAIR_BYTES) return null
        val pair = P256.Pair(bytes.copyOf(SECRET_BYTES), bytes.copyOfRange(SECRET_BYTES, bytes.size))
        return pair.takeIf { P256.isPair(it.secret, it.public) }
    }

    private companion object {
        const val VERSION: Byte = 1
        const val SECRET_BYTES = 32
        const val PAIR_BYTES = SECRET_BYTES + PublicKeys.KEY_BYTES
    }
}
