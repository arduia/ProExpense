package com.arduia.expense.feature.notifications

/** Persisted Reminders switch and what was already sent; readable without DI so a worker can use it. */
interface ReminderStore {
    fun isEnabled(): Boolean

    fun setEnabled(enabled: Boolean)

    fun sentMarkers(): Set<String>

    fun markSent(markers: Set<String>)

    fun clearSent()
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
)

/** Applies the Reminders switch and decides what a daily check sends — REQ-PRD-1 R18, R21, R22. */
class RemindersController(
    private val store: ReminderStore,
    private val scheduler: ReminderScheduler,
) {
    fun isEnabled(): Boolean = store.isEnabled()

    fun setEnabled(enabled: Boolean) {
        store.setEnabled(enabled)
        if (!enabled) store.clearSent()
        scheduler.setScheduled(enabled)
    }

    /** Nothing is due while the switch is off or the system will not show notifications. */
    fun pending(
        facts: ReminderFacts,
        permitted: Boolean,
    ): List<Reminder> =
        if (!store.isEnabled() || !permitted) {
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
}
