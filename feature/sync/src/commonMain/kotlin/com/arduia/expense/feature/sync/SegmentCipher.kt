package com.arduia.expense.feature.sync

/** The platform's cryptography and compression, as the files in Drive need them (REQ-SYNC-3 R9, R10). */
interface SegmentCipher {
    fun random(size: Int): ByteArray

    /** HMAC-SHA256. */
    fun hash(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray

    /** PBKDF2 with HMAC-SHA256; slow on purpose, so a short PIN cannot be tried quickly. */
    fun stretch(
        pin: String,
        salt: ByteArray,
        rounds: Int,
    ): ByteArray

    /** AES-256-GCM. [bound] is not hidden, but [open] fails when it is another one. */
    fun seal(
        plain: ByteArray,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ): ByteArray

    /** Null when the key is another one or anything was changed. */
    fun open(
        sealed: ByteArray,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ): ByteArray?

    fun compress(plain: ByteArray): ByteArray

    fun expand(compressed: ByteArray): ByteArray

    companion object {
        const val KEY_BYTES = 32
        const val NONCE_BYTES = 12
        const val TAG_BYTES = 16
    }
}
