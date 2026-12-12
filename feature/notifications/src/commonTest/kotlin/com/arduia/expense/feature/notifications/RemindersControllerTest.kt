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

    private class FakeScheduler : ReminderScheduler {
        val calls = mutableListOf<Boolean>()

        override fun setScheduled(scheduled: Boolean) {
            calls += scheduled
        }
    }

    @Test
    fun `reminders are off by default and nothing is scheduled`() {
        val store = FakeStore()
        val controller = RemindersController(store, FakeScheduler())
        assertFalse(controller.isEnabled())
    }

    @Test
    fun `turning on stores the choice and schedules the daily check`() {
        val store = FakeStore()
        val scheduler = FakeScheduler()
        RemindersController(store, scheduler).setEnabled(true)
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
        RemindersController(store, scheduler).setEnabled(false)
        assertFalse(store.on)
        assertTrue(store.sent.isEmpty())
        assertEquals(listOf(false), scheduler.calls)
    }

    @Test
    fun `a check sends nothing while reminders are off or notifications are not permitted`() =
        runTest {
            val store = FakeStore()
            val controller = RemindersController(store, FakeScheduler())
            val facts = ReminderFacts(0, 0, 1, listOf(LoanFact("l", 0, null, false)), null)
            assertTrue(controller.pending(facts, permitted = true).isEmpty())
            store.on = true
            assertTrue(controller.pending(facts.copy(nowMillis = 40 * ReminderPolicy.DAY_MILLIS), permitted = false).isEmpty())
        }

    @Test
    fun `a check lists due reminders and records them as sent so the next check is quiet`() =
        runTest {
            val store = FakeStore().apply { on = true }
            val controller = RemindersController(store, FakeScheduler())
            val now = 40 * ReminderPolicy.DAY_MILLIS
            val facts = ReminderFacts(now, now, now + ReminderPolicy.DAY_MILLIS, listOf(LoanFact("l", 0, null, false)), null)
            val first = controller.pending(facts, permitted = true)
            assertEquals(listOf(ReminderKind.LOAN_30_DAYS), first.map { it.kind })
            controller.recordSent(first)
            assertTrue(controller.pending(facts, permitted = true).isEmpty())
        }
}
