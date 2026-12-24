package com.arduia.expense.feature.reports

import com.arduia.expense.domain.CivilDate
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatSchedule
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.LocalDate

internal fun moneyPart(
    inputs: ReportInputs,
    period: ReportPeriod,
): MoneyPart {
    val entries = inputs.personal.within(period.span)
    val (incomes, spent) = entries.partition { it.record.type == RecordType.INCOME }
    val home = inputs.sources.homeCurrency
    return MoneyPart(
        inCents = incomes.sumOf { it.homeCents },
        outCents = spent.sumOf { it.homeCents },
        incomes = incomes,
        budget = budgetUse(inputs, period, spent.sumOf { it.homeCents }),
        bills = dueBills(inputs, billSpan(inputs, period)),
        foreign =
            spent
                .groupBy { it.record.money.currency.code }
                .filterKeys { it != home }
                .map { (code, rows) ->
                    ForeignTotal(
                        code,
                        rows.sumOf { it.record.money.amount.valueInCents },
                        rows.sumOf { it.homeCents },
                        rows.size,
                    )
                }.sortedByDescending { it.homeCents },
        leftPerMonth =
            entries
                .groupBy { LocalDate(it.day.year, it.day.monthNumber, 1) }
                .mapValues { (_, rows) ->
                    rows.sumOf { if (it.record.type == RecordType.INCOME) it.homeCents else -it.homeCents }
                },
    )
}

private fun budgetUse(
    inputs: ReportInputs,
    period: ReportPeriod,
    spentCents: Long,
): BudgetUse? {
    val limit =
        inputs.sources.budget
            ?.amount
            ?.valueInCents ?: 0L
    val isThisMonth = period.kind == ReportPeriodKind.Month && inputs.today in period.start..period.end
    return if (isThisMonth && limit > 0) BudgetUse(limit, spentCents) else null
}

/** A month shows its bills still to come; a year counts to the end of the running month, like its other figures. */
private fun billSpan(
    inputs: ReportInputs,
    period: ReportPeriod,
): DateSpan {
    val lastDay = ReportPeriod.month(inputs.today).end
    val isRunning = period.showsMonths && lastDay in period.start..period.end
    return if (isRunning) DateSpan(period.start, lastDay) else period.span
}

/** Every due date of the active repeating bills inside [span], from the entry each was set on (R11). */
private fun dueBills(
    inputs: ReportInputs,
    span: DateSpan,
): List<DueBill> {
    val entries = inputs.all.associateBy { it.record.id }
    return inputs.sources.repeatRules
        .filter { it.isActive }
        .flatMap { rule -> dueDays(rule, entries, span).map { DueBill(it, rule, rule.homeCents(inputs, entries)) } }
        .sortedWith(compareBy({ it.day }, { it.rule.id.value }))
}

private fun dueDays(
    rule: RepeatRule,
    entries: Map<RecordId, DayedRecord>,
    span: DateSpan,
): List<LocalDate> {
    // A rule whose entry is gone is only known from its next due date on.
    val from = rule.sourceRecordId?.let { entries[it]?.day } ?: LocalDate.fromEpochDays(rule.nextDueEpochDay.toInt())
    val first = maxOf(from, span.start).toEpochDays().toLong() - 1
    val last = span.end.toEpochDays().toLong()
    return generateSequence(rule.nextAfter(first)) { rule.nextAfter(it) }
        .takeWhile { it <= last }
        .map { CivilDate.fromEpochDay(it) }
        .map { LocalDate(it.year, it.month, it.day) }
        .toList()
}

private fun RepeatRule.nextAfter(day: Long) = RepeatSchedule.nextAfter(frequency, anchorDay, anchorMonth, day)

private fun RepeatRule.homeCents(
    inputs: ReportInputs,
    entries: Map<RecordId, DayedRecord>,
): Long? {
    if (money.currency.code == inputs.sources.homeCurrency) return money.amount.valueInCents
    return sourceRecordId?.let { entries[it]?.homeCents }
}
