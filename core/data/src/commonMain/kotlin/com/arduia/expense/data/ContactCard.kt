package com.arduia.expense.data

import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.FriendRules

/** How a card travels; it is part of what is sealed, so a code kept as a picture or a file stays a code. */
enum class CardKind { CODE, FILE }

/** What friends see of the user. */
data class CardProfile(
    val name: String,
    val avatarIndex: Int? = null,
    val isSignedIn: Boolean = false,
    /** Null unless the user shows it. */
    val email: String? = null,
)

/** A key that joined the account later; [proof] is its own signature, so friends who know it find the account again. */
class FormerKey(
    val keys: ByteArray,
    val proof: ByteArray,
)

/** The profile as it goes into a code or a contact file. */
class ContactCard(
    val kind: CardKind,
    val profile: CardProfile,
    val madeAtEpochMillis: Long,
    val keys: PublicKeys,
    /** The beginning of the account id of the friend it is shown to, which tells them that the user has theirs. */
    val knows: ByteArray? = null,
    val formerKeys: List<FormerKey> = emptyList(),
)

sealed interface OpenedCard {
    /** [sealed] is what [signature] covers; nothing of the card may be used before that was checked. */
    class Card(
        val card: ContactCard,
        val sealed: ByteArray,
        val signature: ByteArray,
    ) : OpenedCard

    data object Newer : OpenedCard

    data object Unusable : OpenedCard
}

/**
 * The bytes of a card: mark, version, kind, flags, avatar, time, name, email, known account, keys, former keys,
 * signature. Anything that is not exactly this is refused.
 */
object ContactCardFormat {
    const val MAX_BYTES = 1_024
    const val KNOWN_BYTES = 8
    const val SIGNATURE_BYTES = 64
    const val FORMER_MAX = 3

    private const val VERSION = 1
    private const val NO_AVATAR = 255
    private const val TIME_BYTES = 6
    private const val SIGNED_IN = 1
    private const val WITH_EMAIL = 2
    private const val WITH_KNOWN = 4
    private const val ALL_FLAGS = SIGNED_IN or WITH_EMAIL or WITH_KNOWN
    private val mark = "PE".encodeToByteArray()

    /** What has to be signed; the signature is added at the end. */
    fun render(card: ContactCard): ByteArray {
        val out = Writer()
        out.bytes(mark)
        out.byte(VERSION)
        out.byte(card.kind.ordinal)
        val email = card.profile.email?.takeIf { it.length <= FriendRules.EMAIL_MAX }
        out.byte(
            (if (card.profile.isSignedIn) SIGNED_IN else 0) or
                (if (email != null) WITH_EMAIL else 0) or
                (if (card.knows != null) WITH_KNOWN else 0),
        )
        out.byte(card.profile.avatarIndex ?: NO_AVATAR)
        out.number(card.madeAtEpochMillis, TIME_BYTES)
        out.text(CardNames.clean(card.profile.name))
        email?.let(out::text)
        card.knows?.let { out.bytes(it.copyOf(KNOWN_BYTES)) }
        out.bytes(card.keys.signing + card.keys.agreement)
        val former = card.formerKeys.take(FORMER_MAX)
        out.byte(former.size)
        former.forEach { out.bytes(it.keys + it.proof) }
        return out.done()
    }

    fun open(bytes: ByteArray): OpenedCard {
        if (bytes.size <= mark.size || bytes.size > MAX_BYTES || !bytes.copyOf(mark.size).contentEquals(mark)) {
            return OpenedCard.Unusable
        }
        val version = bytes[mark.size].toInt() and BYTE
        if (version != VERSION) return if (version > VERSION) OpenedCard.Newer else OpenedCard.Unusable
        return try {
            Reader(bytes, mark.size + 1).card()
        } catch (_: IllegalArgumentException) {
            OpenedCard.Unusable
        }
    }

    private fun Reader.card(): OpenedCard {
        val kind = requireNotNull(CardKind.entries.getOrNull(byte()))
        val flags = byte()
        require(flags and ALL_FLAGS.inv() == 0)
        val avatar = byte()
        require(avatar == NO_AVATAR || avatar < FRIEND_AVATAR_COUNT)
        val madeAt = number(TIME_BYTES)
        val name = text()
        require(CardNames.isUsable(name))
        val email = if (flags and WITH_EMAIL != 0) text() else null
        require(email == null || isEmail(email))
        val knows = if (flags and WITH_KNOWN != 0) bytes(KNOWN_BYTES) else null
        val keys = PublicKeys(bytes(PublicKeys.KEY_BYTES), bytes(PublicKeys.KEY_BYTES))
        val formerCount = byte()
        require(formerCount <= FORMER_MAX)
        val former = List(formerCount) { FormerKey(bytes(2 * PublicKeys.KEY_BYTES), bytes(SIGNATURE_BYTES)) }
        val sealed = readSoFar()
        val signature = bytes(SIGNATURE_BYTES)
        require(isAtEnd)
        val profile = CardProfile(name, avatar.takeIf { it != NO_AVATAR }, flags and SIGNED_IN != 0, email)
        return OpenedCard.Card(ContactCard(kind, profile, madeAt, keys, knows, former), sealed, signature)
    }

