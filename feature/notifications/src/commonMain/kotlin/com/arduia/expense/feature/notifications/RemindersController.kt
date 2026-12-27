package com.arduia.expense.feature.notifications

/** Persisted Reminders switch and what was already sent; readable without DI so a worker can use it. */
interface ReminderStore {
    fun isEnabled(): Boolean

    fun setEnabled(enabled: Boolean)

    fun sentMarkers(): Set<String>

    fun markSent(markers: Set<String>)

    fun clearSent()
}

/** The "month is ready" switch of Reports: its own choice and its own memory (REQ-REP-2 R14). */
interface MonthReadyStore {
    fun isMonthReadyOn(): Boolean

    /** The key of the last month that was looked at; see [MonthFact]. */
    fun checkedMonth(): String?

    fun setMonthReady(
        on: Boolean,
        checkedMonth: String?,
    )
}

/** Schedules or cancels the daily local check (WorkManager on Android). No network is involved. */
interface ReminderScheduler {
    fun setScheduled(scheduled: Boolean)
}

data class ReminderFacts(
    val nowMillis: Long,
    val dayStartMillis: Long,
    val dayEndMillis: Long,
    val loans: List<LoanFact>,
    val budget: BudgetFact?,
    val endedMonth: MonthFact? = null,
)

/** Applies both reminder switches and decides what a daily check sends — REQ-PRD-1 R18, R21, R22. */
class RemindersController(
    private val store: ReminderStore,
    private val scheduler: ReminderScheduler,
    private val months: MonthReadyStore,
) {
    fun isEnabled(): Boolean = store.isEnabled()

    fun setEnabled(enabled: Boolean) {
        store.setEnabled(enabled)
        if (!enabled) store.clearSent()
        schedule()
    }

    fun isMonthReadyOn(): Boolean = months.isMonthReadyOn()

    /** [endedMonth] is over already when the switch goes on, so the first word comes with the next one. */
    fun setMonthReady(
        on: Boolean,
        endedMonth: String,
    ) {
        months.setMonthReady(on, endedMonth.takeIf { on })
        schedule()
    }

    /** The user moved the start of the month: [endedMonth], over already, is never announced (REQ-MORE-4 R13). */
    fun monthStartChanged(endedMonth: String) {
        if (isMonthReadyOn()) months.setMonthReady(true, endedMonth)
    }

    /** Whether the daily check has anything to look for. */
    val isNeeded: Boolean get() = isEnabled() || isMonthReadyOn()

    /** Both switches share one daily check, so it stops only when neither needs it. */
    private fun schedule() = scheduler.setScheduled(isNeeded)

    /** Nothing is due while the switch is off or the system will not show notifications. */
    fun pending(
        facts: ReminderFacts,
        permitted: Boolean,
    ): List<Reminder> = if (permitted) listOfNotNull(monthReady(facts)) + loansAndBudget(facts) else emptyList()

    private fun monthReady(facts: ReminderFacts): Reminder? =
        facts.endedMonth?.takeIf { isMonthReadyOn() }?.let { ReminderPolicy.monthReady(it, months.checkedMonth()) }

    private fun loansAndBudget(facts: ReminderFacts): List<Reminder> =
        if (!store.isEnabled()) {
            emptyList()
        } else {
            ReminderPolicy.due(
                facts.nowMillis,
                facts.dayStartMillis,
                facts.dayEndMillis,
                facts.loans,
                facts.budget,
                store.sentMarkers(),
            )
        }

    fun recordSent(reminders: List<Reminder>) {
        store.markSent(reminders.flatMap { it.marks }.toSet())
    }

    /** A month is looked at once, with entries or without: later ones added to it never announce it. */
    fun recordChecked(facts: ReminderFacts) {
        if (isMonthReadyOn()) facts.endedMonth?.let { months.setMonthReady(true, it.monthKey) }
    }
}
