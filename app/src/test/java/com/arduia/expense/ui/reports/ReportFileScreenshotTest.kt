package com.arduia.expense.ui.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.feature.reports.DownloadForm
import com.arduia.expense.feature.reports.ReportFile
import com.arduia.expense.feature.reports.ReportFilePart
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPaper
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.feature.reports.file.AndroidReportFileWriter
import com.arduia.expense.feature.reports.file.ReportFolder
import com.arduia.expense.feature.reports.file.ReportPages
import com.arduia.expense.feature.reports.file.ReportSheet
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.feature.reports.words.ReportDocumentWords
import com.arduia.expense.feature.reports.words.wordsIn
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.AppLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** What a file looks like and says, drawn from the sample month (REQ-REP-2 C16–C22, C25). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ScreenshotTests::class)
class ReportFileScreenshotTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun pages(
        options: ReportOptions = ReportOptions(),
        sheet: ReportSheet = ReportSheet.of(options.paper),
        sources: ReportSources = ReportSample.sources,
    ): ReportPages {
        val state = ReportSample.download(options, sources = sources)
        val language = AppLanguage.fromTag(options.language ?: "en")
        val words = context.wordsIn(language, ReportSample.Today, state.content.report.homeCurrency, ReportCategoryLook())
        val document = ReportDocumentWords(words, state.content, options, state.form.period).document()
        return ReportPages(context, document, sheet, words.locale) { page, of -> "$page of $of" }
    }

    private fun ReportPages.bitmap(page: Int): Bitmap {
        val bitmap = Bitmap.createBitmap((width * 2).toInt(), (height * 2).toInt(), Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap).apply { scale(2f, 2f) }, page)
        return bitmap
    }

    @Test
    fun pdf_firstPage() = pages().bitmap(0).captureRoboImageWithTolerance()

    @Test
    fun pdf_entriesPage() = pages().bitmap(1).captureRoboImageWithTolerance()

    @Test
    fun pdf_lastPage_letter() = pages(ReportOptions(paper = ReportPaper.Letter)).run { bitmap(count - 1) }.captureRoboImageWithTolerance()

    @Test
    fun pdf_thai() = pages(ReportOptions(language = "th")).bitmap(0).captureRoboImageWithTolerance()

    @Test
    fun pdf_myanmar_largeAmounts() =
        pages(ReportOptions(language = "my"), sources = ReportSample.large).bitmap(0).captureRoboImageWithTolerance()

    @Test
    fun pdf_withoutNamesAndNotes() =
        pages(ReportOptions(parts = ReportFilePart.entries.toSet(), hidesNames = true, hidesNotes = true))
            .bitmap(0)
            .captureRoboImageWithTolerance()

    // C36
    @Test
    fun firstPageAndPicture_areSignedInTheirCorner_andFaintly() {
        /** The darkest pixel of the corner above every word; 1 is white. */
        fun Bitmap.corner(): Double {
            val pixels = IntArray(CORNER_WIDTH * CORNER_HEIGHT)
            getPixels(pixels, 0, CORNER_WIDTH, width - CORNER_WIDTH, 0, CORNER_WIDTH, CORNER_HEIGHT)
            return pixels.minOf { ColorUtils.calculateLuminance(it) }
        }

        fun Bitmap.leftOfTheQuarter(): Double =
            (0 until CORNER_HEIGHT).minOf { ColorUtils.calculateLuminance(getPixel(width - height / 2 - 4, it)) }
        ReportPaper.entries.forEach { paper ->
            val pages = pages(ReportOptions(paper = paper))
            val signed = pages.bitmap(0).corner()
            assertTrue("$paper: $signed", signed in 0.8..0.99)
            assertEquals("as wide as half the height of the page", 1.0, pages.bitmap(0).leftOfTheQuarter(), 0.001)
            (1 until pages.count).forEach { page ->
                assertEquals("$paper, page ${page + 1}", 1.0, pages.bitmap(page).corner(), 0.001)
            }
        }
        val picture = pages(sheet = ReportSheet.picture).bitmap(0)
        assertTrue(picture.corner() in 0.8..0.99)
        val belowTheQuarter = picture.width + 8 until picture.width * 2
        val margin = belowTheQuarter.minOf { ColorUtils.calculateLuminance(picture.getPixel(picture.width - 8, it)) }
        assertEquals("as large as the picture is wide", 1.0, margin, 0.001)
    }

    private fun write(options: ReportOptions): ReportFile {
        val writer = AndroidReportFileWriter(context, ReportFolder(temporary.root), { ReportCategoryLook() })
        val state = ReportSample.download(options)
        return runBlocking { writer.write(state.content, DownloadForm(state.form.period, options)) }
    }

    // The picture is written in strips; read back it must be one whole page.
    @Test
    fun picture() {
        val file = write(ReportOptions(format = ReportFormat.Picture))
        assertEquals("May 2026 report.png", file.name)
        val picture = BitmapFactory.decodeFile(file.path)
        assertEquals(1080, picture.width)
        Bitmap.createScaledBitmap(picture, picture.width / 2, picture.height / 2, true).captureRoboImageWithTolerance()
    }

    @Test
    fun text_hasTheFiguresOfThePage() {
        val text = File(write(ReportOptions(format = ReportFormat.Text)).path).readText()
        assertTrue("May 2026 report\nMay 1 – 31, 2026 · USD" in text)
        assertTrue("Spent: $1,247.00\n$145.00 more than April" in text)
        assertTrue("Food: $478.00 (38%)" in text)
        assertTrue(text.trimEnd().endsWith("Made with Pro Expense"))
    }

    @Test
    fun csv_isReadableByASpreadsheet() {
        val bytes = File(write(ReportOptions(format = ReportFormat.Csv)).path).readBytes()
        val mark = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        assertTrue(bytes.take(3).toByteArray().contentEquals(mark))
        val lines = bytes.decodeToString().trimEnd().lines()
        assertEquals(48, lines.size)
    }

    // C22
    @Test
    fun hiddenNames_areNowhereInTheFile() {
        val options = ReportOptions(format = ReportFormat.Text, parts = ReportFilePart.entries.toSet(), hidesNames = true)
        val text = File(write(options).path).readText()
        listOf("Mia", "Ken").forEach { assertFalse(it, it in text) }
        assertTrue("Person 1" in text)
    }

    private companion object {
        const val CORNER_WIDTH = 200
        const val CORNER_HEIGHT = 44
    }
}
