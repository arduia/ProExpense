package com.arduia.expense.feature.reports.words

import android.content.res.Resources
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.ui.design.DateRangeText
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.LocalDate
import java.util.Locale
import com.arduia.expense.shared.R as SharedR

/** Days, months and ranges of a report in one language; the year is written only when it is not this one. */
class ReportDateWords(
    resources: Resources,
    locale: Locale,
    private val today: LocalDate,
) {
    private val text = DateRangeText(resources, locale, today.year)

    fun weekdays(firstDayOfWeek: Int): List<String> =
        List(DAYS_IN_WEEK) { text.weekdayLetter((firstDayOfWeek - 1 + it) % DAYS_IN_WEEK + 1) }

    fun day(day: LocalDate): String = by(day, SharedR.string.date_range_pattern_day, SharedR.string.date_range_pattern_day_year)

    fun dayLong(day: LocalDate): String = by(day, R.string.reports_pattern_day_long, R.string.reports_pattern_day_long_year)

    fun dayTitle(day: LocalDate): String = by(day, R.string.reports_pattern_day_title, R.string.reports_pattern_day_title_year)

    fun monthName(day: LocalDate): String = by(day, R.string.reports_pattern_month_name, R.string.reports_pattern_month_year)

    fun monthYear(day: LocalDate): String = text.format(day, R.string.reports_pattern_month_year)

    fun monthShort(day: LocalDate): String = text.format(day, R.string.reports_pattern_month_short)

    /** A month by its name, or by its dates when it starts on another day than the 1st (REQ-MORE-4 R14). */
    fun month(period: ReportPeriod): String =
        when {
            period.isMonthByDates -> text.monthDates(period.span, today)
            else -> monthName(period.start)
        }

    /** On a button: "May 2026", "May 15 – Jun 14". */
    fun monthToShow(period: ReportPeriod): String =
        if (period.isMonthByDates) text.monthDates(period.span, today) else monthYear(period.start)

    /** In a file's name, which outlives the year. */
    fun monthWithYear(period: ReportPeriod): String =
        if (period.isMonthByDates) range(period.span, withYear = true) else monthYear(period.start)

    /** Short with a weekday, over a list of days: "Thu, May 28". */
    fun dayShort(day: LocalDate): String =
        by(day, SharedR.string.date_range_pattern_weekday, SharedR.string.date_range_pattern_weekday_year)

    /** "May 10 – 16"; the year is left out of this year's dates unless [withYear] asks for it. */
    fun range(
        span: DateSpan,
        withYear: Boolean = false,
    ): String {
        val (start, end) = span
        val isThisYear = !withYear && start.year == today.year && end.year == today.year
        return when {
            span.isOneDay -> if (withYear) text.format(start, SharedR.string.date_range_pattern_day_year) else day(start)
            start.year == end.year && start.month == end.month ->
                if (isThisYear) {
                    join(start, R.string.reports_pattern_range_start, end, R.string.reports_pattern_range_end)
                } else {
                    join(start, R.string.reports_pattern_range_start_year, end, R.string.reports_pattern_range_end_year)
                }
            isThisYear ->
                join(start, SharedR.string.date_range_pattern_day, end, SharedR.string.date_range_pattern_day)
            else ->
                join(start, SharedR.string.date_range_pattern_day_year, end, SharedR.string.date_range_pattern_day_year)
        }
    }

    /** Two days of one month share its name: "May 5" and "15". */
    fun twoDays(
        one: LocalDate,
        other: LocalDate,
    ): Pair<String, String> =
        if (one.year == today.year && other.year == today.year && one.month == other.month) {
            text.format(one, R.string.reports_pattern_range_start) to
                text.format(other, R.string.reports_pattern_range_end)
        } else {
            day(one) to day(other)
        }

    /** The extra chip and everything else short: "Aug 2025", "May 10 – 16". */
    fun chip(period: ReportPeriod): String =
        when (period.kind) {
            ReportPeriodKind.Month ->
                if (period.isMonthByDates) {
                    text.monthDates(period.span, today)
                } else {
                    text.format(period.start, R.string.reports_pattern_month_short_year)
                }
            ReportPeriodKind.Year -> period.start.year.toString()
            ReportPeriodKind.Week, ReportPeriodKind.Custom -> range(period.span)
        }

    private fun by(
        day: LocalDate,
        thisYear: Int,
        otherYear: Int,
    ) = text.format(day, if (day.year == today.year) thisYear else otherYear)

    private fun join(
        start: LocalDate,
        startPattern: Int,
        end: LocalDate,
        endPattern: Int,
    ) = "${text.format(start, startPattern)} – ${text.format(end, endPattern)}"

    private companion object {
        const val DAYS_IN_WEEK = 7
    }
}
