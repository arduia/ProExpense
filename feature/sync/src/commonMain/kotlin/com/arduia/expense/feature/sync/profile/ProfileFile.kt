package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.domain.ProfilePicture

/**
 * The plain content of the profile copy: a list of (tag, 4-byte length, bytes). A reader skips tags it does
 * not know, so a later version can add fields. Always encrypted by [ProfileCipher] before it leaves the phone.
 */
internal object ProfileFile {
    private const val TAG_NAME = 1
    private const val TAG_CURRENCY = 2
    private const val TAG_AVATAR = 3
    private const val TAG_PHOTO = 4
    private const val LENGTH_BYTES = 4
    private const val BYTE_BITS = 8
    private const val BYTE_MASK = 0xFF

    fun encode(profile: FoundProfile): ByteArray {
        val picture = profile.picture
        val fields =
            buildList {
                if (profile.name.isNotBlank()) add(TAG_NAME to profile.name.encodeToByteArray())
                profile.currencyCode?.let { add(TAG_CURRENCY to it.encodeToByteArray()) }
                if (picture is ProfilePicture.Avatar) add(TAG_AVATAR to intBytes(picture.index))
                if (picture is ProfilePicture.Photo) add(TAG_PHOTO to picture.jpeg)
            }
        return fields.fold(ByteArray(0)) { all, (tag, bytes) ->
            all + byteArrayOf(tag.toByte()) + intBytes(bytes.size) + bytes
        }
    }

    /** Null when the bytes are not a whole list of fields. */
    fun decode(bytes: ByteArray): FoundProfile? {
        var profile = FoundProfile()
        var at = 0
        while (at < bytes.size) {
            val start = at + 1 + LENGTH_BYTES
            val length = if (start <= bytes.size) readInt(bytes, at + 1) else -1
            if (length < 0 || length > bytes.size - start) return null
            profile = profile.with(bytes[at].toInt(), bytes.copyOfRange(start, start + length))
            at = start + length
        }
        return profile
    }

    private fun FoundProfile.with(
        tag: Int,
        value: ByteArray,
    ): FoundProfile =
        when (tag) {
            TAG_NAME -> copy(name = value.decodeToString())
            TAG_CURRENCY -> copy(currencyCode = value.decodeToString())
            TAG_AVATAR ->
                if (value.size == LENGTH_BYTES) copy(picture = ProfilePicture.Avatar(readInt(value, 0))) else this
            TAG_PHOTO -> copy(picture = ProfilePicture.Photo(value))
            else -> this
        }

    private fun intBytes(value: Int): ByteArray =
        ByteArray(LENGTH_BYTES) { at ->
            (value shr (BYTE_BITS * (LENGTH_BYTES - 1 - at))).toByte()
        }

    private fun readInt(
        bytes: ByteArray,
        at: Int,
    ): Int = (0 until LENGTH_BYTES).fold(0) { all, i -> (all shl BYTE_BITS) or (bytes[at + i].toInt() and BYTE_MASK) }
}
