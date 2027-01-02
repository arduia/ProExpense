package com.arduia.expense.feature.importexport

import android.content.Context
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Writes a backup (filename -> CSV content) as one ZIP file in the cache dir (US-IE-1): it is only there until it
 * is shared or saved. The CSVs are never on the disk by themselves, where they would be readable even
 * when the ZIP has a password (REQ-MORE-5). A non-blank password produces an AES-encrypted ZIP.
 */
object ExportFileWriter {
    private const val EXPORT_DIR_NAME = "exports"

    /**
     * Files of an earlier export; earlier versions of the app also left readable CSVs here. A backup may still be
     * waiting for Android's save window when the app was closed behind it, so that one goes after a day.
     */
    fun deleteLeftovers(context: Context) {
        exportDir(context).deleteRecursively()
        val yesterday = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        backupDir(context).walkBottomUp().filter { it.isFile && it.lastModified() < yesterday }.forEach { it.delete() }
    }

    /** For Start over (REQ-MORE-5 R12). */
    fun deleteAll(context: Context) {
        exportDir(context).deleteRecursively()
        backupDir(context).deleteRecursively()
    }

    internal fun backupDir(context: Context) = File(context.cacheDir, "backup")

    private fun exportDir(context: Context) = File(context.cacheDir, EXPORT_DIR_NAME)

    internal fun writeZipTo(
        exportDir: File,
        files: Map<String, String>,
        zipFileName: String,
        password: String? = null,
        isLocked: Boolean = false,
    ): File {
        exportDir.mkdirs()
        exportDir.listFiles()?.forEach { it.delete() }
        val zipFile = File(exportDir, zipFileName)
        val lock = if (isLocked) BackupLock.new() else null
        val key = if (lock == null) password else BackupLock.keyOf(lock, password)
        zipOf(zipFile, key).use { zip ->
            // First, because the reader needs it for everything after it.
            lock?.let { zip.add(BackupLock.ENTRY, it, password = null) }
            val entries = mapOf(ImportZipReader.FORMAT_ENTRY to ImportZipReader.formatJson(isLocked, files)) + files
            entries.forEach { (name, content) -> zip.add(name, content, key) }
        }
        return zipFile
    }

    private fun ZipFile.add(
        name: String,
        content: String,
        password: String?,
    ) = addStream(content.byteInputStream(), zipParameters(password).apply { fileNameInZip = name })

    /** Puts [files] into one [zipFile], AES-encrypted when there is a password; the files themselves stay. */
    fun zip(
        files: List<File>,
        zipFile: File,
        password: String?,
    ) {
        if (zipFile.exists()) zipFile.delete()
        zipOf(zipFile, password).use { it.addFiles(files, zipParameters(password)) }
    }

    private fun zipOf(
        file: File,
        password: String?,
    ) = if (password.isNullOrBlank()) ZipFile(file) else ZipFile(file, password.toCharArray())

    private fun zipParameters(password: String?) =
        ZipParameters().apply {
            if (!password.isNullOrBlank()) {
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.AES
            }
        }
}
