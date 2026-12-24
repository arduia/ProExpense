package com.arduia.expense.reminders

import com.arduia.expense.feature.notifications.Reminder
import com.arduia.expense.feature.notifications.ReminderFacts
import com.arduia.expense.feature.notifications.RemindersController

/**
 * One daily check: reads the facts, posts what is due, and records it so the same trigger never
 * repeats (REQ-PRD-1 R18, R21; REQ-PRD-2 R9). Platform pieces come in as lambdas so a test can drive it.
 */
class RunRemindersUseCase(
    private val controller: RemindersController,
    private val loadFacts: suspend () -> ReminderFacts,
    private val isPermitted: () -> Boolean,
    private val post: (Reminder) -> Unit,
) {
    /** The reminders posted by this run. */
    suspend operator fun invoke(): List<Reminder> {
        if (!controller.isNeeded || !isPermitted()) return emptyList()
        val facts = loadFacts()
        val due = controller.pending(facts, permitted = true)
        due.forEach(post)
        controller.recordSent(due)
        controller.recordChecked(facts)
        return due
    }
}
