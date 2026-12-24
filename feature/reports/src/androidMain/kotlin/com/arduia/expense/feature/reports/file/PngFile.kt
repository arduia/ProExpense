package com.arduia.expense.feature.reports.file

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream

private const val SIGNATURE = "\u0089PNG\r\n\u001A\n"
private const val DEPTH = 8
private const val COLOUR = 2
private const val BYTES = 3
private const val BUFFER = 64 * 1024
private const val RED = 16
private const val GREEN = 8

/**
 * Writes a picture a few rows at a time. A long report as one bitmap could need more memory than a phone gives an
 * app, and Android can only save a whole bitmap.
 */
internal class PngFile(
    private val out: OutputStream,
    private val width: Int,
    height: Int,
) {
    private val deflater = Deflater(Deflater.DEFAULT_COMPRESSION)
    private val data = DeflaterOutputStream(Chunks(), deflater, BUFFER)
    private val row = ByteArray(width * BYTES + 1)

    init {
        out.write(SIGNATURE.toByteArray(Charsets.ISO_8859_1))
        val head = ByteArrayOutputStream()
        with(DataOutputStream(head)) {
            writeInt(width)
            writeInt(height)
            write(byteArrayOf(DEPTH.toByte(), COLOUR.toByte(), 0, 0, 0))
        }
        chunk("IHDR", head.toByteArray())
    }

    /** [pixels] holds [rows] rows of opaque colours. */
    fun write(
        pixels: IntArray,
        rows: Int,
    ) {
        repeat(rows) { y ->
            var at = 1
            for (x in 0 until width) {
                val pixel = pixels[y * width + x]
                row[at++] = (pixel shr RED).toByte()
                row[at++] = (pixel shr GREEN).toByte()
                row[at++] = pixel.toByte()
            }
            data.write(row)
        }
    }

    fun finish() {
        data.close()
        deflater.end()
        chunk("IEND", ByteArray(0))
        out.flush()
    }

    /** The compressed rows, cut into the chunks a PNG is made of. */
    private inner class Chunks : OutputStream() {
        override fun write(byte: Int) = write(byteArrayOf(byte.toByte()), 0, 1)

        override fun write(
            bytes: ByteArray,
            offset: Int,
            length: Int,
        ) = chunk("IDAT", bytes.copyOfRange(offset, offset + length))
    }

    private fun chunk(
        name: String,
        content: ByteArray,
    ) {
        val named = name.toByteArray(Charsets.US_ASCII) + content
        with(DataOutputStream(out)) {
            writeInt(content.size)
            write(named)
            writeInt(CRC32().apply { update(named) }.value.toInt())
        }
    }
}
