package com.arduia.expense.feature.loan.photo

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.PhotoSizing
import com.arduia.expense.shared.CropSquare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val BUFFER_BYTES = 64 * 1024

/** The picked photo as a small square JPEG, under the limits every picture follows (REQ-PRD-3 R10, REQ-MORE-3 R7). */
suspend fun PhotoProcessor.readPickedPhoto(
    context: Context,
    uri: Uri,
): PhotoResult =
    withContext(Dispatchers.IO) { readCapped(context, uri) }
        ?.let { squareJpeg(it) }
        ?: PhotoResult.Refused

/** A photo as it was picked, with the part to keep still to be chosen (REQ-MORE-3 R7). */
class PickedPhoto(
    val preview: ImageBitmap,
    val cut: suspend (CropSquare) -> PhotoResult,
)

/** Null when the photo cannot be read or is over the limit. */
suspend fun AndroidPhotoProcessor.openPickedPhoto(
    context: Context,
    uri: Uri,
): PickedPhoto? {
    val bytes = withContext(Dispatchers.IO) { readCapped(context, uri) } ?: return null
    return preview(bytes)?.let { PickedPhoto(it.asImageBitmap()) { square -> squareJpeg(bytes, square) } }
}

private fun readCapped(
    context: Context,
    uri: Uri,
): ByteArray? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_BYTES)
            var total = 0L
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > PhotoSizing.MAX_INPUT_BYTES) return@use null
                out.write(buffer, 0, n)
            }
            out.toByteArray()
        }
    }.getOrNull()
