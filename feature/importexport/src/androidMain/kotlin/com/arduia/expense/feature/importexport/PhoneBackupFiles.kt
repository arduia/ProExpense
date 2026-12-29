package com.arduia.expense.feature.importexport

import android.content.ContentResolver
import android.net.Uri
import com.arduia.expense.ui.platform.copyTo
import com.arduia.expense.ui.platform.removeHalf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Of its own, so that this backup and the one Clear data makes never remove each other. */
private const val LOCKED = "locked"

/** The place the user chose, so that tests can have one that is full or changes what it gets. */
internal interface ChosenPlaces {
    fun write(
        file: File,
        place: String,
    ): Boolean

    fun open(place: String): InputStream?

    fun remove(place: String)
}

internal class DocumentPlaces(
    private val resolver: ContentResolver,
) : ChosenPlaces {
    override fun write(
        file: File,
        place: String,
    ) = resolver.copyTo(file, Uri.parse(place))

    override fun open(place: String) = resolver.openInputStream(Uri.parse(place))

    override fun remove(place: String) = resolver.removeHalf(Uri.parse(place))
}

/**
 * The ZIP is opened again with its password before it leaves the app, and at its place its checksum has to be the
 * same. So the password is not needed after Android's save window, and never kept (REQ-MORE-5 R6, R8).
 */
internal class PhoneBackupFiles(
    private val folder: File,
    private val places: ChosenPlaces,
    private val worker: CoroutineDispatcher = Dispatchers.IO,
    private val today: () -> Date = ::Date,
) : BackupFiles {
    override suspend fun make(
        files: Map<String, String>,
        password: String,
        version: String,
        isLocked: Boolean,
    ): BackupFile? =
        withContext(worker) {
            try {
                val name = "proexpense-${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(today())}.zip"
                val own = if (isLocked) File(folder, LOCKED) else folder
                val zip = ExportFileWriter.writeZipTo(own, files, name, password, isLocked)
                val read = zip.inputStream().use { ImportZipReader.read(it, password) }
                if ((read as? ImportZipReader.ZipRead.Success)?.files == files) {
                    BackupFile(zip.path, name, zip.inputStream().checksum(), password.isNotBlank(), version)
                } else {
                    zip.delete()
                    null
                }
            } catch (_: IOException) {
                null
            }
        }

    override suspend fun save(
        file: BackupFile,
        place: String,
    ): Boolean =
        withContext(worker) {
            val isSame = places.write(File(file.path), place) && checksumAt(place) == file.checksum
            if (!isSame) places.remove(place)
            isSame
        }

    private fun checksumAt(place: String): String? =
        try {
            places.open(place)?.checksum()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }

    override suspend fun read(file: BackupFile): ByteArray? =
        withContext(worker) {
            try {
                File(file.path).readBytes().takeIf { it.inputStream().checksum() == file.checksum }
            } catch (_: IOException) {
                null
            }
        }

    override fun discard(file: BackupFile) {
        File(file.path).delete()
    }
}

private fun InputStream.checksum(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    DigestInputStream(this, digest).use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (input.read(buffer) >= 0) Unit
    }
    return digest.digest().toHex()
}
