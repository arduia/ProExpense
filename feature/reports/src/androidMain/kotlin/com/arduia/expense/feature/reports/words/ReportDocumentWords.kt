package com.arduia.expense.feature.reports.words

import com.arduia.expense.feature.reports.CurrencyTotal
import com.arduia.expense.feature.reports.DayedRecord
import com.arduia.expense.feature.reports.DownloadContent
import com.arduia.expense.feature.reports.PersonMarkKind
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportDocument
import com.arduia.expense.feature.reports.ReportFilePart
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.feature.reports.ReportSection
import com.arduia.expense.feature.reports.ReportTable
import com.arduia.expense.feature.reports.ReportTableRow
import com.arduia.expense.feature.reports.ReportTextLine
import com.arduia.expense.feature.reports.fileNote
import com.arduia.expense.feature.reports.isMoneyIn
import com.arduia.expense.feature.reports.ordered
import com.arduia.expense.feature.reports.reportCategoryKey
import com.arduia.expense.ui.design.DateSpan
import kotlin.math.abs

/** The dearest entries a file names. */
private const val BIGGEST = 5

/** Writes a report out in words. The figures are the page's own; only their place on paper differs (C25). */
class ReportDocumentWords(
    private val words: ReportWords,
    private val content: DownloadContent,
    private val options: ReportOptions,
    private val period: ReportPeriod,
) {
    private val report = content.report
    private val spending = report.spending
    private val money = report.money
    private val dates = words.dates

    fun document(): ReportDocument {
        val parts = content.parts(options)

        // Words are made only for parts that are in: one without data may have none.
        fun <T> part(
            part: ReportFilePart,
            words: () -> T,
        ): T? = if (part in parts) words() else null
        return ReportDocument(
            title = words.fileName(period),
            dates = dates.range(period.span, withYear = true),
            currencies = currencies(),
            totalsIn = report.homeCurrency,
            sections =
                listOfNotNull(
                    part(ReportFilePart.Summary) { summary() },
                    part(ReportFilePart.Categories) { categories() },
                    part(ReportFilePart.Biggest) { biggest() },
                    money(parts),
                    part(ReportFilePart.Debts) { loans() },
                    part(ReportFilePart.SharedBills) { sharedBills() },
                    part(ReportFilePart.Plans) { plans() },
                    part(ReportFilePart.Year) { year() },
                ),
            entries = part(ReportFilePart.Entries) { entries() },
            maker = text(R.string.reports_made_with),
            madeOn = text(R.string.reports_made_with_on, today()),
        )
    }

    private fun currencies(): String {
        val all = content.currencies.map { it.key }
        val on = DownloadContent.kept(content.currencies, options.withoutCurrencies)
        return when {
            on == setOf(report.homeCurrency) -> report.homeCurrency
            on.size == all.size -> text(R.string.reports_currencies_every_totals, report.homeCurrency)
            else -> text(R.string.reports_currencies_some_totals, on.joinToString(), report.homeCurrency)
        }
    }

    private fun summary(): ReportSection {
        val change = spending.changeCents
        val byMonth = report.period.showsMonths
        val isYear = period.kind == ReportPeriodKind.Year
        val average = if (isYear) R.string.reports_average_month else R.string.reports_average_day
        val highest = if (byMonth) R.string.reports_highest_month else R.string.reports_highest_day
        val lines =
            listOfNotNull(
                ReportTextLine(text(R.string.reports_spent), amount(spending.totalCents)),
                change?.let(::compared),
                ReportTextLine(
                    text(average),
                    amount(spending.averageCents),
                ),
                spending.highest?.let {
                    val name = if (byMonth) dates.monthName(it.day) else dates.day(it.day)
                    ReportTextLine("${text(highest)}, $name", amount(it.cents))
                },
            )
        return ReportSection(text(R.string.reports_part_summary), lines, explainsItself = true)
    }

    private fun compared(change: Long): ReportTextLine {
        val before = words.comparedWith(report)
        val by = amount(abs(change))
        val (value, sentence) =
            when {
                change > 0 -> R.string.reports_by_more to R.string.reports_more_than
                change < 0 -> R.string.reports_by_less to R.string.reports_less_than
                else -> R.string.reports_by_none to R.string.reports_same_as
            }
        return ReportTextLine(
            label = text(R.string.reports_compared_with, before),
            value = text(value, by),
            sentence = if (change == 0L) text(sentence, before) else text(sentence, by, before),
        )
    }

    private fun categories(): ReportSection {
        val most = spending.categories.maxOf { it.cents }.coerceAtLeast(1)
        val lines =
            spending.categories.map {
                val name = words.category(it.key)
                ReportTextLine(
                    label = name,
                    value = "${words.money(it.cents)} · ${it.percent}%",
                    bar = it.cents.toFloat() / most,
                    sentence = "$name: ${amount(it.cents)} (${it.percent}%)",
                )
            }
        return ReportSection(text(R.string.reports_part_categories), lines, explainsItself = true)
    }

    private fun biggest(): ReportSection {
        val dearest =
            report.entries
                .filterNot { it.isMoneyIn() }
                .sortedByDescending { it.homeCents() }
                .take(BIGGEST)
        val lines =
            dearest.map { entry ->
                val name = entry.record.fileNote(options) ?: words.category(entry.record.reportCategoryKey())
                ReportTextLine("$name, ${dates.day(entry.day)}", amount(entry.homeCents()))
            }
        return ReportSection(text(R.string.reports_part_biggest), lines)
    }

    private fun money(parts: Set<ReportFilePart>): ReportSection? {
        val income =
            listOf(
                ReportTextLine(text(R.string.reports_in_total), amount(money.inCents)),
                ReportTextLine(text(R.string.reports_left_total), amount(money.leftCents)),
            )
        val budget =
            money.budget?.let {
                val state = if (it.leftCents < 0) R.string.reports_budget_over else R.string.reports_budget_left
                val left = text(state, amount(abs(it.leftCents)))
                ReportTextLine(text(R.string.reports_budget_of, amount(it.limitCents)), left)
            }
        val bills =
            words.dueWords(money.bills.map { it.day }.distinct(), period)?.let { due ->
                ReportTextLine(
                    text(R.string.reports_bills_due, due.asInside()),
                    money.billTotals(report.homeCurrency).joinToString(" + ") { amount(it.cents, it.currency) },
                )
            }
        val foreign =
            money.foreign.map {
                ReportTextLine("${it.currency} ${words.cents(it.cents)}", amount(it.homeCents))
            }
        val lines =
            income.takeIf { ReportFilePart.Income in parts }.orEmpty() +
                listOfNotNull(budget.takeIf { ReportFilePart.Budget in parts }, bills.takeIf { ReportFilePart.Bills in parts }) +
                foreign.takeIf { ReportFilePart.OtherCurrencies in parts }.orEmpty()
        return ReportSection(text(R.string.reports_tab_money), lines, explainsItself = true).takeIf { lines.isNotEmpty() }
    }

    /** Balances are those of the day the file is made, so the title says which day that is. */
    private fun loans(): ReportSection {
        val names =
            report.people.people
                .map { it.personKey }
                .distinct()
        val lines =
            report.people.people.map { person ->
                val hidden = text(R.string.reports_person_number, (names.indexOf(person.personKey) + 1).toString())
                val name = if (options.hidesNames) hidden else person.name
                val who = if (person.netCents > 0) R.string.reports_person_owes_you else R.string.reports_you_owe_person
                val since = text(R.string.reports_since, dates.day(person.since)).asInside()
                ReportTextLine("${text(who, name)}, $since", amount(abs(person.netCents), person.currency))
            }
        return ReportSection(text(R.string.reports_loans_on, today()), lines)
    }

    private fun sharedBills(): ReportSection {
        val bills =
            report.people.marks.filter { it.kind == PersonMarkKind.Shared }.map {
                val name = it.title.takeIf { title -> title.isNotBlank() && !options.hidesNames }
                val label = name ?: text(R.string.reports_shared_bill)
                ReportTextLine("$label, ${dates.day(it.day)}", amount(it.cents, it.currency))
            }
        val own =
            report.people.shared.map {
                val whole = amount(it.totalCents, it.currency)
                val value = text(R.string.reports_amount_of, amount(it.ownCents, it.currency), whole)
                ReportTextLine(text(R.string.reports_your_part), value)
            }
        return ReportSection(text(R.string.reports_shared_bills), bills + own)
    }

    private fun plans(): ReportSection =
        ReportSection(
            text(R.string.reports_part_plans),
            report.plans.plans.map { plan ->
                val place = words.planPlace(plan, report.homeCurrency)
                val limit = plan.limitCents?.takeIf { it > 0 && place.isWhole }
                val cost = amount(plan.homeCents)
                ReportTextLine(
                    label = listOfNotNull(plan.name, place.dates, place.inAll).joinToString(),
                    value = limit?.let { text(R.string.reports_amount_of, cost, amount(it)) } ?: cost,
                )
            },
        )

    private fun year(): ReportSection {
        val year = report.year
        val name = if (year.isFinished) R.string.reports_year_name else R.string.reports_year_so_far
        val lines =
            listOf(
                ReportTextLine(text(R.string.reports_spent), amount(year.totalCents)),
                ReportTextLine(text(R.string.reports_average_month), amount(year.monthlyAverageCents)),
            )
        return ReportSection(text(name, year.year.toString()), lines)
    }

    private fun entries(): ReportTable {
        val on = DownloadContent.kept(content.categories, options.withoutCategories)
        val some =
            text(R.string.reports_categories_some, on.size.toString(), content.categories.size.toString())
                .takeIf { on.size < content.categories.size }
        val order = text(options.order.label).asInside()
        val rows =
            content.ordered(options).map { entry ->
                val note = entry.record.fileNote(options)
                val own = words.category(entry.record.reportCategoryKey())
                ReportTableRow(
                    day = dates.day(entry.day),
                    title = note ?: own,
                    category =
                        when {
                            entry.isMoneyIn() -> text(R.string.reports_money_in)
                            note == null -> ""
                            else -> own
                        },
                    amount = amount(entry),
                )
            }
        val name = if (some == null) R.string.reports_part_entries else R.string.reports_entries
        return ReportTable(listOfNotNull("${text(name)}, $order", some).joinToString(" · "), rows)
    }

    private fun amount(entry: DayedRecord): String {
        val plus = if (entry.isMoneyIn()) "+" else ""
        val paid = entry.record.money
        val isHome = paid.currency.code == report.homeCurrency
        if (isHome || !options.showsOriginals) return plus + amount(entry.homeCents())
        val original = words.original(CurrencyTotal(paid.currency.code, paid.amount.valueInCents))
        return "$plus$original · ${words.money(entry.homeCents())}"
    }

    private fun today() = dates.range(DateSpan(report.today, report.today), withYear = true)

    private fun DayedRecord.homeCents() = record.homeCurrencyMoney.amount.valueInCents

    private fun amount(
        cents: Long,
        currency: String = report.homeCurrency,
    ): String = words.amount(cents, currency)

    /** The page's words start a line; here they follow a comma. */
    private fun String.asInside() = replaceFirstChar { it.lowercase(words.locale) }

    private fun text(
        id: Int,
        vararg args: Any,
    ) = words.text(id, *args)
}
