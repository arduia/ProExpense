package com.arduia.expense.feature.reports.words

import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.Report
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.ui.design.DateSpan
import kotlin.math.abs

/** The large amount of a tab with its line above and the short lines beside it. */
data class FigureWords(
    val label: String,
    val amount: String,
    val lines: List<String>,
)

fun ReportWords.figure(
    report: Report,
    tab: ReportTab,
): FigureWords =
    when (tab) {
        ReportTab.Spending -> spending(report)
        ReportTab.Money -> money(report)
        ReportTab.People -> people(report)
        ReportTab.Plans -> plans(report)
    }

private fun ReportWords.spending(report: Report): FigureWords {
    val period = report.period
    val name = periodInSentence(period)
    val isRunningYear = period.kind == ReportPeriodKind.Year && period.isUnfinished(today)
    return FigureWords(
        label = if (isRunningYear) text(R.string.reports_spent_so_far, yearOf(report)) else text(period.spentIn, name),
        amount = money(report.spending.totalCents),
        lines = if (report.entries.isEmpty()) listOf(nothingLogged(report)) else listOfNotNull(comparison(report), average(report)),
    )
}

private val ReportPeriod.spentIn: Int
    get() = if (isMonthByDates) R.string.reports_spent_dates else R.string.reports_spent_in

private fun ReportWords.yearOf(report: Report) =
    report.period.start.year
        .toString()

private fun ReportWords.nothingLogged(report: Report): String =
    text(
        when (report.period.kind) {
            ReportPeriodKind.Week -> R.string.reports_nothing_logged_week
            ReportPeriodKind.Month -> R.string.reports_nothing_logged_month
            ReportPeriodKind.Year -> R.string.reports_nothing_logged_year
            ReportPeriodKind.Custom -> R.string.reports_nothing_logged_dates
        },
    )

private fun ReportWords.average(report: Report): String =
    text(
        if (report.period.kind == ReportPeriodKind.Year) R.string.reports_a_month else R.string.reports_a_day,
        money(report.spending.averageCents),
    )

/** The change against the dates before, left out when nothing came before (R9); a year then names its months. */
private fun ReportWords.comparison(report: Report): String? {
    val change = report.spending.changeCents ?: return monthsSoFar(report)
    val before = comparedWith(report)
    return when {
        change > 0 -> text(R.string.reports_more_than, money(change), before)
        change < 0 -> text(R.string.reports_less_than, money(abs(change)), before)
        else -> text(R.string.reports_same_as, before)
    }
}

private fun ReportWords.monthsSoFar(report: Report): String? =
    if (report.period.kind == ReportPeriodKind.Year) monthsSpan(report.period.soFar(today)) else null

/** "January to May", or one month's name. */
fun ReportWords.monthsSpan(span: DateSpan): String {
    val first = dates.monthName(span.start)
    val last = dates.monthName(span.end)
    return if (first == last) first else text(R.string.reports_months_span, first, last)
}

internal fun ReportWords.comparedWith(report: Report): String {
    val period = report.period
    val before = period.comparedWith(today)
    val isUnfinished = period.isUnfinished(today)
    return when (period.kind) {
        ReportPeriodKind.Week ->
            text(if (isUnfinished) R.string.reports_same_days_before else R.string.reports_week_before)
        ReportPeriodKind.Month ->
            if (isUnfinished || period.isMonthByDates) dates.range(before) else dates.monthName(before.start)
        ReportPeriodKind.Year ->
            before.start.year.toString().let {
                if (isUnfinished) text(R.string.reports_same_days_of, it) else text(R.string.reports_year_name, it)
            }
        ReportPeriodKind.Custom -> count(R.plurals.reports_days_before, before.days)
    }
}

private fun ReportWords.money(report: Report): FigureWords {
    val part = report.money
    val name = periodInSentence(report.period)
    val isRunningYear = report.period.kind == ReportPeriodKind.Year && report.period.isUnfinished(today)
    return FigureWords(
        label =
            when {
                part.leftCents < 0 -> text(R.string.reports_more_out, name)
                isRunningYear -> text(R.string.reports_left_so_far, yearOf(report))
                report.period.isMonthByDates -> text(R.string.reports_left_dates, name)
                else -> text(R.string.reports_left_in, name)
            },
        amount = money(part.leftCents),
        lines =
            listOf(
                if (part.inCents == 0L) text(R.string.reports_nothing_in) else text(R.string.reports_came_in, money(part.inCents)),
                if (part.outCents == 0L) text(R.string.reports_nothing_out) else text(R.string.reports_went_out, money(part.outCents)),
            ),
    )
}

private fun ReportWords.people(report: Report): FigureWords {
    val open = report.people.open.firstOrNull()
    val net = open?.netCents ?: 0
    val plus = if (net > 0) "+" else ""
    return FigureWords(
        label = text(R.string.reports_open_today),
        amount = plus + money(net, open?.currency ?: homeCurrency),
        lines =
            if (open == null) {
                listOf(text(R.string.reports_nothing_open))
            } else {
                listOfNotNull(
                    open.owedToYouCents.takeIf { it > 0 }?.let { text(R.string.reports_owed_to_you, money(it, open.currency)) },
                    open.youOweCents.takeIf { it > 0 }?.let { text(R.string.reports_you_owe, money(it, open.currency)) },
                )
            },
    )
}

private fun ReportWords.plans(report: Report): FigureWords =
    FigureWords(
        label =
            text(
                if (report.period.isMonthByDates) R.string.reports_plans_dates else R.string.reports_plans_in,
                periodInSentence(report.period),
            ),
        amount = money(report.plans.totalCents),
        lines =
            listOf(
                count(R.plurals.reports_plan_count, report.plans.plans.size),
                count(R.plurals.reports_day_count, report.plans.markedDays),
            ),
    )
