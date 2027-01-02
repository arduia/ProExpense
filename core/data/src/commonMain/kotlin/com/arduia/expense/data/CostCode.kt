package com.arduia.expense.data

import com.arduia.expense.domain.FRIEND_AVATAR_COUNT

/** Who shares a cost, as the code says it; true only once the seal was checked. */
class CostSender(
    val name: String,
    val avatarIndex: Int?,
    val keys: PublicKeys,
)

sealed interface OpenedCostCode {
    /** [sealed] is what [signature] covers; nothing else may be used before that was checked. */
    class Copy(
        val sender: CostSender,
        val madeAtEpochMillis: Long,
        /** Compressed bytes of a [SharedContent]. */
        val content: ByteArray,
        val sealed: ByteArray,
        val signature: ByteArray,
    ) : OpenedCostCode

    data object Newer : OpenedCostCode

    /** Not a code of a shared cost; it may still be a friend's. */
    data object Other : OpenedCostCode

    data object Unusable : OpenedCostCode
}

/** A shared cost in a QR code: the beginning of a contact card with a kind of its own, then the content. */
object CostCodeFormat {
    /** So few that the squares stay large enough to be read from another screen. */
    const val MAX_BYTES = 720
    private const val VERSION = 1
    private const val FIRST_KIND = 2
    private const val COPY = 3
    private const val NO_AVATAR = 255
    private const val TIME_BYTES = 6
    private val mark = "PE".encodeToByteArray()

    /** What has to be signed; the signature is added at the end. */
    fun renderCopy(
        sender: CostSender,
        madeAtEpochMillis: Long,
        content: ByteArray,
    ): ByteArray {
        val out = ByteWriter()
        out.bytes(mark)
        out.byte(VERSION)
        out.byte(COPY)
        out.byte(sender.avatarIndex ?: NO_AVATAR)
        out.number(madeAtEpochMillis, TIME_BYTES)
        out.text(CardNames.clean(sender.name))
        out.bytes(sender.keys.signing + sender.keys.agreement)
        out.number(content.size.toLong(), 2)
        out.bytes(content)
        return out.done()
    }

    fun open(bytes: ByteArray): OpenedCostCode {
        val isMarked = bytes.size > mark.size + 1 && bytes.copyOf(mark.size).contentEquals(mark)
        if (!isMarked || bytes[mark.size].toInt() != VERSION) return OpenedCostCode.Other
        return when (bytes[mark.size + 1].toInt()) {
            in 0 until FIRST_KIND -> OpenedCostCode.Other
            COPY ->
                try {
                    ByteReader(bytes, mark.size + 2).copy()
                } catch (_: IllegalArgumentException) {
                    OpenedCostCode.Unusable
                }
            else -> OpenedCostCode.Newer
        }
    }

    private fun ByteReader.copy(): OpenedCostCode {
        val avatar = byte()
        require(avatar == NO_AVATAR || avatar < FRIEND_AVATAR_COUNT)
        val madeAt = number(TIME_BYTES)
        val name = text()
        require(CardNames.isUsable(name))
        val keys = PublicKeys(bytes(PublicKeys.KEY_BYTES), bytes(PublicKeys.KEY_BYTES))
        val content = bytes(number(2).toInt())
        val sealed = readSoFar()
        val signature = bytes(ContactCardFormat.SIGNATURE_BYTES)
        require(isAtEnd)
        val sender = CostSender(name, avatar.takeIf { it != NO_AVATAR }, keys)
        return OpenedCostCode.Copy(sender, madeAt, content, sealed, signature)
    }
}
