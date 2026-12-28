package com.arduia.expense.feature.sync

import com.arduia.expense.feature.sync.SegmentCipher.Companion.KEY_BYTES
import java.io.ByteArrayOutputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.Inflater
import java.util.zip.InflaterOutputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.experimental.xor

class JvmSegmentCipher(
    private val random: SecureRandom = SecureRandom(),
) : SegmentCipher {
    override fun random(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    override fun hash(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray = macFor(key).doFinal(data)

    // Written out because PBKDF2 with SHA-256 came to Android with version 8. One block is a whole key.
    override fun stretch(
        pin: String,
        salt: ByteArray,
        rounds: Int,
    ): ByteArray {
        val mac = macFor(pin.encodeToByteArray())
        mac.update(salt)
        val block = mac.doFinal(FIRST_BLOCK)
        val result = block.copyOf()
        repeat(rounds - 1) {
            mac.update(block)
            mac.doFinal(block, 0)
            for (i in 0 until KEY_BYTES) result[i] = result[i] xor block[i]
        }
        return result
    }

    override fun seal(
        plain: ByteArray,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ): ByteArray = cipher(Cipher.ENCRYPT_MODE, key, nonce, bound).doFinal(plain)

    override fun open(
        sealed: ByteArray,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ): ByteArray? =
        try {
            cipher(Cipher.DECRYPT_MODE, key, nonce, bound).doFinal(sealed)
        } catch (_: GeneralSecurityException) {
            null
        }

    override fun compress(plain: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
        return try {
            ByteArrayOutputStream()
                .also { out -> DeflaterOutputStream(out, deflater).use { it.write(plain) } }
                .toByteArray()
        } finally {
            deflater.end()
        }
    }

    override fun expand(compressed: ByteArray): ByteArray {
        val inflater = Inflater(true)
        return try {
            ByteArrayOutputStream()
                .also { out -> InflaterOutputStream(out, inflater).use { it.write(compressed) } }
                .toByteArray()
        } finally {
            inflater.end()
        }
    }

    private fun macFor(key: ByteArray): Mac = Mac.getInstance(HMAC).apply { init(SecretKeySpec(key, HMAC)) }

    private fun cipher(
        mode: Int,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(bound)
        }

    private companion object {
        const val HMAC = "HmacSHA256"
        const val TAG_BITS = 128
        val FIRST_BLOCK = byteArrayOf(0, 0, 0, 1)
    }
}
