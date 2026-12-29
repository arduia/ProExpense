package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.feature.importexport.ImportZipReader.ZipRead
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExportImportZipRoundTripTest {
    private val tempDir = File(System.getProperty("java.io.tmpdir"), "export-test-${System.nanoTime()}")

    private val files =
        mapOf(
            "expenses.csv" to "id,money_cents\n\"r1\",\"5000\"",
            "plans.csv" to "id,name\n\"e1\",\"Trip\"",
        )

    @AfterTest
    fun cleanup() {
        tempDir.deleteRecursively()
    }

    @Test
    fun plainZip_roundTripsEveryFile() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip")

        val read = zip.inputStream().use { ImportZipReader.read(it) }

        assertEquals(ZipRead.Success(files), read)
    }

    @Test
    fun plainZip_roundTripsExpensesJson() {
        val jsonFiles = mapOf("expenses.json" to """[{"id":"r1"}]""")
        val zip = ExportFileWriter.writeZipTo(tempDir, jsonFiles, "export.zip")

        val read = zip.inputStream().use { ImportZipReader.read(it) }

        assertEquals(ZipRead.Success(jsonFiles), read)
    }

    @Test
    fun encryptedZip_roundTripsWithCorrectPassword() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip", password = "s3cret")

        val read = zip.inputStream().use { ImportZipReader.read(it, password = "s3cret") }

        assertEquals(ZipRead.Success(files), read)
    }

    @Test
    fun encryptedZip_missingOrWrongPassword_reportsNeedsPassword() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip", password = "s3cret")

        val withoutPassword = zip.inputStream().use { ImportZipReader.read(it) }
        val wrongPassword = zip.inputStream().use { ImportZipReader.read(it, password = "nope") }

        assertEquals(ZipRead.NeedsPassword, withoutPassword)
        assertEquals(ZipRead.NeedsPassword, wrongPassword)
    }

    // REQ-MORE-5 C17
    @Test
    fun zipWithLoansOnly_isRead() {
        val loans = mapOf("debts.csv" to "id\n\"d1\"")
        val zip = ExportFileWriter.writeZipTo(tempDir, loans, "export.zip")

        assertEquals(ZipRead.Success(loans), zip.inputStream().use { ImportZipReader.read(it) })
    }

    @Test
    fun zipOfSomethingElse_isNoBackup() {
        val zip = ExportFileWriter.writeZipTo(tempDir, mapOf("holiday.txt" to "sun"), "export.zip")

        assertEquals(ZipRead.NoBackup, zip.inputStream().use { ImportZipReader.read(it) })
    }

    // REQ-MORE-5 C16: with and without a password, every kind of file comes back.
    @Test
    fun everyKindOfFile_isReadBack() {
        val all = BackupEntries.GROUPED.associateWith { "id\n\"$it, \"\"ก\"\"\"" }
        listOf(null, "s3cret").forEach { password ->
            val zip = ExportFileWriter.writeZipTo(tempDir, all, "export.zip", password)
            assertEquals(ZipRead.Success(all), zip.inputStream().use { ImportZipReader.read(it, password) })
        }
    }

    // REQ-MORE-5: nothing readable is left beside a ZIP with a password.
    @Test
    fun export_leavesOnlyTheZip() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip", password = "s3cret")

        assertEquals(listOf(zip), tempDir.listFiles()?.toList())
    }

    @Test
    fun nonZipContent_reportsUnreadable() {
        val read = "just,a,csv".byteInputStream().use { ImportZipReader.read(it) }

        assertTrue(read == ZipRead.Unreadable || read == ZipRead.NoBackup)
    }

    // REQ-PRD-2 R1 (C1, C2): the backup says which format it is, and a newer one is refused.
    @Test
    fun export_writesFormatVersion2() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip")

        val names =
            net.lingala.zip4j
                .ZipFile(zip)
                .fileHeaders
                .map { it.fileName }

        assertTrue("format.json" in names)
        assertEquals("""{"version":3}""", ImportZipReader.formatJson())
    }

    @Test
    fun zipWithoutFormatFile_isReadAsVersion1() {
        val read = ExportFileWriter.writeZipTo(tempDir, files, "export.zip").inputStream().use { ImportZipReader.read(it) }
        assertEquals(ZipRead.Success(files), read)
        val old = File(tempDir, "old.zip")
        net.lingala.zip4j
            .ZipFile(old)
            .addFiles(files.map { (name, content) -> File(tempDir, name).apply { writeText(content) } })
        assertEquals(
            ZipRead.Success(files),
            old.inputStream().use {
                ImportZipReader.read(it)
            },
        )
    }

    @Test
    fun zipFromANewerVersion_isRefusedWithItsVersion() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files + ("format.json" to """{"version":4}"""), "export.zip")

        assertEquals(ZipRead.NewerVersion(4), zip.inputStream().use { ImportZipReader.read(it) })
    }

    @Test
    fun zipWithAnUnreadableFormatFile_isRefusedAsUnreadable() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files + ("format.json" to "not json"), "export.zip")

        assertEquals(ZipRead.Unreadable, zip.inputStream().use { ImportZipReader.read(it) })
    }
}
