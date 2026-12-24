package com.arduia.expense.reminders

import com.arduia.expense.feature.notifications.LoanFact
import com.arduia.expense.feature.notifications.MonthFact
import com.arduia.expense.feature.notifications.MonthReadyStore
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

    private class Months(
        private var isOn: Boolean = false,
        private var checked: String? = null,
    ) : MonthReadyStore {
        override fun isMonthReadyOn() = isOn

        override fun checkedMonth() = checked

        override fun setMonthReady(
            on: Boolean,
            checkedMonth: String?,
        ) {
            isOn = on
            checked = checkedMonth
        }
    }

    private var months = Months()
    private val facts =
        ReminderFacts(now, now - 1, now + day, listOf(LoanFact("d1", now - 30 * day, null, false)), null)

    private var today = facts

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
                months,
            ),
        loadFacts = { today },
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

    // REQ-REP-2 R14, C16: the reminders switch is off, and the month is still told, once.
    @Test
    fun `a month that ended with entries posts once, on the first check of the new one`() =
        runBlocking {
            val posted = mutableListOf<Reminder>()
            months = Months(isOn = true, checked = "2026-04")
            today = facts.copy(endedMonth = MonthFact("2026-05", hasEntries = true))
            val run = useCase(Store(on = false), posted = posted)
            assertEquals(listOf(ReminderKind.MONTH_READY), run().map { it.kind })
            assertTrue(run().isEmpty())
            today = facts.copy(endedMonth = MonthFact("2026-06", hasEntries = true))
            assertEquals(listOf("2026-06"), run().map { it.key })
        }

    // C17
    @Test
    fun `an empty month stays silent, even when entries are added to it later`() =
        runBlocking {
            val posted = mutableListOf<Reminder>()
            months = Months(isOn = true, checked = "2026-04")
            today = facts.copy(endedMonth = MonthFact("2026-05", hasEntries = false))
            val run = useCase(Store(on = false), posted = posted)
            run()
            today = facts.copy(endedMonth = MonthFact("2026-05", hasEntries = true))
            run()
            assertTrue(posted.isEmpty())
        }

    @Test
    fun `a check that may not notify leaves the month for later`() =
        runBlocking {
            val posted = mutableListOf<Reminder>()
            months = Months(isOn = true, checked = "2026-04")
            today = facts.copy(endedMonth = MonthFact("2026-05", hasEntries = true))
            useCase(Store(on = false), permitted = false, posted = posted)()
            assertEquals("2026-04", months.checkedMonth())
            assertTrue(posted.isEmpty())
        }
}
