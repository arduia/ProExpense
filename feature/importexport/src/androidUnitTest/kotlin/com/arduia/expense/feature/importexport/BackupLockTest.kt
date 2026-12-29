package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.feature.importexport.ImportZipReader.ZipRead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** REQ-IE-2 R11, R18 with real files. */
class BackupLockTest {
    private val folder = File(System.getProperty("java.io.tmpdir"), "lock-test-${System.nanoTime()}")
    private val files = BackupEntries.GROUPED.associateWith { "id\n\"$it, ก\"" }

    @AfterTest
    fun cleanup() {
        folder.deleteRecursively()
    }

    private fun locked(
        password: String = "",
        content: Map<String, String> = files,
    ) = ExportFileWriter.writeZipTo(folder, content, "backup.zip", password, isLocked = true)

    private fun File.read(
        password: String = "",
        maxUnpacked: Long = Long.MAX_VALUE,
    ) = inputStream().use { ImportZipReader.read(it, password, maxUnpacked) }

    // C2
    @Test
    fun theApp_opensItWithoutAQuestion() {
        assertEquals(ZipRead.Success(files), locked().read())
    }

    @Test
    fun withAPassword_onlyTheRightOneOpensIt() {
        val zip = locked("s3cret")
        assertEquals(ZipRead.NeedsPassword, zip.read())
        assertEquals(ZipRead.NeedsPassword, zip.read("nope"))
        assertEquals(ZipRead.Success(files), zip.read("s3cret"))
    }

    // C9
    @Test
    fun anotherZipApp_readsNoContent_alsoWithTheRightPassword() {
        listOf("", "s3cret").forEach { password ->
            val zip = locked(password)
            listOf(null, password, "s3cret").forEach { tried ->
                val other = ZipFile(zip, tried?.toCharArray())
                (files.keys + ImportZipReader.FORMAT_ENTRY).forEach { name ->
                    assertFailsWith<ZipException>("$name with $tried") {
                        other.getInputStream(other.getFileHeader(name)).use { it.readBytes() }
                    }
                }
            }
            assertTrue(files.values.none { it in zip.readText(Charsets.ISO_8859_1) })
        }
    }

    @Test
    fun everyBackup_hasALockOfItsOwn_andTheSameKeyForever() {
        assertNotEquals(BackupLock.new(), BackupLock.new())
        // Fixed: another value here means that no backup made before can be opened.
        val lock = """{"lock":1,"salt":"00ff"}"""
        assertEquals("1978d21d82c78513588fee1c0afee87e52dfc967677f161f690d74ab4d2eae1d", BackupLock.keyOf(lock, "s3cret"))
        assertEquals("""{"version":4}""", ImportZipReader.formatJson(isLocked = true))
    }

    @Test
    fun aLockOfANewerApp_isRefusedAsSuch() {
        folder.mkdirs()
        val zip = File(folder, "newer.zip")
        val lock = File(folder, BackupLock.ENTRY).apply { writeText("""{"lock":2,"salt":"00"}""") }
        ZipFile(zip).addFile(lock)
        assertIs<ZipRead.NewerVersion>(zip.read())
    }

    // C19: damaged or cut off
    @Test
    fun aDamagedBackup_isUnreadable() {
        val whole = locked().readBytes()
        val cut = File(folder, "cut.zip").apply { writeBytes(whole.copyOf(whole.size / 2)) }
        assertEquals(ZipRead.Unreadable, cut.read())
    }

    // R18: also when what fills the memory is a file this app does not know.
    @Test
    fun whatUnpacksToTooMuch_isUnreadable() {
        val big = "x".repeat(100_000)
        listOf(BackupEntries.EXPENSES, "other.txt").forEach { name ->
            val zip = ExportFileWriter.writeZipTo(folder, files + (name to big), "big.zip")
            assertEquals(ZipRead.Unreadable, zip.read(maxUnpacked = 99_999))
            assertIs<ZipRead.Success>(zip.read(maxUnpacked = 200_000))
        }
    }

    @Test
    fun aPlaceThatCannotBeOpened_isUnreadable() =
        runTest {
            suspend fun read(open: () -> InputStream?): BackupRead {
                val places =
                    object : ChosenPlaces {
                        override fun write(
                            file: File,
                            place: String,
                        ) = false

                        override fun open(place: String) = open()

                        override fun remove(place: String) = Unit
                    }
                return PhoneBackupReader(places, Dispatchers.Unconfined).read(BackupSource.ChosenFile("a.csv", "x"), "")
            }
            assertEquals(BackupRead.Unreadable, read { null })
            assertEquals(BackupRead.Unreadable, read { throw IOException("gone") })
            assertEquals(BackupRead.Unreadable, read { throw SecurityException("no") })
            assertEquals(BackupRead.Unreadable, read { "id,money_cents\n\"r1\",\"5000\"".byteInputStream() })
            assertEquals(BackupRead.Opened(files), read { locked().inputStream() })
        }
}
