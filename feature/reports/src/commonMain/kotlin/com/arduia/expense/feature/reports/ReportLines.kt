package com.arduia.expense.feature.reports

import com.arduia.expense.domain.RecordType
import kotlinx.datetime.LocalDate

/** The four topics under the calendar (REQ-REP-2 R5). */
enum class ReportTab { Spending, Money, People, Plans }

/** One line behind a figure or on a chosen day. */
sealed interface ReportLine {
    val day: LocalDate

    data class Entry(
        val entry: DayedRecord,
    ) : ReportLine {
        override val day get() = entry.day
    }

    data class Bill(
        val bill: DueBill,
    ) : ReportLine {
        override val day get() = bill.day
    }

    data class Person(
        val mark: PersonMark,
    ) : ReportLine {
        override val day get() = mark.day
    }
}

/** Which figure was tapped (R7). */
sealed interface ReportFigure {
    data object Spending : ReportFigure

    /** Every category, each leading to its own [Category]. */
    data object Categories : ReportFigure

    data class Category(
        val key: String,
    ) : ReportFigure

    data object MoneyIn : ReportFigure

    data object Bills : ReportFigure

    data object Foreign : ReportFigure
}

data class ReportLineDay(
    val day: LocalDate,
    val lines: List<ReportLine>,
    /** Null when the lines are of different kinds, so one sum would mean nothing. */
    val totals: List<CurrencyTotal>?,
)

/** What is behind [figure]: newest first, and [totals] is the figure that was tapped. */
fun Report.linesBehind(figure: ReportFigure): List<ReportLineDay> =
    when (figure) {
        ReportFigure.Spending -> expenses()
        ReportFigure.Categories -> emptyList()
        is ReportFigure.Category -> expenses().filter { it.entry.record.reportCategoryKey() == figure.key }
        ReportFigure.MoneyIn -> money.incomes.map(ReportLine::Entry)
        ReportFigure.Bills -> money.bills.map(ReportLine::Bill)
        ReportFigure.Foreign ->
            expenses().filter {
                it.entry.record.money.currency.code != homeCurrency
            }
    }.byDay(homeCurrency)

/** What a chosen day shows; it follows the tab, like the marks on the tiles. */
fun Report.linesOf(
    tab: ReportTab,
    day: LocalDate,
): ReportLineDay {
    val lines: List<ReportLine> =
        when (tab) {
            ReportTab.Spending -> expenses()
            ReportTab.Money -> money.incomes.map(ReportLine::Entry) + money.bills.map(ReportLine::Bill)
            ReportTab.People -> people.marks.map(ReportLine::Person)
            ReportTab.Plans -> plans.entries.map(ReportLine::Entry)
        }
    return lines.filter { it.day == day }.byDay(homeCurrency).firstOrNull() ?: ReportLineDay(day, emptyList(), null)
}

fun List<ReportLineDay>.totals(): List<CurrencyTotal> =
    flatMap { it.totals.orEmpty() }
        .groupBy { it.currency }
        .map { (code, parts) -> CurrencyTotal(code, parts.sumOf { it.cents }) }

private fun Report.expenses() = entries.filter { it.record.type == RecordType.EXPENSE }.map(ReportLine::Entry)

private fun List<ReportLine>.byDay(homeCurrency: String): List<ReportLineDay> =
    groupBy { it.day }
        .map { (day, lines) -> ReportLineDay(day, lines, lines.totals(homeCurrency)) }
        .sortedByDescending { it.day }

private fun List<ReportLine>.totals(homeCurrency: String): List<CurrencyTotal>? =
    takeIf { it.map { line -> line.kind() }.distinct().size == 1 }
        ?.map { it.amount(homeCurrency) }
        ?.groupBy { it.currency }
        ?.map { (code, parts) -> CurrencyTotal(code, parts.sumOf { it.cents }) }

private fun ReportLine.kind(): Any =
    when (this) {
        is ReportLine.Entry -> entry.record.type
        is ReportLine.Bill -> "bill"
        is ReportLine.Person -> mark.kind
    }

/** Entries and bills count in the home currency where it is known, so a list adds up to its figure. */
fun ReportLine.amount(homeCurrency: String): CurrencyTotal =
    when (this) {
        is ReportLine.Entry ->
            with(entry.record.homeCurrencyMoney) { CurrencyTotal(homeCurrency, amount.valueInCents) }
        is ReportLine.Bill ->
            bill.homeCents?.let { CurrencyTotal(homeCurrency, it) }
                ?: with(bill.rule.money) { CurrencyTotal(currency.code, amount.valueInCents) }
        is ReportLine.Person -> CurrencyTotal(mark.currency, mark.cents)
    }
