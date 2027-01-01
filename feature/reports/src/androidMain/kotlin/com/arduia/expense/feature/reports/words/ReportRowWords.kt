package com.arduia.expense.feature.reports.words

import com.arduia.expense.feature.reports.BudgetUse
import com.arduia.expense.feature.reports.CategoryTotal
import com.arduia.expense.feature.reports.CurrencyTotal
import com.arduia.expense.feature.reports.OpenPerson
import com.arduia.expense.feature.reports.PlanCost
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.Report
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.LocalDate
import kotlin.math.abs

private const val TOP_CATEGORIES = 3
private const val LISTED_BILL_DAYS = 2
private const val WHOLE = 100f

/** Where a row of the details leads. */
sealed interface ReportTarget {
    data class Figure(
        val figure: ReportFigure,
    ) : ReportTarget

    data class Day(
        val day: LocalDate,
    ) : ReportTarget

    data class Dates(
        val period: ReportPeriod,
    ) : ReportTarget

    data class Entry(
        val recordId: String,
    ) : ReportTarget

    data class Person(
        val key: String,
    ) : ReportTarget

    data class Plan(
        val id: String,
    ) : ReportTarget

    data object SharedBills : ReportTarget

    data object People : ReportTarget

    /** Everybody from splits who is not a friend, by bill. */
    data object FromSplits : ReportTarget

    data object Budget : ReportTarget
}

data class ReportRow(
    val title: String,
    val target: ReportTarget,
    val amount: String? = null,
    val detail: String? = null,
    /** Filled part of the thin bar; null for a row without one. */
    val bar: Float? = null,
    val isOver: Boolean = false,
    /** Category rows show their round icon. */
    val categoryKey: String? = null,
)

/** The details under the calendar, in the order of the design. */
fun ReportWords.rows(
    report: Report,
    tab: ReportTab,
): List<ReportRow> =
    when (tab) {
        ReportTab.Spending -> spendingRows(report)
        ReportTab.Money -> moneyRows(report)
        ReportTab.People -> peopleRows(report)
        ReportTab.Plans -> planRows(report)
    }

fun ReportWords.categoryRows(categories: List<CategoryTotal>): List<ReportRow> {
    val most = categories.maxOfOrNull { it.cents } ?: 0
    return categories.map {
        ReportRow(
            title = category(it.key),
            target = ReportTarget.Figure(ReportFigure.Category(it.key)),
            amount = money(it.cents),
            bar = if (most > 0) it.cents.toFloat() / most else 0f,
            categoryKey = it.key,
        )
    }
}

private fun ReportWords.spendingRows(report: Report): List<ReportRow> {
    val part = report.spending
    val expenses = part.categories.sumOf { it.entries }
    val highest =
        part.highest?.let {
            if (report.period.showsMonths) {
                val month = ReportTarget.Dates(ReportPeriod.month(it.day))
                ReportRow(text(R.string.reports_highest_month), month, money(it.cents), dates.monthName(it.day))
            } else {
                ReportRow(text(R.string.reports_highest_day), ReportTarget.Day(it.day), money(it.cents), dates.dayLong(it.day))
            }
        }
    val biggest =
        part.biggest?.record?.let {
            ReportRow(
                title = text(R.string.reports_biggest_expense),
                target = ReportTarget.Entry(it.id.value),
                amount = money(it.homeCurrencyMoney.amount.valueInCents),
                detail = it.note?.takeIf(String::isNotBlank) ?: category(it.categoryId.value),
            )
        }
    val allCategories =
        ReportRow(count(R.plurals.reports_all_categories, part.categories.size), ReportTarget.Figure(ReportFigure.Categories))
            .takeIf { part.categories.size > TOP_CATEGORIES }
    val allEntries =
        ReportRow(count(R.plurals.reports_all_entries, expenses), ReportTarget.Figure(ReportFigure.Spending))
            .takeIf { expenses > 0 }
    return categoryRows(part.categories).take(TOP_CATEGORIES) + listOfNotNull(highest, biggest, allCategories, allEntries)
}

private fun ReportWords.moneyRows(report: Report): List<ReportRow> {
    val part = report.money
    val incomes = part.incomes
    val moneyIn =
        ReportRow(
            title = text(R.string.reports_money_in),
            target = ReportTarget.Figure(ReportFigure.MoneyIn),
            amount = money(part.inCents),
            detail = if (incomes.size == 1) dates.day(incomes[0].day) else count(R.plurals.reports_entry_count, incomes.size),
        ).takeIf { incomes.isNotEmpty() }
    val bills =
        dueWords(part.bills.map { it.day }.distinct(), report.period)?.let { due ->
            ReportRow(
                title = text(R.string.reports_repeating_bills),
                target = ReportTarget.Figure(ReportFigure.Bills),
                amount = part.billTotals(homeCurrency).joinToString(" + ") { money(it) },
                detail = due,
            )
        }
    val foreign =
        ReportRow(
            title = text(R.string.reports_other_currencies),
            target = ReportTarget.Figure(ReportFigure.Foreign),
            amount = money(part.foreign.sumOf { it.homeCents }),
            detail = part.foreign.joinToString { original(CurrencyTotal(it.currency, it.cents)) },
        ).takeIf { part.foreign.isNotEmpty() }
    return listOfNotNull(part.budget?.let(::budgetRow), moneyIn, bills, foreign)
}

