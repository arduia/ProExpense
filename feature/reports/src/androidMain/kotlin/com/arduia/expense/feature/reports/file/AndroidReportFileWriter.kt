package com.arduia.expense.feature.reports.file

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import com.arduia.expense.feature.reports.CsvReport
import com.arduia.expense.feature.reports.DownloadContent
import com.arduia.expense.feature.reports.DownloadForm
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportFile
import com.arduia.expense.feature.reports.ReportFileName
import com.arduia.expense.feature.reports.ReportFileWriter
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.TextReport
import com.arduia.expense.feature.reports.reportCategoryKey
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.feature.reports.words.ReportDocumentWords
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.feature.reports.words.fileName
import com.arduia.expense.feature.reports.words.wordsIn
import com.arduia.expense.ui.design.AppLanguage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.OutputStream
import kotlin.math.ceil

/** Writes the four kinds of file into the app's private folder. */
class AndroidReportFileWriter(
    private val context: Context,
    private val folder: ReportFolder,
    private val categories: suspend () -> ReportCategoryLook,
    private val worker: CoroutineDispatcher = Dispatchers.IO,
) : ReportFileWriter {
    override suspend fun write(
        content: DownloadContent,
        form: DownloadForm,
    ): ReportFile {
        val report = content.report
        val language = AppLanguage.fromTag(form.options.language.orEmpty())
        val words = context.wordsIn(language, report.today, report.homeCurrency, categories())
        val name = form.name?.let(ReportFileName::clean)?.ifEmpty { null } ?: words.fileName(form.period)
        return withContext(worker) {
            val file = folder.new("$name.${form.options.format.ending}")
            var isDone = false
            try {
                file.outputStream().buffered().use { fill(it, content, form, words) }
                isDone = true
            } finally {
                if (!isDone) folder.discard(file)
            }
            ReportFile(file.path, file.name, form.options.format.mimeType)
        }
    }

    override fun discard(file: ReportFile) = folder.discard(file)

    private suspend fun fill(
        out: OutputStream,
        content: DownloadContent,
        form: DownloadForm,
        words: ReportWords,
    ) {
        val options = form.options
        if (options.format == ReportFormat.Csv) {
            val csv = CsvReport.write(content, options) { words.category(it.reportCategoryKey()) }
            out.write(csv.toByteArray())
            return
        }
        val document = ReportDocumentWords(words, content, options, form.period).document()
        val pages = { sheet: ReportSheet ->
            ReportPages(context, document, sheet, words.locale) { page, of ->
                words.text(R.string.reports_page_of, page.toString(), of.toString())
            }
        }
        when (options.format) {
            ReportFormat.Pdf -> pdf(pages(ReportSheet.of(options.paper)), out)
            ReportFormat.Picture -> picture(pages(ReportSheet.picture), out)
            else -> out.write(TextReport.write(document).toByteArray())
        }
    }

    private suspend fun pdf(
        pages: ReportPages,
        out: OutputStream,
    ) {
        val pdf = PdfDocument()
        try {
            repeat(pages.count) { page ->
                currentCoroutineContext().ensureActive()
                val info = PdfDocument.PageInfo.Builder(pages.width.toInt(), pages.height.toInt(), page + 1).create()
                val sheet = pdf.startPage(info)
                pages.draw(sheet.canvas, page)
                pdf.finishPage(sheet)
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    /** Drawn in strips, so the length of a report never decides how much memory it needs. */
    private suspend fun picture(
        pages: ReportPages,
        out: OutputStream,
    ) {
        val scale = (LONGEST_PICTURE / pages.height).coerceIn(1f, SHARPEST)
        val width = (pages.width * scale).toInt()
        val height = ceil(pages.height * scale).toInt()
        val png = PngFile(out, width, height)
        val strip = Bitmap.createBitmap(width, STRIP, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * STRIP)
        try {
            for (top in 0 until height step STRIP) {
                currentCoroutineContext().ensureActive()
                val canvas = Canvas(strip)
                canvas.translate(0f, -top.toFloat())
                canvas.scale(scale, scale)
                pages.draw(canvas, 0)
                strip.getPixels(pixels, 0, width, 0, 0, width, STRIP)
                png.write(pixels, minOf(STRIP, height - top))
            }
            png.finish()
        } finally {
            strip.recycle()
        }
    }

    private companion object {
        const val STRIP = 512
        const val SHARPEST = 3f

        /** Longer pictures than this get fewer pixels per point; viewers refuse very tall ones. */
        const val LONGEST_PICTURE = 24_000f
    }
}

private val ReportFormat.mimeType: String
    get() =
        when (this) {
            ReportFormat.Pdf -> "application/pdf"
            ReportFormat.Csv -> "text/csv"
            ReportFormat.Picture -> "image/png"
            ReportFormat.Text -> "text/plain"
        }
