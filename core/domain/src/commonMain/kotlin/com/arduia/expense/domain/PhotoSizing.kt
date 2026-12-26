package com.arduia.expense.domain

import com.arduia.expense.shared.CropSquare

/** The centred square and the output edge for a picked photo (REQ-PRD-3 R10). */
data class PhotoCrop(
    val left: Int,
    val top: Int,
    val side: Int,
    val outputSide: Int,
)

object PhotoSizing {
    const val MAX_SIDE = 512
    const val MAX_INPUT_BYTES = 25L * 1024 * 1024
    const val JPEG_QUALITY = 85

    fun crop(
        width: Int,
        height: Int,
    ): PhotoCrop? {
        if (width <= 0 || height <= 0) return null
        val side = minOf(width, height)
        return PhotoCrop((width - side) / 2, (height - side) / 2, side, minOf(side, MAX_SIDE))
    }
}

sealed interface PhotoResult {
    class Ready(
        val jpeg: ByteArray,
    ) : PhotoResult

    data object Refused : PhotoResult
}

/** Turns picked image bytes into a small square JPEG; implemented per platform. */
interface PhotoProcessor {
    /** Without a [square] the largest one in the middle is taken. */
    suspend fun squareJpeg(
        bytes: ByteArray,
        square: CropSquare? = null,
    ): PhotoResult
}
