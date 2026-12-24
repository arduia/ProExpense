package com.arduia.expense.feature.reports

import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.LocalDate

/** The one place a period's figures are worked out; the page, a tapped day and the file all read its result. */
object ReportBuilder {
    fun build(
        inputs: ReportInputs,
        period: ReportPeriod,
    ): Report {
        val entries = inputs.personal.within(period.span)
        return Report(
            period = period,
            today = inputs.today,
            homeCurrency = inputs.sources.homeCurrency,
            spending = spendingPart(inputs, period),
            money = moneyPart(inputs, period),
            people = peoplePart(inputs, period),
            plans = plansPart(inputs, period),
            year = yearPart(inputs, period),
            entries = entries,
        )
    }

    private fun yearPart(
        inputs: ReportInputs,
        period: ReportPeriod,
    ): YearPart {
        val year = ReportPeriod.year(period.end.year)
        val total = inputs.expenses(year.span).sumOf { it.homeCents }
        val months = year.soFar(inputs.today).end.monthNumber
        return YearPart(period.end.year, total, total.dividedBy(months), isFinished = !year.isUnfinished(inputs.today))
    }
}

internal val DayedRecord.homeCents: Long get() = record.homeCurrencyMoney.amount.valueInCents

internal fun List<DayedRecord>.within(span: DateSpan): List<DayedRecord> = filter { it.day in span.start..span.end }

internal fun ReportInputs.expenses(span: DateSpan): List<DayedRecord> =
    personal.within(span).filter { it.record.type == RecordType.EXPENSE }

/** The tile a day belongs to: itself, or the first of its month when the calendar shows months. */
internal fun ReportPeriod.tileOf(day: LocalDate): LocalDate = if (showsMonths) LocalDate(day.year, day.monthNumber, 1) else day

/** Rounded half up, for amounts that are never negative. */
internal fun Long.dividedBy(parts: Int): Long = if (parts <= 0) 0L else (this + parts / 2) / parts
