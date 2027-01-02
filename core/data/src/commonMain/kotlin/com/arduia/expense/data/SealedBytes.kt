package com.arduia.expense.data

/** The parts of a sealed text one after the other; numbers begin with their largest byte. */
internal class ByteWriter {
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

    /** Seven bits in each byte, so small amounts are short. */
    fun amount(value: Long) {
        require(value >= 0)
        var left = value
        while (left > SEVEN_BITS) {
            byte((left.toInt() and SEVEN_BITS) or MORE)
            left = left ushr SEVEN
        }
        byte(left.toInt())
    }

    fun done(): ByteArray = parts.fold(ByteArray(0)) { all, part -> all + part }

    companion object {
        const val BYTE = 0xFF
        const val SEVEN = 7
        const val SEVEN_BITS = 0x7F
        const val MORE = 0x80
    }
}

/** Throws [IllegalArgumentException] for everything that [ByteWriter] does not write. */
internal class ByteReader(
    private val all: ByteArray,
    private var at: Int,
) {
    val isAtEnd: Boolean get() = at == all.size

    fun readSoFar(): ByteArray = all.copyOf(at)

    fun bytes(size: Int): ByteArray {
        require(size <= all.size - at)
        return all.copyOfRange(at, at + size).also { at += size }
    }

    fun byte(): Int = bytes(1)[0].toInt() and ByteWriter.BYTE

    fun number(size: Int): Long =
        bytes(size).fold(0L) { sum, next ->
            (sum shl Byte.SIZE_BITS) or
                (next.toLong() and ByteWriter.BYTE.toLong())
        }

    fun amount(): Long {
        var sum = 0L
        var shift = 0
        do {
            require(shift < Long.SIZE_BITS - 1)
            val next = byte()
            sum = sum or ((next and ByteWriter.SEVEN_BITS).toLong() shl shift)
            shift += ByteWriter.SEVEN
        } while (next and ByteWriter.MORE != 0)
        return sum
    }

    fun text(): String {
        val encoded = bytes(byte())
        return try {
            encoded.decodeToString(throwOnInvalidSequence = true)
        } catch (broken: CharacterCodingException) {
            throw IllegalArgumentException(broken)
        }
    }
}
