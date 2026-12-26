package com.arduia.expense.feature.loan.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.exifinterface.media.ExifInterface
import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.PhotoSizing
import com.arduia.expense.shared.CropSquare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

private const val PREVIEW_SIDE = 1080

/** Keeps a very large photo from filling the memory; about 64 MB while it is being cut. */
private const val MAX_DECODED_PIXELS = 16_000_000L

/** Fixes the phone's rotation, cuts one square, scales it to 512 px and saves a JPEG (REQ-PRD-3 R10, REQ-MORE-3 R7). */
class AndroidPhotoProcessor : PhotoProcessor {
    override suspend fun squareJpeg(
        bytes: ByteArray,
        square: CropSquare?,
    ): PhotoResult =
        withContext(Dispatchers.Default) {
            runCatching { cut(bytes, square) }.getOrDefault(PhotoResult.Refused)
        }

    /** The whole photo the right way up, at screen size; null when it cannot be read. */
    suspend fun preview(bytes: ByteArray): Bitmap? =
        withContext(Dispatchers.Default) {
            runCatching {
                sizeOf(bytes)?.let { size ->
                    val decoded = decode(bytes, size.sampleFor(maxOf(size.width, size.height), PREVIEW_SIDE))
                    val turn = turn(bytes, decoded)
                    Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, turn, true)
                }
            }.getOrNull()
        }

    private fun cut(
        bytes: ByteArray,
        square: CropSquare?,
    ): PhotoResult {
        val size = requireNotNull(sizeOf(bytes))
        val isOnItsSide = turnOf(bytes).let { it == TURN_LEFT || it == TURN_RIGHT || it in MIRRORED_ON_ITS_SIDE }
        val width = if (isOnItsSide) size.height else size.width
        val height = if (isOnItsSide) size.width else size.height
        val part = square ?: requireNotNull(centred(width, height))
        val side = (part.side * width).toInt().coerceAtLeast(1)
        val output = minOf(side, PhotoSizing.MAX_SIDE)

        val decoded = decode(bytes, size.sampleFor(side, output))
        val uprightWidth = if (isOnItsSide) decoded.height else decoded.width
        val matrix = turn(bytes, decoded)
        matrix.postTranslate(-part.left * uprightWidth, -part.top * uprightWidth)
        matrix.postScale(output / (part.side * uprightWidth), output / (part.side * uprightWidth))
        val result = Bitmap.createBitmap(output, output, Bitmap.Config.ARGB_8888)
        Canvas(result).drawBitmap(decoded, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        val out = ByteArrayOutputStream()
        result.compress(Bitmap.CompressFormat.JPEG, PhotoSizing.JPEG_QUALITY, out)
        return PhotoResult.Ready(out.toByteArray())
    }

    private fun centred(
        width: Int,
        height: Int,
    ): CropSquare? =
        PhotoSizing.crop(width, height)?.let {
            CropSquare(it.left / width.toFloat(), it.top / width.toFloat(), it.side / width.toFloat())
        }
}

private class PhotoSize(
    val width: Int,
    val height: Int,
) {
    /** Halves the photo for as long as [side] keeps at least [wanted] pixels. */
    fun sampleFor(
        side: Int,
        wanted: Int,
    ): Int {
        var sample = 1
        while (side / (sample * 2) >= wanted || pixelsAt(sample) > MAX_DECODED_PIXELS) sample *= 2
        return sample
    }

    private fun pixelsAt(sample: Int) = (width / sample).toLong() * (height / sample)
}

private fun sizeOf(bytes: ByteArray): PhotoSize? {
    if (bytes.isEmpty() || bytes.size > PhotoSizing.MAX_INPUT_BYTES) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    return PhotoSize(bounds.outWidth, bounds.outHeight).takeIf { it.width > 0 && it.height > 0 }
}

private fun decode(
    bytes: ByteArray,
    sample: Int,
): Bitmap {
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
}

private const val QUARTER = 90f
private const val TURN_RIGHT = ExifInterface.ORIENTATION_ROTATE_90
private const val TURN_LEFT = ExifInterface.ORIENTATION_ROTATE_270
private val MIRRORED_ON_ITS_SIDE = setOf(ExifInterface.ORIENTATION_TRANSPOSE, ExifInterface.ORIENTATION_TRANSVERSE)

private fun turnOf(bytes: ByteArray): Int =
    runCatching {
        ExifInterface(ByteArrayInputStream(bytes))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

/** Turns [bitmap] the right way up, with its corner back at 0,0. */
private fun turn(
    bytes: ByteArray,
    bitmap: Bitmap,
): Matrix {
    val matrix = Matrix()
    when (turnOf(bytes)) {
        TURN_RIGHT -> matrix.postRotate(QUARTER)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(QUARTER * 2)
        TURN_LEFT -> matrix.postRotate(-QUARTER)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(QUARTER)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(-QUARTER)
            matrix.postScale(-1f, 1f)
        }
    }
    val turned = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
    matrix.mapRect(turned)
    matrix.postTranslate(-turned.left, -turned.top)
    return matrix
}
