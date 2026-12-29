package com.arduia.expense.ui.platform

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContract
import java.io.File
import java.io.IOException

/** What Android's save window offers to write. */
data class NewDocument(
    val name: String,
    val mimeType: String,
)

/** Android's own window for choosing a place, with the name filled in. Null when it was closed without one. */
object SaveWindow : ActivityResultContract<NewDocument, Uri?>() {
    override fun createIntent(
        context: Context,
        input: NewDocument,
    ): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.mimeType)
            .putExtra(Intent.EXTRA_TITLE, input.name)

    override fun parseResult(
        resultCode: Int,
        intent: Intent?,
    ): Uri? = intent?.data
}

/** False when it was not written completely; what was begun is then removed again, where the place allows it. */
fun ContentResolver.copyTo(
    file: File,
    place: Uri,
): Boolean =
    try {
        val out = openOutputStream(place, "wt") ?: throw IOException("No place to write to")
        out.use { to -> file.inputStream().use { it.copyTo(to) } }
        true
    } catch (_: IOException) {
        removeHalf(place)
        false
    } catch (_: SecurityException) {
        false
    }

/** A half-written file would look like a real one; not every place lets the app remove it. */
fun ContentResolver.removeHalf(place: Uri) {
    runCatching { DocumentsContract.deleteDocument(this, place) }
}
