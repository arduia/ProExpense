package com.arduia.expense.feature.sync

import com.arduia.expense.data.SegmentCipher
import com.arduia.expense.data.SegmentCipher.Companion.NONCE_BYTES
import com.arduia.expense.data.SegmentCipher.Companion.TAG_BYTES
import kotlin.io.encoding.Base64

/** Whose rows a file holds, and which. It is never readable in Drive. */
data class SegmentLabel(
    val owner: String,
    val segment: String,
    val part: Int = 0,
) {
    internal fun text() = "$owner/$segment/$part"
}

sealed interface OpenedSegment {
    class Rows(
        val rows: List<String>,
    ) : OpenedSegment

    /** Written before the copy got the key it has now; its owner writes it again. */
    data object OtherKey : OpenedSegment

    data object NewerVersion : OpenedSegment

    data object Damaged : OpenedSegment
}

/**
 * One file of rows (REQ-SYNC-3 R9). Layout: "PESG", version, 4 bytes that tell keys apart, 12-byte nonce, sealed
 * content. The content is the compressed rows, one per line, filled up so that every file is a whole number of KB
 * and its size says little. The label is part of what is sealed, so two files cannot be swapped.
 */
class SegmentCodec(
    private val cipher: SegmentCipher,
) {
    fun seal(
        rows: List<String>,
        label: SegmentLabel,
        key: ByteArray,
    ): ByteArray {
        val packed = cipher.compress(rows.joinToString("\n").encodeToByteArray())
        val used = OVERHEAD + LENGTH_BYTES + packed.size
        val total = (used + BLOCK - 1) / BLOCK * BLOCK
        val header = MAGIC + VERSION + mark(key)
        val nonce = cipher.random(NONCE_BYTES)
        val content = packed.size.toBytes() + packed + ByteArray(total - used)
        return header + nonce + cipher.seal(content, key, nonce, header + label.text().encodeToByteArray())
    }

    fun open(
        file: ByteArray,
        label: SegmentLabel,
        key: ByteArray,
    ): OpenedSegment {
        val isOurs = file.size > OVERHEAD && file.copyOf(MAGIC.size).contentEquals(MAGIC)
        return when {
            !isOurs -> OpenedSegment.Damaged
            file[MAGIC.size] > VERSION -> OpenedSegment.NewerVersion
            !file.copyOfRange(MAGIC.size + 1, HEADER_BYTES).contentEquals(mark(key)) -> OpenedSegment.OtherKey
            else -> read(file, label, key)?.let(OpenedSegment::Rows) ?: OpenedSegment.Damaged
        }
    }

    private fun read(
        file: ByteArray,
        label: SegmentLabel,
        key: ByteArray,
    ): List<String>? {
        val header = file.copyOf(HEADER_BYTES)
        val nonce = file.copyOfRange(HEADER_BYTES, HEADER_BYTES + NONCE_BYTES)
        val sealed = file.copyOfRange(HEADER_BYTES + NONCE_BYTES, file.size)
        val content = cipher.open(sealed, key, nonce, header + label.text().encodeToByteArray()) ?: return null
        val packed = content.copyOfRange(LENGTH_BYTES, LENGTH_BYTES + content.toInt())
        return cipher
            .expand(packed)
            .decodeToString()
            .split("\n")
            .filter { it.isNotEmpty() }
    }

    /** The same label always looks the same, so its nonce comes from the label itself. */
    fun sealLabel(
        label: SegmentLabel,
        key: ByteArray,
    ): String {
        val plain = label.text().encodeToByteArray()
        val nonce = cipher.hash(key, LABEL + plain).copyOf(NONCE_BYTES)
        return Base64.UrlSafe.encode(nonce + cipher.seal(plain, key, nonce, LABEL))
    }

    fun openLabel(
        text: String,
        key: ByteArray,
    ): SegmentLabel? {
        val bytes = decodeOrNull(text)?.takeIf { it.size > NONCE_BYTES } ?: return null
        val nonce = bytes.copyOf(NONCE_BYTES)
        val plain = cipher.open(bytes.copyOfRange(NONCE_BYTES, bytes.size), key, nonce, LABEL) ?: return null
        val (owner, segment, part) = plain.decodeToString().split("/")
        return SegmentLabel(owner, segment, part.toInt())
    }

    private fun mark(key: ByteArray) = cipher.hash(key, MARK).copyOf(MARK_BYTES)

    private companion object {
        val MAGIC = "PESG".encodeToByteArray()
        val LABEL = "proexpense-label-v1".encodeToByteArray()
        val MARK = "proexpense-mark-v1".encodeToByteArray()
        const val VERSION: Byte = 1
        const val MARK_BYTES = 4
        const val LENGTH_BYTES = 4
        const val HEADER_BYTES = 9
        const val OVERHEAD = HEADER_BYTES + NONCE_BYTES + TAG_BYTES
        const val BLOCK = 1024
    }
}

internal fun decodeOrNull(text: String): ByteArray? =
    try {
        Base64.UrlSafe.decode(text)
    } catch (_: IllegalArgumentException) {
        null
    }

private const val BYTE_BITS = 8
private const val BYTE_MASK = 0xFF

private fun Int.toBytes() = ByteArray(Int.SIZE_BYTES) { (this ushr BYTE_BITS * (Int.SIZE_BYTES - 1 - it)).toByte() }

private fun ByteArray.toInt() =
    take(Int.SIZE_BYTES).fold(0) { sum, byte ->
        (sum shl BYTE_BITS) or (byte.toInt() and BYTE_MASK)
    }
