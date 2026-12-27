package com.arduia.expense.reminders

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.countsAsPersonal
import com.arduia.expense.feature.notifications.BudgetFact
import com.arduia.expense.feature.notifications.LoanFact
import com.arduia.expense.feature.notifications.MonthFact
import com.arduia.expense.feature.notifications.ReminderFacts
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.home.toLocalDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import java.util.Calendar

/** Turns stored loans, records and the budget into the facts the pure reminder policy needs (R18, R21). */
internal object ReminderFactsBuilder {
    fun build(
        now: Calendar,
        loans: List<Loan>,
        ledger: PersonLedger,
        records: List<FinanceRecord>,
        budgetCents: Long?,
        calendarStart: CalendarStart,
    ): ReminderFacts {
        val dayStart = (now.clone() as Calendar).apply { startOfDay() }
        val dayEnd = (dayStart.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val openLoanIds =
            ledger
                .people()
                .flatMap { it.items }
                .filter { it.source == LedgerSource.LOAN && it.isOpen }
                .map { it.sourceId }
                .toSet()
        val loanFacts =
            loans.map {
                val settled = it.id.value !in openLoanIds
                LoanFact(it.id.value, it.recordedAtEpochMillis, it.dueEpochMillis, settled)
            }
        val month = calendarStart.month(now.toLocalDate())
        val inMonth = month.millis(now)
        val spent =
            records
                .filter { it.countsAsPersonal() && it.type == RecordType.EXPENSE }
                .filter { it.recordedAtEpochMillis in inMonth }
                .sumOf { it.homeCurrencyMoney.amount.valueInCents }
        val budget =
            budgetCents
                ?.takeIf { it > 0 }
                ?.let { BudgetFact(spent, it, monthKey(month.start, calendarStart)) }
        val lastMonth = monthBefore(now, calendarStart)
        val inLastMonth = lastMonth.millis(now)
        val ended =
            MonthFact(monthKey(lastMonth.start, calendarStart), records.any { it.recordedAtEpochMillis in inLastMonth })
        return ReminderFacts(now.timeInMillis, dayStart.timeInMillis, dayEnd.timeInMillis, loanFacts, budget, ended)
    }

    /** The key of the month before the one of [now]. */
    fun endedMonth(
        now: Calendar,
        calendarStart: CalendarStart,
    ): String = monthKey(monthBefore(now, calendarStart).start, calendarStart)

    private fun monthBefore(
        now: Calendar,
        calendarStart: CalendarStart,
    ): DateSpan = calendarStart.month(calendarStart.month(now.toLocalDate()).start.minus(1, DateTimeUnit.DAY))

    /** "2026-05" for a month of the calendar, else its first day: "2026-05-15" (REQ-MORE-4 R13). */
    private fun monthKey(
        start: LocalDate,
        calendarStart: CalendarStart,
    ): String = if (calendarStart.isCalendarMonth) start.toString().take(YEAR_AND_MONTH) else start.toString()

    private fun DateSpan.millis(now: Calendar): LongRange {
        val zone = TimeZone.of(now.timeZone.id)
        val after = end.plus(1, DateTimeUnit.DAY)
        return start.atStartOfDayIn(zone).toEpochMilliseconds() until after.atStartOfDayIn(zone).toEpochMilliseconds()
    }

    private const val YEAR_AND_MONTH = 7

    private fun Calendar.startOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
