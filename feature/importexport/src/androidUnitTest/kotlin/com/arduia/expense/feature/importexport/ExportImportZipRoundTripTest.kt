package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ExportFormat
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
            "events.csv" to "id,name\n\"e1\",\"Trip\"",
        )

    @AfterTest
    fun cleanup() {
        tempDir.deleteRecursively()
    }

    @Test
    fun plainZip_roundTripsExpensesCsv() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip")

        val read = zip.inputStream().use { ImportZipReader.readExpensesCsv(it) }

        assertEquals(ZipRead.Success(files.getValue("expenses.csv"), ExportFormat.CSV), read)
    }

    @Test
    fun plainZip_roundTripsExpensesJson() {
        val jsonFiles = mapOf("expenses.json" to """[{"id":"r1"}]""")
        val zip = ExportFileWriter.writeZipTo(tempDir, jsonFiles, "export.zip")

        val read = zip.inputStream().use { ImportZipReader.readExpensesCsv(it) }

        assertEquals(ZipRead.Success(jsonFiles.getValue("expenses.json"), ExportFormat.JSON), read)
    }

    @Test
    fun encryptedZip_roundTripsWithCorrectPassword() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip", password = "s3cret")

        val read = zip.inputStream().use { ImportZipReader.readExpensesCsv(it, password = "s3cret") }

        assertEquals(ZipRead.Success(files.getValue("expenses.csv"), ExportFormat.CSV), read)
    }

    @Test
    fun encryptedZip_missingOrWrongPassword_reportsNeedsPassword() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip", password = "s3cret")

        val withoutPassword = zip.inputStream().use { ImportZipReader.readExpensesCsv(it) }
        val wrongPassword = zip.inputStream().use { ImportZipReader.readExpensesCsv(it, password = "nope") }

        assertEquals(ZipRead.NeedsPassword, withoutPassword)
        assertEquals(ZipRead.NeedsPassword, wrongPassword)
    }

    @Test
    fun zipWithoutExpensesCsv_reportsNoExpensesCsv() {
        val zip = ExportFileWriter.writeZipTo(tempDir, mapOf("events.csv" to "id\n\"e1\""), "export.zip")

        val read = zip.inputStream().use { ImportZipReader.readExpensesCsv(it) }

        assertEquals(ZipRead.NoExpensesCsv, read)
    }

    @Test
    fun nonZipContent_reportsUnreadable() {
        val read = "just,a,csv".byteInputStream().use { ImportZipReader.readExpensesCsv(it) }

        assertTrue(read == ZipRead.Unreadable || read == ZipRead.NoExpensesCsv)
    }

    // US-IE-2 / REQ-PRD-1 R23: a backup restores people data (loans, splits, settlements, aliases).
    @Test
    fun zip_carriesPeopleFilesAlongsideTheExpenses() {
        val withPeople =
            files +
                mapOf(
                    "debts.csv" to "id\n\"d1\"",
                    "shared_costs.csv" to "id\n\"s1\"",
                    "settlements.csv" to "id\n\"t1\"",
                    "person_aliases.csv" to "key_a\n\"sam\"",
                )
        val zip = ExportFileWriter.writeZipTo(tempDir, withPeople, "export.zip")

        val read = zip.inputStream().use { ImportZipReader.readExpensesCsv(it) } as ZipRead.Success

        assertEquals(withPeople.getValue("expenses.csv"), read.content)
        assertEquals(setOf("debts.csv", "shared_costs.csv", "settlements.csv", "person_aliases.csv"), read.peopleFiles.keys)
        assertEquals(withPeople.getValue("settlements.csv"), read.peopleFiles.getValue("settlements.csv"))
    }

    @Test
    fun zip_withoutPeopleFilesHasNone() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files, "export.zip")

        val read = zip.inputStream().use { ImportZipReader.readExpensesCsv(it) } as ZipRead.Success

        assertTrue(read.peopleFiles.isEmpty())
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
        assertEquals("""{"version":2}""", ImportZipReader.formatJson())
    }

    @Test
    fun zipWithoutFormatFile_isReadAsVersion1() {
        val read = ExportFileWriter.writeZipTo(tempDir, files, "export.zip").inputStream().use { ImportZipReader.readExpensesCsv(it) }
        assertEquals(ZipRead.Success(files.getValue("expenses.csv"), ExportFormat.CSV), read)
        val old = java.io.File(tempDir, "old.zip")
        net.lingala.zip4j
            .ZipFile(old)
            .addFile(java.io.File(tempDir, "expenses.csv"))
        assertEquals(
            ZipRead.Success(files.getValue("expenses.csv"), ExportFormat.CSV),
            old.inputStream().use {
                ImportZipReader.readExpensesCsv(it)
            },
        )
    }

    @Test
    fun zipFromANewerVersion_isRefusedWithItsVersion() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files + ("format.json" to """{"version":3}"""), "export.zip")

        assertEquals(ZipRead.NewerVersion(3), zip.inputStream().use { ImportZipReader.readExpensesCsv(it) })
    }

    @Test
    fun zipWithAnUnreadableFormatFile_isRefusedAsUnreadable() {
        val zip = ExportFileWriter.writeZipTo(tempDir, files + ("format.json" to "not json"), "export.zip")

        assertEquals(ZipRead.Unreadable, zip.inputStream().use { ImportZipReader.readExpensesCsv(it) })
    }
}
