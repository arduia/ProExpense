package com.arduia.expense.feature.notifications

import com.arduia.expense.domain.LoanNudge

data class LoanFact(
    val id: String,
    val recordedAtMillis: Long,
    val dueAtMillis: Long?,
    val settled: Boolean,
)

data class BudgetFact(
    val spentCents: Long,
    val budgetCents: Long,
    val monthKey: String,
)

/** The month before this one: "2026-05", or "2026-05-15" when months start on another day than the 1st. */
data class MonthFact(
    val monthKey: String,
    val hasEntries: Boolean,
)

enum class ReminderKind { LOAN_30_DAYS, LOAN_DUE_TODAY, BUDGET_CLOSE, BUDGET_USED_UP, MONTH_READY }

/** [marks] are the markers recorded once it is sent, so the same trigger never repeats. */
data class Reminder(
    val kind: ReminderKind,
    val key: String,
    val marks: Set<String>,
)

/** Which local reminders are due now — REQ-PRD-1 R18 and R21. Pure: callers pass the facts and the sent markers. */
object ReminderPolicy {
    const val DAY_MILLIS = 86_400_000L
    private const val CLOSE_PERCENT = 80L
    private const val FULL_PERCENT = 100L

    @Suppress("LongParameterList")
    fun due(
        nowMillis: Long,
        dayStartMillis: Long,
        dayEndMillis: Long,
        loans: List<LoanFact>,
        budget: BudgetFact?,
        alreadySent: Set<String>,
    ): List<Reminder> =
        loans.flatMap { loanReminders(it, nowMillis, dayStartMillis, dayEndMillis, alreadySent) } +
            listOfNotNull(budget?.let { budgetReminder(it, alreadySent) })

    /** REQ-REP-2 R14: once for a month that has entries. It keeps its own memory, so it carries no marks. */
    fun monthReady(
        month: MonthFact,
        checkedMonth: String?,
    ): Reminder? =
        if (month.hasEntries && month.monthKey != checkedMonth) {
            Reminder(ReminderKind.MONTH_READY, month.monthKey, marks = emptySet())
        } else {
            null
        }

    private fun loanReminders(
        loan: LoanFact,
        nowMillis: Long,
        dayStartMillis: Long,
        dayEndMillis: Long,
        sent: Set<String>,
    ): List<Reminder> {
        if (loan.settled) return emptyList()
        val dueAt = loan.dueAtMillis
        val old = dueAt == null && nowMillis - loan.recordedAtMillis >= LoanNudge.DAYS * DAY_MILLIS
        val today = dueAt != null && dueAt >= dayStartMillis && dueAt < dayEndMillis
        return listOfNotNull(
            reminder(ReminderKind.LOAN_30_DAYS, "loan30:${loan.id}", old, sent),
            reminder(ReminderKind.LOAN_DUE_TODAY, "loanDue:${loan.id}", today, sent),
        )
    }

    private fun reminder(
        kind: ReminderKind,
        key: String,
        applies: Boolean,
        sent: Set<String>,
    ): Reminder? = if (applies && key !in sent) Reminder(kind, key, setOf(key)) else null

    private fun budgetReminder(
        budget: BudgetFact,
        sent: Set<String>,
    ): Reminder? {
        if (budget.budgetCents <= 0) return null
        val close = "budget80:${budget.monthKey}"
        val full = "budget100:${budget.monthKey}"
        val percentTimes = budget.spentCents * FULL_PERCENT
        return when {
            percentTimes >= budget.budgetCents * FULL_PERCENT && full !in sent ->
                Reminder(ReminderKind.BUDGET_USED_UP, full, setOf(close, full))
            percentTimes >= budget.budgetCents * CLOSE_PERCENT &&
                percentTimes < budget.budgetCents * FULL_PERCENT &&
                close !in sent -> Reminder(ReminderKind.BUDGET_CLOSE, close, setOf(close))
            else -> null
        }
    }
}
