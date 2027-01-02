package com.arduia.expense.ui.connect

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.arduia.expense.data.ContactCardFormat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream

/** The contact file on its way out, and one that came in (REQ-PRD-5 R22, R31). */
interface ContactFiles {
    /** Makes the file ready to send; null when there is no room for it. */
    suspend fun write(
        name: String,
        bytes: ByteArray,
    ): File?

    /** Opens the phone's list of apps. [onChosen] runs once one was chosen, which does not mean it was sent. */
    fun send(
        file: File,
        onChosen: () -> Unit,
    )

    /** What the file is called. */
    suspend fun nameOf(uri: Uri): String?

    /** Null when it cannot be read or is no contact file by its size. */
    suspend fun read(uri: Uri): ByteArray?
}

const val CONTACT_MIME_TYPE = "application/vnd.proexpense.contact"
const val CONTACT_ENDING = ".proexpense"

/** The name as a file name: without what Android or a file system does not take. */
internal fun contactFileName(name: String): String =
    name
        .trim()
        .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "")
        .trim('.', ' ')
        .ifEmpty { "Contact" } + CONTACT_ENDING

/** Whose file this is, as far as its name tells; "Ken.proexpense", also when it was saved twice. */
internal fun nameInFileName(fileName: String?): String? =
    fileName
        ?.takeIf { CONTACT_ENDING in it }
        ?.substringBefore(CONTACT_ENDING)
        ?.replace(Regex("[ _-]?\\(?\\d+\\)?$"), "")
        ?.takeIf { it.isNotBlank() }

class AndroidContactFiles(
    private val context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ContactFiles {
    private var receiver: BroadcastReceiver? = null

    override suspend fun write(
        name: String,
        bytes: ByteArray,
    ): File? =
        withContext(io) {
            try {
                clear(context)
                folder(context).mkdirs()
                File(folder(context), contactFileName(name)).apply { writeBytes(bytes) }
            } catch (_: IOException) {
                null
            }
        }

    override fun send(
        file: File,
        onChosen: () -> Unit,
    ) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send =
            Intent(Intent.ACTION_SEND)
                .setType(CONTACT_MIME_TYPE)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, null, listenFor(onChosen).intentSender))
    }

    private fun listenFor(onChosen: () -> Unit): PendingIntent {
        val app = context.applicationContext
        receiver?.let(app::unregisterReceiver)
        val chosen =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    app.unregisterReceiver(this)
                    receiver = null
                    onChosen()
                }
            }
        receiver = chosen
        ContextCompat.registerReceiver(app, chosen, IntentFilter(CHOSEN), ContextCompat.RECEIVER_NOT_EXPORTED)
        // Android writes the chosen app into it, so it cannot be immutable; it can only reach this app.
        val changeable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT or changeable
        return PendingIntent.getBroadcast(app, 0, Intent(CHOSEN).setPackage(app.packageName), flags)
    }

    override suspend fun nameOf(uri: Uri): String? =
        reading {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }

    override suspend fun read(uri: Uri): ByteArray? =
        reading { context.contentResolver.openInputStream(uri)?.use { it.readAtMost(ContactCardFormat.MAX_BYTES) } }

    /** The other app answers, so anything can go wrong there. */
    private suspend fun <T> reading(block: () -> T?): T? =
        withContext(io) {
            try {
                block()
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }

    companion object {
        private const val CHOSEN = "com.arduia.expense.CONTACT_APP_CHOSEN"

        private fun folder(context: Context) = File(context.cacheDir, "contact")

        fun clear(context: Context) {
            folder(context).deleteRecursively()
        }

        /** Only what another app hands over; the app's own files are not opened for it. */
        fun isAcceptable(
            uri: Uri?,
            packageName: String,
        ): Boolean = uri?.scheme == ContentResolver.SCHEME_CONTENT && uri.authority != "$packageName.fileprovider"
    }
}

internal fun InputStream.readAtMost(limit: Int): ByteArray? {
    val buffer = ByteArray(limit + 1)
    var size = 0
    while (size <= limit) {
        val count = read(buffer, size, buffer.size - size)
        if (count < 0) return buffer.copyOf(size)
        size += count
    }
    return null
}
