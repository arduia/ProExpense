package com.arduia.expense.data

import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECFieldFp
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPrivateKeySpec
import java.security.spec.ECPublicKeySpec
import javax.crypto.KeyAgreement

/** P-256 in the short forms every platform reads: 32-byte secrets, 33-byte public keys, 64-byte signatures. */
@Suppress("MagicNumber")
internal object P256 {
    class Pair(
        val secret: ByteArray,
        val public: ByteArray,
    )

    private const val NUMBER_BYTES = 32
    private const val SIGNATURE = "SHA256withECDSA"
    private val curve: ECParameterSpec by lazy {
        AlgorithmParameters
            .getInstance("EC")
            .apply { init(ECGenParameterSpec("secp256r1")) }
            .getParameterSpec(ECParameterSpec::class.java)
    }
    private val prime get() = (curve.curve.field as ECFieldFp).p
    private val three = BigInteger.valueOf(3)

    fun newPair(): Pair {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"), SecureRandom())
        val made = generator.generateKeyPair()
        return Pair((made.private as ECPrivateKey).s.fixed(), shortForm((made.public as ECPublicKey).w))
    }

    fun sign(
        secret: ByteArray,
        data: ByteArray,
    ): ByteArray {
        val signature = Signature.getInstance(SIGNATURE)
        signature.initSign(secretKey(secret))
        signature.update(data)
        return fromDer(signature.sign())
    }

    fun isSignedBy(
        public: ByteArray,
        data: ByteArray,
        signature: ByteArray,
    ): Boolean =
        try {
            val key = publicKey(public)
            key != null &&
                signature.size == 2 * NUMBER_BYTES &&
                Signature.getInstance(SIGNATURE).run {
                    initVerify(key)
                    update(data)
                    verify(toDer(signature))
                }
        } catch (_: GeneralSecurityException) {
            false
        }

    /** Both sides come to the same 32 bytes, each with their own secret and the public key of the other. */
    fun agree(
        secret: ByteArray,
        public: ByteArray,
    ): ByteArray? =
        try {
            publicKey(public)?.let { key ->
                KeyAgreement.getInstance("ECDH").run {
                    init(secretKey(secret))
                    doPhase(key, true)
                    generateSecret()
                }
            }
        } catch (_: GeneralSecurityException) {
            null
        }

    fun isSecret(secret: ByteArray): Boolean =
        secret.size == NUMBER_BYTES && BigInteger(1, secret).let { it.signum() > 0 && it < curve.order }

    /** True when the two halves belong together. */
    fun isPair(
        secret: ByteArray,
        public: ByteArray,
    ): Boolean = isSecret(secret) && isSignedBy(public, PROBE, sign(secret, PROBE))

    private fun secretKey(secret: ByteArray): PrivateKey =
        KeyFactory.getInstance("EC").generatePrivate(ECPrivateKeySpec(BigInteger(1, secret), curve))

    /** Null when it is no point of the curve. */
    fun publicKey(short: ByteArray): PublicKey? {
        if (short.size != NUMBER_BYTES + 1 || short[0].toInt() !in 2..3) return null
        val x = BigInteger(1, short.copyOfRange(1, short.size))
        if (x >= prime) return null
        val square = (x.modPow(three, prime) + curve.curve.a * x + curve.curve.b).mod(prime)
        // The prime is 3 modulo 4, so this is the root if there is one.
        val root = square.modPow((prime + BigInteger.ONE).shiftRight(2), prime)
        if (root.multiply(root).mod(prime) != square) return null
        val isOdd = short[0].toInt() == 3
        val y = if (root.testBit(0) == isOdd) root else prime - root
        return KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(ECPoint(x, y), curve))
    }

    private fun shortForm(point: ECPoint): ByteArray = byteArrayOf(if (point.affineY.testBit(0)) 3 else 2) + point.affineX.fixed()

    private fun BigInteger.fixed(): ByteArray {
        val bytes = toByteArray().dropWhile { it.toInt() == 0 }.toByteArray()
        return ByteArray(NUMBER_BYTES - bytes.size) + bytes
    }

    private fun fromDer(der: ByteArray): ByteArray {
        val firstLength = der[3].toInt()
        val first = BigInteger(der.copyOfRange(4, 4 + firstLength))
        val secondAt = 4 + firstLength + 2
        val second = BigInteger(der.copyOfRange(secondAt, secondAt + der[secondAt - 1].toInt()))
        return first.fixed() + second.fixed()
    }

    private fun toDer(raw: ByteArray): ByteArray {
        val numbers =
            listOf(raw.copyOf(NUMBER_BYTES), raw.copyOfRange(NUMBER_BYTES, raw.size)).map { BigInteger(1, it).toByteArray() }
        val body = numbers.fold(ByteArray(0)) { all, number -> all + byteArrayOf(2, number.size.toByte()) + number }
        return byteArrayOf(0x30, body.size.toByte()) + body
    }

    private val PROBE = "proexpense".encodeToByteArray()
}
