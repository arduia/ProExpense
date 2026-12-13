package com.arduia.expense.feature.logging.capture.android

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

/** Reads a receipt photo's text with the downloaded Tesseract data, on the phone (R2, R8). */
class TesseractReceiptReader(
    private val dataDir: File,
) {
    fun read(photo: File): String {
        val bitmap = decode(photo) ?: return ""
        val api = TessBaseAPI()
        return try {
            if (!api.init(dataDir.absolutePath, "eng")) return ""
            api.setImage(bitmap)
            api.utF8Text.orEmpty()
        } finally {
            api.recycle()
            bitmap.recycle()
        }
    }

    private fun decode(photo: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(photo.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE_PX) sample *= 2
        val bitmap =
            BitmapFactory.decodeFile(
                photo.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        val degrees =
            when (
                ExifInterface(photo.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> QUARTER
                ExifInterface.ORIENTATION_ROTATE_180 -> HALF
                ExifInterface.ORIENTATION_ROTATE_270 -> THREE_QUARTERS
                else -> 0f
            }
        return if (bitmap == null || degrees == 0f) {
            bitmap
        } else {
            Bitmap
                .createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
                .also { if (it != bitmap) bitmap.recycle() }
        }
    }

    private companion object {
        const val MAX_SIDE_PX = 2_400
        const val QUARTER = 90f
        const val HALF = 180f
        const val THREE_QUARTERS = 270f
    }
}
