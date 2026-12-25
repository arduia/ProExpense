package com.arduia.expense.feature.loan.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.PhotoSizing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

private const val DECODE_TARGET = 1024

/** Decodes at reduced size, fixes the phone's rotation, centre-crops, scales to 512 px and saves a JPEG (REQ-PRD-3 R10). */
class AndroidPhotoProcessor : PhotoProcessor {
    override suspend fun squareJpeg(bytes: ByteArray): PhotoResult =
        withContext(Dispatchers.Default) {
            runCatching { process(bytes) }.getOrElse { PhotoResult.Refused }
        }

    private fun process(bytes: ByteArray): PhotoResult {
        if (bytes.isEmpty() || bytes.size > PhotoSizing.MAX_INPUT_BYTES) return PhotoResult.Refused
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return PhotoResult.Refused
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= DECODE_TARGET && bounds.outHeight / (sample * 2) >= DECODE_TARGET) sample *= 2
        val decoded =
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return PhotoResult.Refused
        val upright = rotate(decoded, orientation(bytes))
        val crop = PhotoSizing.crop(upright.width, upright.height) ?: return PhotoResult.Refused
        val square = Bitmap.createBitmap(upright, crop.left, crop.top, crop.side, crop.side)
        val scaled = if (crop.outputSide < crop.side) Bitmap.createScaledBitmap(square, crop.outputSide, crop.outputSide, true) else square
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, PhotoSizing.JPEG_QUALITY, out)
        return PhotoResult.Ready(out.toByteArray())
    }

    private fun orientation(bytes: ByteArray): Int =
        runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun rotate(
        bitmap: Bitmap,
        exif: Int,
    ): Bitmap {
        val m = Matrix()
        when (exif) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }
}
