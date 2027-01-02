package com.arduia.expense.feature.sync

import com.arduia.expense.data.SegmentCipher
import com.arduia.expense.data.SegmentCipher.Companion.NONCE_BYTES
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64

/** What the key file asks for before it gives the key. A new [salt] with every change of the lock. */
data class KeyLock(
    val number: Int,
    val hasPin: Boolean,
    val rounds: Int,
    val salt: String,
) {
    internal fun bound() = "$number/$hasPin/$rounds/$salt".encodeToByteArray()
}

/**
 * The file that opens the copy (REQ-SYNC-3 R10, R24). The rows are encrypted with one random key; this file holds
 * that key, locked with the Google account and, if there is one, the Drive PIN. A new lock is one small new file.
 */
data class KeyFile(
    val lock: KeyLock,
    private val key: String,
    private val hint: String,
    /** Tells a phone that already has the key that it is still the one, whatever the lock is now. */
    private val check: String,
) {
    fun render(): ByteArray =
        JsonObject(
            mapOf(
                "number" to JsonPrimitive(lock.number),
                "lock" to JsonPrimitive(if (lock.hasPin) PIN else ACCOUNT),
                "rounds" to JsonPrimitive(lock.rounds),
                "salt" to JsonPrimitive(lock.salt),
                "key" to JsonPrimitive(key),
                "hint" to JsonPrimitive(hint),
                "check" to JsonPrimitive(check),
            ),
        ).toString().encodeToByteArray()

    /** Null when the PIN is not the right one, or the file belongs to another account or was changed. */
    fun open(
        cipher: SegmentCipher,
        accountId: String,
        pin: String? = null,
    ): ByteArray? {
        if (lock.hasPin != (pin != null)) return null
        return cipher.openText(key, lockKey(cipher, lock, accountId, pin), lock)
    }

    /** Readable with the account alone, so it can help before the PIN is entered. */
    fun hint(
        cipher: SegmentCipher,
        accountId: String,
    ): String? =
        cipher
            .openText(
                hint,
                accountKey(cipher, lock, accountId, HINT_KEY),
                lock,
            )?.decodeToString()
            ?.ifEmpty { null }

    /** The lock stays as it is, so nobody has to know the PIN for it. */
    internal fun withHint(
        cipher: SegmentCipher,
        accountId: String,
        hint: String,
    ) = copy(hint = cipher.sealText(hint.encodeToByteArray(), accountKey(cipher, lock, accountId, HINT_KEY), lock))

    fun isFor(
        cipher: SegmentCipher,
        dataKey: ByteArray,
    ): Boolean = check == checkOf(cipher, dataKey, lock)

    companion object {
        const val ROUNDS = 600_000
        private const val SALT_BYTES = 16
        private const val PIN = "pin"
        private const val ACCOUNT = "account"
        private const val DATA_KEY = "proexpense-data-key-v1"
        private const val HINT_KEY = "proexpense-hint-v1"

        fun nameOf(number: Int) = "$KEY_FILE_PREFIX$number"

        fun numberIn(name: String): Int? =
            name
                .takeIf { it.startsWith(KEY_FILE_PREFIX) }
                ?.removePrefix(KEY_FILE_PREFIX)
                ?.toIntOrNull()

        @Suppress("LongParameterList")
        fun make(
            cipher: SegmentCipher,
            accountId: String,
            dataKey: ByteArray,
            number: Int,
            pin: String? = null,
            hint: String = "",
            rounds: Int = ROUNDS,
        ): KeyFile {
            val salt = Base64.UrlSafe.encode(cipher.random(SALT_BYTES))
            val lock = KeyLock(number, pin != null, rounds, salt)
            return KeyFile(
                lock = lock,
                key = cipher.sealText(dataKey, lockKey(cipher, lock, accountId, pin), lock),
                hint =
                    cipher.sealText(hint.encodeToByteArray(), accountKey(cipher, lock, accountId, HINT_KEY), lock),
                check = checkOf(cipher, dataKey, lock),
            )
        }

        fun parse(bytes: ByteArray): KeyFile? =
            try {
                val fields = Json.parseToJsonElement(bytes.decodeToString()).jsonObject

                fun field(name: String) = requireNotNull(fields[name]) { name }.jsonPrimitive
                val hasPin =
                    when (field("lock").content) {
                        PIN -> true
                        ACCOUNT -> false
                        else -> error("An unknown lock")
                    }
                KeyFile(
                    lock = KeyLock(field("number").int, hasPin, field("rounds").int, field("salt").content),
                    key = field("key").content,
                    hint = field("hint").content,
                    check = field("check").content,
                )
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: IllegalStateException) {
                null
            }

        private fun lockKey(
            cipher: SegmentCipher,
            lock: KeyLock,
            accountId: String,
            pin: String?,
        ): ByteArray {
            val stretched = pin?.let { cipher.stretch(it, lock.salt.encodeToByteArray(), lock.rounds) } ?: ByteArray(0)
            return derive(cipher, lock, accountId.encodeToByteArray() + stretched, DATA_KEY)
        }

        private fun accountKey(
            cipher: SegmentCipher,
            lock: KeyLock,
            accountId: String,
            purpose: String,
        ) = derive(cipher, lock, accountId.encodeToByteArray(), purpose)

        /** HKDF-SHA256, one block. */
        private fun derive(
            cipher: SegmentCipher,
            lock: KeyLock,
            secret: ByteArray,
            purpose: String,
        ) = cipher.hash(cipher.hash(lock.salt.encodeToByteArray(), secret), purpose.encodeToByteArray() + 1)

        private fun checkOf(
            cipher: SegmentCipher,
            dataKey: ByteArray,
            lock: KeyLock,
        ) = Base64.UrlSafe.encode(cipher.hash(dataKey, "check".encodeToByteArray() + lock.bound()))
    }
}

internal const val KEY_FILE_PREFIX = "key-"

private fun SegmentCipher.sealText(
    plain: ByteArray,
    key: ByteArray,
    lock: KeyLock,
): String = random(NONCE_BYTES).let { Base64.UrlSafe.encode(it + seal(plain, key, it, lock.bound())) }

private fun SegmentCipher.openText(
    text: String,
    key: ByteArray,
    lock: KeyLock,
): ByteArray? {
    val bytes = decodeOrNull(text)?.takeIf { it.size > NONCE_BYTES } ?: return null
    return open(bytes.copyOfRange(NONCE_BYTES, bytes.size), key, bytes.copyOf(NONCE_BYTES), lock.bound())
}
