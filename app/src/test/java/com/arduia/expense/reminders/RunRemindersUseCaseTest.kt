package com.arduia.expense.reminders

import com.arduia.expense.feature.notifications.LoanFact
import com.arduia.expense.feature.notifications.Reminder
import com.arduia.expense.feature.notifications.ReminderFacts
import com.arduia.expense.feature.notifications.ReminderKind
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.ReminderStore
import com.arduia.expense.feature.notifications.RemindersController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// REQ-PRD-2 R9 / C12; REQ-PRD-1 R18: the daily check posts a due loan once and never repeats it.
class RunRemindersUseCaseTest {
    private val day = 86_400_000L
    private val now = 100 * day

    private class Store(
        private var on: Boolean = true,
    ) : ReminderStore {
        val sent = mutableSetOf<String>()

        override fun isEnabled() = on

        override fun setEnabled(enabled: Boolean) {
            on = enabled
        }

        override fun sentMarkers(): Set<String> = sent

        override fun markSent(markers: Set<String>) {
            sent += markers
        }

        override fun clearSent() = sent.clear()
    }

    private val facts =
        ReminderFacts(now, now - 1, now + day, listOf(LoanFact("d1", now - 30 * day, null, false)), null)

    private fun useCase(
        store: Store,
        permitted: Boolean = true,
        posted: MutableList<Reminder>,
    ) = RunRemindersUseCase(
        controller =
            RemindersController(
                store,
                object : ReminderScheduler {
                    override fun setScheduled(scheduled: Boolean) = Unit
                },
            ),
        loadFacts = { facts },
        isPermitted = { permitted },
        post = { posted += it },
    )

    @Test
    fun `a loan 30 days old posts once and a second run posts nothing`() =
        runBlocking {
            val posted = mutableListOf<Reminder>()
            val run = useCase(Store(), posted = posted)
            assertEquals(listOf(ReminderKind.LOAN_30_DAYS), run().map { it.kind })
            assertTrue(run().isEmpty())
            assertEquals(1, posted.size)
        }

    @Test
    fun `nothing posts while the switch is off or notifications are blocked`() =
        runBlocking {
            val posted = mutableListOf<Reminder>()
            assertTrue(useCase(Store(on = false), posted = posted)().isEmpty())
            assertTrue(useCase(Store(), permitted = false, posted = posted)().isEmpty())
            assertTrue(posted.isEmpty())
        }
}
