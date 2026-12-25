package com.arduia.expense.feature.sync.profile

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM with a key derived (HKDF-SHA256) from Google's account id and a random salt per file, so the
 * same account can open it on a new phone without typing anything. Its limit: it protects the file on its
 * own; whoever also knows the account id, Google included, could derive the key (REQ-ONB-2 R3).
 *
 * Layout: "PEPF", version, 16-byte salt, 12-byte IV, sealed bytes. The first 33 bytes are authenticated too.
 */
class AesProfileCipher(
    private val random: SecureRandom = SecureRandom(),
) : ProfileCipher {
    override fun seal(
        plain: ByteArray,
        accountId: String,
    ): ByteArray {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val header = MAGIC + VERSION + salt + iv
        return header + cipher(Cipher.ENCRYPT_MODE, accountId, header).doFinal(plain)
    }

    override fun open(
        sealed: ByteArray,
        accountId: String,
    ): OpenedCopy {
        val isOurs = sealed.size > MAGIC.size && sealed.copyOf(MAGIC.size).contentEquals(MAGIC)
        return when {
            isOurs && sealed[MAGIC.size] > VERSION -> OpenedCopy.NewerVersion
            !isOurs || sealed.size <= HEADER_BYTES || sealed[MAGIC.size] != VERSION -> OpenedCopy.Unreadable
            else -> decrypt(sealed, accountId)
        }
    }

    private fun decrypt(
        sealed: ByteArray,
        accountId: String,
    ): OpenedCopy =
        try {
            val cipher = cipher(Cipher.DECRYPT_MODE, accountId, sealed.copyOf(HEADER_BYTES))
            OpenedCopy.Content(cipher.doFinal(sealed, HEADER_BYTES, sealed.size - HEADER_BYTES))
        } catch (_: GeneralSecurityException) {
            OpenedCopy.Unreadable
        }

    private fun cipher(
        mode: Int,
        accountId: String,
        header: ByteArray,
    ): Cipher {
        val saltAt = MAGIC.size + 1
        val key = deriveKey(accountId, header.copyOfRange(saltAt, saltAt + SALT_BYTES))
        val iv = header.copyOfRange(saltAt + SALT_BYTES, HEADER_BYTES)
        return Cipher.getInstance(TRANSFORMATION).apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
            updateAAD(header)
        }
    }

    private fun deriveKey(
        accountId: String,
        salt: ByteArray,
    ): ByteArray {
        val extracted = hmac(salt, accountId.encodeToByteArray())
        return hmac(extracted, KEY_PURPOSE.encodeToByteArray() + FIRST_BLOCK)
    }

    private fun hmac(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray = Mac.getInstance(HMAC).apply { init(SecretKeySpec(key, HMAC)) }.doFinal(data)

    private companion object {
        val MAGIC = "PEPF".encodeToByteArray()
        const val VERSION: Byte = 1
        const val FIRST_BLOCK: Byte = 1
        const val SALT_BYTES = 16
        const val IV_BYTES = 12
        const val HEADER_BYTES = 33
        const val TAG_BITS = 128
        const val HMAC = "HmacSHA256"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_PURPOSE = "proexpense-profile-copy-v1"
    }
}
