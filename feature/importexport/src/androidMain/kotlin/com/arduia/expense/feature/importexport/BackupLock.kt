package com.arduia.expense.feature.importexport

import java.math.BigInteger
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * The app's own lock on a backup (REQ-IE-2 R11): other apps cannot unpack it, every installation of this one can.
 * The key is public with this source, so it keeps out other apps and curious people, nobody determined; only the
 * user's password does that. It never changes, or every backup made before could no longer be opened.
 */
internal object BackupLock {
    /** The first entry of the ZIP, and the only one that can be read without the key. */
    const val ENTRY = "lock.json"
    private const val KIND = 1
    private const val SALT_BYTES = 16
    private const val ALGORITHM = "HmacSHA256"
    private const val APP_KEY = "c2250a03d654d7d317dd353319a2a7153a57bf6aaecfc78bf20bd19b1c78a9c8"

    private val KIND_FIELD = Regex("\"lock\"\\s*:\\s*(\\d+)")
    private val SALT_FIELD = Regex("\"salt\"\\s*:\\s*\"([0-9a-f]+)\"")

    fun new(): String {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        return "{\"lock\":$KIND,\"salt\":\"${salt.toHex()}\"}"
    }

    /** False for a kind of lock that only a newer app knows. */
    fun isKnown(lock: String): Boolean =
        KIND_FIELD
            .find(lock)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull() == KIND

    /** What opens the other entries. The user's password is a part of it, so it alone opens nothing elsewhere. */
    fun keyOf(
        lock: String,
        password: String?,
    ): String {
        val salt =
            SALT_FIELD
                .find(lock)
                ?.groupValues
                ?.get(1)
                .orEmpty()
        val mac = Mac.getInstance(ALGORITHM).apply { init(SecretKeySpec(APP_KEY.toByteArray(), ALGORITHM)) }
        return mac.doFinal((salt + password.orEmpty()).toByteArray()).toHex()
    }
}

private const val HEX = 16

/** Without a format string: a key must be the same whatever digits the phone's language writes. */
internal fun ByteArray.toHex(): String = BigInteger(1, this).toString(HEX).padStart(size * 2, '0')