private fun ReportWords.budgetRow(budget: BudgetUse): ReportRow {
    val isOver = budget.leftCents < 0
    return ReportRow(
        title = text(R.string.reports_budget),
        target = ReportTarget.Budget,
        amount =
            text(if (isOver) R.string.reports_budget_over else R.string.reports_budget_left, money(abs(budget.leftCents))),
        detail = text(R.string.reports_budget_used, "${budget.percent}%", money(budget.limitCents)),
        bar = (budget.percent / WHOLE).coerceIn(0f, 1f),
        isOver = isOver,
    )
}

/** "Due May 5 and 15"; many days become a count, a whole year its months. Null without a bill. */
internal fun ReportWords.dueWords(
    days: List<LocalDate>,
    period: ReportPeriod,
): String? =
    when {
        days.isEmpty() -> null
        period.kind == ReportPeriodKind.Year -> monthsSpan(DateSpan(days.first(), days.last()))
        days.size > LISTED_BILL_DAYS -> count(R.plurals.reports_due_times, days.size)
        days.size == 1 -> text(R.string.reports_due_on, dates.day(days[0]))
        else ->
            dates.twoDays(days[0], days[1]).let { (one, other) ->
                text(R.string.reports_due_on, text(R.string.reports_and, one, other))
            }
    }

private fun ReportWords.peopleRows(report: Report): List<ReportRow> {
    val part = report.people
    val otherCurrencies =
        part.open.drop(1).map {
            ReportRow(
                title = text(R.string.reports_open_in, it.currency),
                target = ReportTarget.People,
                amount = (if (it.netCents > 0) "+" else "") + money(it.netCents, it.currency),
            )
        }
    val shared =
        part.shared.map {
            ReportRow(
                title = text(R.string.reports_your_part),
                target = ReportTarget.SharedBills,
                amount = money(it.ownCents, it.currency),
                detail = text(R.string.reports_part_of, money(it.totalCents, it.currency), periodInSentence(report.period)),
            )
        }
    return part.people.map(::personRow) + otherCurrencies + shared
}

/** "Ken owes you"; those from splits are not named one by one. */
internal fun ReportWords.whoOwes(
    person: OpenPerson,
    name: String,
): String {
    val isOwedToYou = person.netCents > 0
    return when {
        person.isFromSplits && isOwedToYou -> text(R.string.reports_from_splits_owe_you)
        person.isFromSplits -> text(R.string.reports_you_owe_from_splits)
        isOwedToYou -> text(R.string.reports_person_owes_you, name)
        else -> text(R.string.reports_you_owe_person, name)
    }
}

private fun ReportWords.personRow(person: OpenPerson): ReportRow =
    ReportRow(
        title = whoOwes(person, person.name),
        target = if (person.isFromSplits) ReportTarget.FromSplits else ReportTarget.Person(person.personKey),
        amount = money(abs(person.netCents), person.currency),
        detail = text(R.string.reports_since, dates.day(person.since)),
    )

private fun ReportWords.planRows(report: Report): List<ReportRow> {
    val year = report.year
    val yearRow =
        ReportRow(
            title =
                if (year.isFinished) {
                    text(R.string.reports_year_name, year.year.toString())
                } else {
                    text(R.string.reports_year_so_far, year.year.toString())
                },
            target = ReportTarget.Dates(ReportPeriod.year(year.year)),
            amount = money(year.totalCents),
            detail = text(R.string.reports_a_month, money(year.monthlyAverageCents)),
        ).takeIf { report.period.kind != ReportPeriodKind.Year && year.totalCents > 0 }
    return report.plans.plans.map(::planRow) + listOfNotNull(yearRow)
}

private fun ReportWords.planRow(plan: PlanCost): ReportRow {
    val limit = plan.limitCents?.takeIf { it > 0 }
    val (whenText, isWhole, whole) = planPlace(plan, homeCurrency)
    val days = plan.dates?.let { DateSpan(it.start, it.endInclusive).days } ?: plan.days.size
    val perDay = if (isWhole && days > 1 && plan.homeCents > 0) text(R.string.reports_a_day, money(plan.homeCents / days)) else null
    val amount = money(plan.homeCents)
    return ReportRow(
        title = plan.name,
        target = ReportTarget.Plan(plan.planId),
        amount = if (isWhole && limit != null) text(R.string.reports_amount_of, amount, money(limit)) else amount,
        detail = listOfNotNull(whenText, perDay, whole).joinToString(" · "),
        bar = limit?.let { (plan.spentCents.toFloat() / it).coerceIn(0f, 1f) },
        isOver = limit != null && plan.spentCents > limit,
    )
}

/** When a plan was and what it cost in all; [inAll] is needed only when that is not the amount beside it. */
internal data class PlanPlace(
    val dates: String?,
    val isWhole: Boolean,
    val inAll: String?,
)

internal fun ReportWords.planPlace(
    plan: PlanCost,
    currency: String,
): PlanPlace {
    val limit = plan.limitCents?.takeIf { it > 0 }
    val span = plan.dates?.let { DateSpan(it.start, it.endInclusive) }
    // Beside the limit only when it is the same money; otherwise the whole plan gets its own words.
    val isWhole = plan.isWhollyInside && plan.currency == currency
    val spent = money(plan.spentCents, plan.currency)
    val inAll =
        if (limit == null) {
            text(R.string.reports_in_all, spent)
        } else {
            text(R.string.reports_amount_of, spent, money(limit, plan.currency))
        }
    return PlanPlace(
        dates = span?.let { dates.range(it) } ?: plan.days.firstOrNull()?.let { dates.day(it) },
        isWhole = isWhole,
        inAll = inAll.takeIf { !isWhole },
    )
}
