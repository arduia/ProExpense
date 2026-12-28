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
    /**
     * Makes no copy when the phone has no room for it beside the update itself: a full phone must not keep the
     * user out, and an update that fails is undone as a whole anyway.
     */
    fun make(version: Int) {
        if (freeBytes() < database.length() * ROOM) return
        val unfinished = File(database.path + UNFINISHED)
        try {
            database.copyTo(unfinished, overwrite = true)
            val copy = File("${database.path}$MARK$version")
            if (unfinished.renameTo(copy)) copy.setLastModified(nowMillis())
        } catch (_: IOException) {
            // The phone filled up meanwhile.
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
