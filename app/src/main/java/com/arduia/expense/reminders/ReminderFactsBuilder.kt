package com.arduia.expense.reminders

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
import java.util.Calendar
import java.util.Locale

/** Turns stored loans, records and the budget into the facts the pure reminder policy needs (R18, R21). */
internal object ReminderFactsBuilder {
    fun build(
        now: Calendar,
        loans: List<Loan>,
        ledger: PersonLedger,
        records: List<FinanceRecord>,
        budgetCents: Long?,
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
        val monthStart =
            (now.clone() as Calendar).apply {
                startOfDay()
                set(Calendar.DAY_OF_MONTH, 1)
            }
        val monthEnd = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        val spent =
            records
                .filter {
                    it.countsAsPersonal() &&
                        it.type == RecordType.EXPENSE &&
                        it.recordedAtEpochMillis >= monthStart.timeInMillis &&
                        it.recordedAtEpochMillis < monthEnd.timeInMillis
                }.sumOf { it.homeCurrencyMoney.amount.valueInCents }
        val budget =
            budgetCents?.takeIf { it > 0 }?.let {
                BudgetFact(spent, it, now.monthKey())
            }
        val lastMonth = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val inLastMonth = lastMonth.timeInMillis until monthStart.timeInMillis
        val ended = MonthFact(lastMonth.monthKey(), records.any { it.recordedAtEpochMillis in inLastMonth })
        return ReminderFacts(now.timeInMillis, dayStart.timeInMillis, dayEnd.timeInMillis, loanFacts, budget, ended)
    }

    /** The month before the one of [now]. */
    fun endedMonth(now: Calendar): String =
        (now.clone() as Calendar)
            .apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -1)
            }.monthKey()

    private fun Calendar.monthKey() = "%04d-%02d".format(Locale.ROOT, get(Calendar.YEAR), get(Calendar.MONTH) + 1)

    private fun Calendar.startOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
