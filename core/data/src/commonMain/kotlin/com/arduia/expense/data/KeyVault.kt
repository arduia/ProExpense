package com.arduia.expense.data

/** The two public halves of one phone's key: one proves who wrote something, the other lets friends lock for it. */
data class PublicKeys(
    val signing: ByteArray,
    val agreement: ByteArray,
) {
    override fun equals(other: Any?): Boolean =
        other is PublicKeys && signing.contentEquals(other.signing) && agreement.contentEquals(other.agreement)

    override fun hashCode(): Int = signing.contentHashCode()

    companion object {
        const val KEY_BYTES = 33
    }
}

/** The secret halves. They leave the vault only to be locked for the user's own cloud or a backup with a password. */
class SecretKeys(
    val signing: ByteArray,
    val agreement: ByteArray,
)

/** Keeps the secret key of the account on this phone; neither the user nor a friend ever sees it. */
interface KeyVault {
    /** Null when there is none, or when it cannot be opened any more. */
    suspend fun publicKeys(): PublicKeys?

    /** A new random key in place of the one before. */
    suspend fun renew(): PublicKeys

    /** Null without a key. */
    suspend fun sign(data: ByteArray): ByteArray?

    /** As [sign], with keys that are not in the vault. Null when they are not valid. */
    fun signWith(
        keys: SecretKeys,
        data: ByteArray,
    ): ByteArray?

    fun isSignedBy(
        signingKey: ByteArray,
        data: ByteArray,
        signature: ByteArray,
    ): Boolean

    /**
     * A secret that only the user and the owner of [agreementKey] can calculate (REQ-PRD-6 R17). Null without a key,
     * or when [agreementKey] is none.
     */
    suspend fun agree(agreementKey: ByteArray): ByteArray?

    /** As [agree], with a secret that is not in the vault. */
    fun agreeWith(
        agreementSecret: ByteArray,
        agreementKey: ByteArray,
    ): ByteArray?

    suspend fun secretKeys(): SecretKeys?

    /** Null when they are not valid keys. */
    fun publicKeysOf(secret: SecretKeys): PublicKeys?

    /** False when they are not valid keys; then nothing changes. */
    suspend fun replace(keys: SecretKeys): Boolean

    suspend fun clear()
}
