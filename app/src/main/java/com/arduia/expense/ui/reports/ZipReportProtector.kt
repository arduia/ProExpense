package com.arduia.expense.ui.reports

import com.arduia.expense.feature.importexport.ExportFileWriter
import com.arduia.expense.feature.reports.ReportFile
import com.arduia.expense.feature.reports.ReportFileProtector
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** The same encrypted ZIP the app's own backup uses, around one report (REQ-REP-2 R17). */
class ZipReportProtector(
    private val worker: CoroutineDispatcher = Dispatchers.IO,
) : ReportFileProtector {
    override suspend fun protect(
        file: ReportFile,
        password: String,
    ): ReportFile =
        withContext(worker) {
            val open = File(file.path)
            val zip = File(open.parentFile, "${open.nameWithoutExtension}.zip")
            ExportFileWriter.zip(listOf(open), zip, password)
            // The readable file must not stay beside the protected one.
            if (!open.delete()) throw IOException("The open report could not be removed")
            ReportFile(zip.path, zip.name, ZIP)
        }

    private companion object {
        const val ZIP = "application/zip"
    }
}
