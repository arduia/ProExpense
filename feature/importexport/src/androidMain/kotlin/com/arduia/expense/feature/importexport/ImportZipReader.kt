package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupEntries
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.io.inputstream.ZipInputStream
import java.io.IOException
import java.io.InputStream

/** Reads an exported ZIP back, every file of it (REQ-MORE-5 R18), with or without expenses. */
object ImportZipReader {
    sealed interface ZipRead {
        data class Success(
            /** By file name ([BackupEntries]). */
            val files: Map<String, String>,
        ) : ZipRead

        data class NewerVersion(
            val version: Int,
        ) : ZipRead

        object NeedsPassword : ZipRead

        object NoBackup : ZipRead

        object Unreadable : ZipRead
    }

    const val FORMAT_ENTRY = "format.json"

    /** The backup format this app writes; a missing [FORMAT_ENTRY] means version 1, an unreadable one is refused. */
    const val FORMAT_VERSION = 3

    fun formatJson(): String = "{\"version\":$FORMAT_VERSION}"

    private val VERSION_FIELD = Regex("\"version\"\\s*:\\s*(\\d+)")

    fun read(
        inputStream: InputStream,
        password: String? = null,
    ): ZipRead =
        try {
            ZipInputStream(inputStream, password?.takeIf { it.isNotBlank() }?.toCharArray()).use { toRead(filesIn(it)) }
        } catch (e: ZipException) {
            // Missing password surfaces as a generic ZipException, not Type.WRONG_PASSWORD
            val passwordProblem =
                e.type == ZipException.Type.WRONG_PASSWORD ||
                    e.message?.contains("password", ignoreCase = true) == true
            if (passwordProblem) ZipRead.NeedsPassword else ZipRead.Unreadable
        } catch (e: IOException) {
            ZipRead.Unreadable
        }

    private fun filesIn(zip: ZipInputStream): Map<String, String> =
        generateSequence { zip.nextEntry }
            .map { it.fileName.substringAfterLast('/') }
            .filter { it == FORMAT_ENTRY || it in BackupEntries.ALL }
            .associateWith { zip.readBytes().toString(Charsets.UTF_8) }

    private fun toRead(files: Map<String, String>): ZipRead {
        val format = files[FORMAT_ENTRY]
        val version =
            if (format == null) {
                1
            } else {
                VERSION_FIELD
                    .find(format)
                    ?.groupValues
                    ?.get(1)
                    ?.toIntOrNull()
            }
        val entries = files - FORMAT_ENTRY
        return when {
            version == null -> ZipRead.Unreadable
            version > FORMAT_VERSION -> ZipRead.NewerVersion(version)
            entries.isEmpty() -> ZipRead.NoBackup
            else -> ZipRead.Success(entries)
        }
    }
}
