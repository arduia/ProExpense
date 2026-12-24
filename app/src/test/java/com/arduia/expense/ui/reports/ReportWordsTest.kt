package com.arduia.expense.ui.reports

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.feature.reports.ReportBuilder
import com.arduia.expense.feature.reports.ReportInputs
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.FigureWords
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.feature.reports.words.figure
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** What the figures say about their dates (REQ-REP-2 R9–R11, R24). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReportWordsTest {
    private fun words(
        language: String = "en",
        today: LocalDate = ReportSample.Today,
    ): ReportWords {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val locale = Locale.forLanguageTag(language)
        val resources =
            context
                .createConfigurationContext(
                    Configuration(context.resources.configuration).apply { setLocale(locale) },
                ).resources
        return ReportWords(resources, locale, today, "USD")
    }

    private fun figure(
        period: ReportPeriod = ReportSample.May,
        tab: ReportTab = ReportTab.Spending,
        today: LocalDate = ReportSample.Today,
        language: String = "en",
        sources: ReportSources = ReportSample.sources,
    ): FigureWords {
        val report = ReportBuilder.build(ReportInputs(sources, today, TimeZone.UTC), period)
        return words(language, today).figure(report, tab)
    }

    // C1
    @Test
    fun finishedMonth_isComparedWithTheMonthBefore() {
        assertEquals(FigureWords("Spent in May", "\$1,247", listOf("\$145 more than April", "\$40.23 a day")), figure())
    }

    // C2
    @Test
    fun runningMonth_isComparedWithTheSameDays() {
        val lines = figure(today = LocalDate(2026, 5, 10)).lines

        assertTrue(lines[0], lines[0].endsWith("than April 1 – 10") || lines[0].endsWith("than Apr 1 – 10"))
    }

    // C6
    @Test
    fun chosenRange_isComparedWithAsManyDaysBefore() {
        val figure = figure(ReportSample.Custom)

        assertEquals("Spent in 23 days", figure.label)
        assertEquals("\$64 less than the 23 before", figure.lines[0])
    }

    @Test
    fun runningYear_namesItsMonths_whenNothingCameBefore() {
        assertEquals(
            FigureWords("Spent so far in 2026", "\$5,890", listOf("January to May", "\$1,178 a month")),
            figure(ReportSample.Year),
        )
    }

    // C11
    @Test
    fun moreOutThanIn_isSaidInWords_withAMinus() {
        assertEquals(
            FigureWords("More out than in, May", "−\$312", listOf("\$935 came in", "\$1,247 went out")),
            figure(tab = ReportTab.Money, sources = ReportSample.overBudget),
        )
    }

    // C5
    @Test
    fun anotherYear_isPartOfTheName() {
        val march = ReportPeriod.month(LocalDate(2024, 3, 1))

        assertEquals("Mar 2024", words().dates.chip(march))
        assertEquals("March 2024", words().period(march))
        assertEquals("May 1 – 31, 2026", words().dates.range(ReportSample.May.span, withYear = true))
        assertEquals("May 1 – 31", words().dates.range(ReportSample.May.span))
    }

    // C29
    @Test
    fun thaiAndMyanmar_nameDaysAndMonthsInTheirOwnWords() {
        listOf("th" to "พฤษภาคม", "my" to "မေ").forEach { (language, may) ->
            val words = words(language)
            assertTrue(words.period(ReportSample.May), may in words.period(ReportSample.May))
            val figure = figure(language = language)
            val said = listOf(figure.label) + figure.lines + words.dates.dayTitle(LocalDate(2026, 5, 11))
            said.forEach { line -> assertFalse(line, Regex("[A-Za-z]{3,}").containsMatchIn(line)) }
        }
    }
}
