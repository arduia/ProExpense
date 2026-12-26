package com.arduia.expense.feature.notifications

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// REQ-PRD-1 R22: Reminders switch, off by default, separate from push notifications, no network.
class RemindersControllerTest {
    private class FakeStore : ReminderStore {
        var on = false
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

    private class FakeMonths : MonthReadyStore {
        var on = false
        var checked: String? = null

        override fun isMonthReadyOn() = on

        override fun checkedMonth() = checked

        override fun setMonthReady(
            on: Boolean,
            checkedMonth: String?,
        ) {
            this.on = on
            checked = checkedMonth
        }
    }

    private class FakeScheduler : ReminderScheduler {
        val calls = mutableListOf<Boolean>()

        override fun setScheduled(scheduled: Boolean) {
            calls += scheduled
        }
    }

    @Test
    fun `reminders are off by default and nothing is scheduled`() {
        val store = FakeStore()
        val controller = RemindersController(store, FakeScheduler(), FakeMonths())
        assertFalse(controller.isEnabled())
    }

    @Test
    fun `turning on stores the choice and schedules the daily check`() {
        val store = FakeStore()
        val scheduler = FakeScheduler()
        RemindersController(store, scheduler, FakeMonths()).setEnabled(true)
        assertTrue(store.on)
        assertEquals(listOf(true), scheduler.calls)
    }

    @Test
    fun `turning off cancels the schedule and forgets what was sent`() {
        val store =
            FakeStore().apply {
                on = true
                sent += "loan30:l1"
            }
        val scheduler = FakeScheduler()
        RemindersController(store, scheduler, FakeMonths()).setEnabled(false)
        assertFalse(store.on)
        assertTrue(store.sent.isEmpty())
        assertEquals(listOf(false), scheduler.calls)
    }

    @Test
    fun `a check sends nothing while reminders are off or notifications are not permitted`() =
        runTest {
            val store = FakeStore()
            val controller = RemindersController(store, FakeScheduler(), FakeMonths())
            val facts = ReminderFacts(0, 0, 1, listOf(LoanFact("l", 0, null, false)), null)
            assertTrue(controller.pending(facts, permitted = true).isEmpty())
            store.on = true
            assertTrue(controller.pending(facts.copy(nowMillis = 40 * ReminderPolicy.DAY_MILLIS), permitted = false).isEmpty())
        }

    @Test
    fun `a check lists due reminders and records them as sent so the next check is quiet`() =
        runTest {
            val store = FakeStore().apply { on = true }
            val controller = RemindersController(store, FakeScheduler(), FakeMonths())
            val now = 40 * ReminderPolicy.DAY_MILLIS
            val facts = ReminderFacts(now, now, now + ReminderPolicy.DAY_MILLIS, listOf(LoanFact("l", 0, null, false)), null)
            val first = controller.pending(facts, permitted = true)
            assertEquals(listOf(ReminderKind.LOAN_30_DAYS), first.map { it.kind })
            controller.recordSent(first)
            assertTrue(controller.pending(facts, permitted = true).isEmpty())
        }

    // REQ-REP-2 R14: two switches, one daily check.
    @Test
    fun `the daily check runs until both switches are off`() {
        val scheduler = FakeScheduler()
        val controller = RemindersController(FakeStore(), scheduler, FakeMonths())
        controller.setMonthReady(true, "2026-05")
        controller.setEnabled(true)
        controller.setEnabled(false)
        assertTrue(controller.isNeeded)
        controller.setMonthReady(false, "2026-05")
        assertFalse(controller.isNeeded)
        assertEquals(listOf(true, true, true, false), scheduler.calls)
    }

    @Test
    fun `turning loan reminders off keeps what is known about months, and the other way round`() {
        val store = FakeStore().apply { sent += "loan30:l1" }
        val months = FakeMonths()
        val controller = RemindersController(store, FakeScheduler(), months)
        controller.setMonthReady(true, "2026-05")
        controller.setMonthReady(false, "2026-05")
        assertEquals(setOf("loan30:l1"), store.sent)
        controller.setMonthReady(true, "2026-05")
        controller.setEnabled(false)
        assertEquals("2026-05", months.checked)
        assertTrue(controller.isMonthReadyOn())
    }

    @Test
    fun `the month that was over when it was switched on is not announced`() {
        val months = FakeMonths()
        val controller = RemindersController(FakeStore(), FakeScheduler(), months)
        controller.setMonthReady(true, "2026-05")
        val facts = ReminderFacts(0, 0, 1, emptyList(), null, MonthFact("2026-05", hasEntries = true))
        assertTrue(controller.pending(facts, permitted = true).isEmpty())
        val next = facts.copy(endedMonth = MonthFact("2026-06", hasEntries = true))
        assertEquals(listOf(ReminderKind.MONTH_READY), controller.pending(next, permitted = true).map { it.kind })
    }

    // REQ-MORE-4 R13: moving the start of the month announces no month that was over already.
    @Test
    fun `a new month start marks the ended month as looked at only while the switch is on`() {
        val months = FakeMonths()
        val controller = RemindersController(FakeStore(), FakeScheduler(), months)
        controller.monthStartChanged("2026-04-15")
        assertFalse(months.on)
        assertEquals(null, months.checked)
        controller.setMonthReady(true, "2026-04")
        controller.monthStartChanged("2026-04-15")
        assertTrue(months.on)
        assertEquals("2026-04-15", months.checked)
    }
}
