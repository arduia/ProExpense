package com.arduia.expense.storage

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * The database as it was before an update, still encrypted, kept for 30 days beside it (REQ-SYNC-3 R21): the
 * update is the one step that cannot be undone from inside the app.
 */
internal class DatabaseCopies(
    private val database: File,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val freeBytes: () -> Long = { database.usableSpace },
) {
    /** Throws when the phone has no room for the copy and for the update itself. */
    fun make(version: Int) {
        if (freeBytes() < database.length() * ROOM) throw IOException("Not enough space to update the database")
        val unfinished = File(database.path + UNFINISHED)
        try {
            database.copyTo(unfinished, overwrite = true)
            val copy = File("${database.path}$MARK$version")
            if (!unfinished.renameTo(copy)) throw IOException("The copy of the database could not be kept")
            copy.setLastModified(nowMillis())
        } finally {
            unfinished.delete()
        }
    }

    fun deleteOld() = copies().filter { nowMillis() - it.lastModified() > KEPT_MILLIS }.forEach { it.delete() }

    fun deleteAll() = copies().forEach { it.delete() }

    private fun copies(): List<File> =
        database.parentFile
            ?.listFiles { file -> file.name.startsWith(database.name + MARK) }
            .orEmpty()
            .toList()

    private companion object {
        const val MARK = ".before-update-from-"
        const val UNFINISHED = ".copying"
        const val ROOM = 3
        val KEPT_MILLIS = TimeUnit.DAYS.toMillis(30)
    }
}
