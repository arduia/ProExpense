package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupEntries
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.io.inputstream.ZipInputStream
import java.io.ByteArrayOutputStream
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

    private val KNOWN = setOf(BackupLock.ENTRY, FORMAT_ENTRY, BackupEntries.ACCOUNT)

    /** The newest backup format this app knows; a missing [FORMAT_ENTRY] means 1, an unreadable one is refused. */
    const val FORMAT_VERSION = 5

    /** Earlier apps can open a backup that holds nothing they do not know. */
    private const val LOCKED_VERSION = 4
    private const val UNLOCKED_VERSION = 3

    /** Far more than any backup; a file made to fill the memory ends here. */
    private const val MAX_UNPACKED = 200L * 1024 * 1024

    fun formatJson(
        isLocked: Boolean = false,
        files: Map<String, String> = emptyMap(),
    ): String {
        val version =
            when {
                BackupEntries.needNewApp(files) -> FORMAT_VERSION
                isLocked -> LOCKED_VERSION
                else -> UNLOCKED_VERSION
            }
        return "{\"version\":$version}"
    }

    private val VERSION_FIELD = Regex("\"version\"\\s*:\\s*(\\d+)")

    fun read(
        inputStream: InputStream,
        password: String? = null,
        maxUnpacked: Long = MAX_UNPACKED,
    ): ZipRead =
        try {
            ZipInputStream(inputStream, password?.takeIf { it.isNotBlank() }?.toCharArray()).use {
                toRead(filesIn(it, password, maxUnpacked))
            }
        } catch (e: ZipException) {
            // Missing password surfaces as a generic ZipException, not Type.WRONG_PASSWORD
            val passwordProblem =
                e.type == ZipException.Type.WRONG_PASSWORD ||
                    e.message?.contains("password", ignoreCase = true) == true
            if (passwordProblem) ZipRead.NeedsPassword else ZipRead.Unreadable
        } catch (e: IOException) {
            ZipRead.Unreadable
        }

    private fun filesIn(
        zip: ZipInputStream,
        password: String?,
        maxUnpacked: Long,
    ): Map<String, String> {
        val files = mutableMapOf<String, String>()
        var left = maxUnpacked
        var entry = zip.nextEntry
        while (entry != null) {
            val name = entry.fileName.substringAfterLast('/')
            // Unpacked in any case, so that one of another name cannot be endless either.
            val content = zip.readAtMost(left)
            left -= content.size
            if (name in KNOWN || name in BackupEntries.GROUPED) {
                files[name] = content.toString(Charsets.UTF_8)
            }
            if (name == BackupLock.ENTRY) {
                val lock = files.getValue(name)
                if (!BackupLock.isKnown(lock)) return files
                zip.setPassword(BackupLock.keyOf(lock, password).toCharArray())
            }
            entry = zip.nextEntry
        }
        return files
    }

    private fun InputStream.readAtMost(max: Long): ByteArray {
        val content = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var read = read(buffer)
        while (read >= 0) {
            if (content.size() + read > max) throw IOException("Larger than any backup")
            content.write(buffer, 0, read)
            read = read(buffer)
        }
        return content.toByteArray()
    }

    private fun toRead(read: Map<String, String>): ZipRead {
        read[BackupLock.ENTRY]?.takeUnless(BackupLock::isKnown)?.let { return ZipRead.NewerVersion(FORMAT_VERSION + 1) }
        val files = read - BackupLock.ENTRY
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
