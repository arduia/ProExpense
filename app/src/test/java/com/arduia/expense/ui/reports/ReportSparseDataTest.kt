package com.arduia.expense.ui.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.reports.ReportFilePart
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPeopleSources
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.file.ReportPages
import com.arduia.expense.feature.reports.file.ReportSheet
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.feature.reports.words.ReportDocumentWords
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.feature.reports.words.figure
import com.arduia.expense.feature.reports.words.rows
import com.arduia.expense.feature.reports.words.wordsIn
import com.arduia.expense.ui.design.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Most people use a part of the app only: the page and a file work with whatever is there (US-REP-5, US-REP-8). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class ReportSparseDataTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val everything = ReportSample.sources
    private val spending = everything.records.filter { it.type == RecordType.EXPENSE }
    private val income = everything.records.filter { it.type == RecordType.INCOME }

    private val people = everything.people

    private val kinds: Map<String, ReportSources> =
        mapOf(
            "nothing" to ReportSources(),
            "spending only" to ReportSources(records = spending),
            "one expense" to ReportSources(records = spending.takeLast(1)),
            "income only" to ReportSources(records = income),
            "loans only" to ReportSources(people = ReportPeopleSources(loans = people.loans)),
            "shared bill only" to ReportSources(people = ReportPeopleSources(sharedCosts = people.sharedCosts)),
            "trips only" to ReportSources(plans = everything.plans),
            "bills only" to ReportSources(repeatRules = everything.repeatRules),
            "budget only" to ReportSources(budget = everything.budget),
            "no bills" to everything.copy(repeatRules = emptyList()),
            "no spending" to everything.copy(records = income),
        )
    private val week = ReportPeriod.week(ReportSample.Today, firstDayOfWeek = 7)
    private val periods = listOf(week, ReportSample.May, ReportSample.Year, ReportSample.Custom)

    private val words: ReportWords by lazy {
        context.wordsIn(AppLanguage.ENGLISH, ReportSample.Today, "USD", ReportCategoryLook())
    }

    private fun titles(
        sources: ReportSources,
        period: ReportPeriod,
    ) = words.rows(ReportSample.page(period, sources).report, ReportTab.Money).map { it.title }

    // US-REP-5 scenario 5
    @Test
    fun withoutRepeatingBills_moneyShowsNoBillsRow() {
        periods.forEach { period ->
            assertFalse("Repeating bills" in titles(kinds.getValue("no bills"), period))
        }
        assertTrue("Repeating bills" in titles(everything, ReportSample.May))
    }

    @Test
    fun everyTab_hasWords_whateverIsThere() =
        forEachKind { _, sources, period ->
            val report = ReportSample.page(period, sources).report
            ReportTab.entries.forEach { tab ->
                words.figure(report, tab)
                words.rows(report, tab)
            }
        }

    // US-REP-8 scenario 13
    @Test
    fun everyFile_isDrawn_whateverIsThere() =
        forEachKind { _, sources, period ->
            ReportFormat.entries.forEach { format ->
                val options = ReportOptions(format = format, parts = ReportFilePart.entries.toSet())
                val state = ReportSample.download(options, period, sources)
                // Nothing to put in turns the buttons off (C21), so no file is asked for.
                if (!state.canMake) return@forEach
                val document = ReportDocumentWords(words, state.content, options, period).document()
                val sheet = ReportSheet.of(options.paper)
                val pages = ReportPages(context, document, sheet, words.locale) { page, of -> "$page/$of" }
                val canvas = Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
                repeat(pages.count) { pages.draw(canvas, it) }
            }
        }

    private fun forEachKind(check: (String, ReportSources, ReportPeriod) -> Unit) {
        val failures =
            kinds.flatMap { (kind, sources) ->
                periods.mapNotNull { period ->
                    runCatching { check(kind, sources, period) }.exceptionOrNull()?.let { "$kind, ${period.kind}: $it" }
                }
            }
        assertEquals(emptyList<String>(), failures)
    }
}
