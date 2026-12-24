package com.arduia.expense.ui.reports

import com.arduia.expense.feature.reports.ReportFile
import com.arduia.expense.feature.reports.file.ReportFolder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** REQ-REP-2 R17, C17: a password makes one encrypted ZIP and leaves no open copy; opening it again: ExportImportZipRoundTripTest. */
class ZipReportProtectorTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private fun file(text: String): ReportFile {
        val file = ReportFolder(temporary.root).new("May 2026 report.pdf")
        file.writeText(text)
        return ReportFile(file.path, file.name, "application/pdf")
    }

    @Test
    fun protect_leavesOnlyAnEncryptedZip() {
        val open = file("the pages of May")
        val zip = runBlocking { ZipReportProtector().protect(open, "secret") }
        assertEquals("May 2026 report.zip", zip.name)
        assertEquals("application/zip", zip.mimeType)
        assertFalse(File(open.path).exists())
        val content = File(zip.path).readText(Charsets.ISO_8859_1)
        assertTrue("May 2026 report.pdf" in content)
        assertFalse("the pages of May" in content)
    }

    @Test
    fun clearing_happensOnce_andKeepsAPendingSave() {
        val folder = ReportFolder(temporary.root)
        val old = file("old")
        val pending = file("pending")
        folder.clearOnce(keep = pending)
        assertFalse(File(old.path).exists())
        assertTrue(File(pending.path).exists())
        val sent = file("sent")
        folder.clearOnce(keep = null)
        assertTrue("a file sent since the start may still be read", File(sent.path).exists())
    }
}