    private fun isEmail(text: String): Boolean =
        FriendRules.validate(null, "a", null, text, null, emptyList()).isEmpty() && CardNames.hasOnlyVisible(text)

    private class Writer {
        private val parts = mutableListOf<ByteArray>()

        fun byte(value: Int) = bytes(byteArrayOf(value.toByte()))

        fun bytes(value: ByteArray) {
            parts += value
        }

        fun number(
            value: Long,
            size: Int,
        ) = bytes(ByteArray(size) { (value ushr (Byte.SIZE_BITS * (size - 1 - it))).toByte() })

        fun text(value: String) {
            val encoded = value.encodeToByteArray()
            require(encoded.size <= BYTE)
            byte(encoded.size)
            bytes(encoded)
        }

        fun done(): ByteArray = parts.fold(ByteArray(0)) { all, part -> all + part }
    }

    private class Reader(
        private val all: ByteArray,
        private var at: Int,
    ) {
        val isAtEnd: Boolean get() = at == all.size

        fun readSoFar(): ByteArray = all.copyOf(at)

        fun bytes(size: Int): ByteArray {
            require(size <= all.size - at)
            return all.copyOfRange(at, at + size).also { at += size }
        }

        fun byte(): Int = bytes(1)[0].toInt() and BYTE

        fun number(size: Int): Long = bytes(size).fold(0L) { sum, next -> (sum shl Byte.SIZE_BITS) or (next.toLong() and BYTE.toLong()) }

        fun text(): String {
            val encoded = bytes(byte())
            return try {
                encoded.decodeToString(throwOnInvalidSequence = true)
            } catch (broken: CharacterCodingException) {
                throw IllegalArgumentException(broken)
            }
        }
    }

    private const val BYTE = 0xFF
}

/** Names that come from somebody else's phone: nothing in them may hide, reverse or break the text around them. */
object CardNames {
    private const val JOINER = '\u200D'
    private const val NON_JOINER = '\u200C'
    private val hidden =
        setOf(
            CharCategory.CONTROL,
            CharCategory.FORMAT,
            CharCategory.LINE_SEPARATOR,
            CharCategory.PARAGRAPH_SEPARATOR,
            CharCategory.PRIVATE_USE,
            CharCategory.UNASSIGNED,
        )

    fun isUsable(name: String): Boolean =
        name.isNotBlank() && name == name.trim() && name.length <= FriendRules.NAME_MAX && hasOnlyVisible(name)

    fun hasOnlyVisible(text: String): Boolean = text.none(::isHidden)

    fun clean(name: String): String =
        name
            .filterNot(::isHidden)
            .trim()
            .take(FriendRules.NAME_MAX)
            .dropLastWhile { it.isHighSurrogate() }
            .trim()

    // The joiners belong to ordinary names and emoji in several languages.
    private fun isHidden(char: Char) = char.category in hidden && char != JOINER && char != NON_JOINER
}

/** The card as the text of a QR code: only signs of its compact letter mode, and no space a scanner could trim. */
object CardText {
    private const val SIGNS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private const val SIGN_BITS = 5
    private const val SIGN_MASK = 31
    private const val BYTE = 0xFF

    fun encode(bytes: ByteArray): String =
        buildString {
            var held = 0
            var bits = 0
            bytes.forEach { byte ->
                held = (held shl Byte.SIZE_BITS) or (byte.toInt() and BYTE)
                bits += Byte.SIZE_BITS
                while (bits >= SIGN_BITS) {
                    bits -= SIGN_BITS
                    append(SIGNS[(held ushr bits) and SIGN_MASK])
                }
                held = held and ((1 shl bits) - 1)
            }
            if (bits > 0) append(SIGNS[(held shl (SIGN_BITS - bits)) and SIGN_MASK])
        }

    /** Null for anything else than [encode] makes. */
    fun decode(text: String): ByteArray? {
        if (text.length > ContactCardFormat.MAX_BYTES * 2) return null
        val out = ArrayList<Byte>(text.length)
        var held = 0
        var bits = 0
        text.forEach { sign ->
            val value = SIGNS.indexOf(sign)
            if (value < 0) return null
            held = (held shl SIGN_BITS) or value
            bits += SIGN_BITS
            if (bits >= Byte.SIZE_BITS) {
                bits -= Byte.SIZE_BITS
                out += (held ushr bits).toByte()
                held = held and ((1 shl bits) - 1)
            }
        }
        return out.toByteArray().takeIf { encode(it) == text }
    }
}
