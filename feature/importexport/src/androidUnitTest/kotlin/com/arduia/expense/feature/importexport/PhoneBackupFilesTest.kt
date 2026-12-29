package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupEntries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import java.io.File
import java.io.IOException
import java.util.Date
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** REQ-MORE-5 R6: only a file that opens and is the same at its place is a backup. */
class PhoneBackupFilesTest {
    private val folder = File(System.getProperty("java.io.tmpdir"), "backup-test-${System.nanoTime()}")
    private val entries = mapOf(BackupEntries.EXPENSES to "id\n\"r1\"", BackupEntries.SETTINGS to "id,value\n")
    private val places =
        object : ChosenPlaces {
            var kept: ByteArray? = null
            var change: (ByteArray) -> ByteArray = { it }
            var isFull = false

            override fun write(
                file: File,
                place: String,
            ): Boolean {
                if (!isFull) kept = change(file.readBytes())
                return !isFull
            }

            override fun open(place: String) = kept?.inputStream() ?: throw IOException("gone")

            override fun remove(place: String) {
                kept = null
            }
        }
    private val files = PhoneBackupFiles(folder, places, Dispatchers.Unconfined) { Date(1_798_416_000_000L) }

    @AfterTest
    fun cleanup() {
        folder.deleteRecursively()
    }

    @Test
    fun theSavedFile_opensWithItsPassword_andHoldsEverything() =
        runTest {
            val file = assertNotNull(files.make(entries, "secret", "v1"))
            assertEquals("proexpense-2026-12-28.zip", file.name)
            assertTrue(file.hasPassword)
            assertTrue(files.save(file, "place"))
            val read = ImportZipReader.read(assertNotNull(places.kept).inputStream(), "secret")
            assertEquals(ImportZipReader.ZipRead.Success(entries), read)
            files.discard(file)
            assertTrue(folder.listFiles().orEmpty().isEmpty())
        }

    // C5
    @Test
    fun aFileThatDiffersOrHasNoRoom_isNotSaved_andNotLeftThere() =
        runTest {
            val file = assertNotNull(files.make(entries, "", "v1"))
            assertFalse(file.hasPassword)
            places.change = { it.copyOf(it.size - 1) }
            assertFalse(files.save(file, "place"))
            assertEquals(null, places.kept)
            places.isFull = true
            assertFalse(files.save(file, "place"))
            places.isFull = false
            places.change = { it }
            assertTrue(files.save(file, "place"))
        }

    @Test
    fun whatCannotBeReadBackWhole_isNoBackup() =
        runTest {
            assertEquals(null, files.make(entries + ("unknown.csv" to "x"), "", "v1"))
            assertTrue(folder.listFiles().orEmpty().isEmpty())
        }
}
