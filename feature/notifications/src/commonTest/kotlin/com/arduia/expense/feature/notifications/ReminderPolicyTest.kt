package com.arduia.expense.feature.notifications

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-PRD-1 R18 (loan nudges), R21 (budget thresholds); US-NOTIF-2 scenarios.
class ReminderPolicyTest {
    private val day = ReminderPolicy.DAY_MILLIS
    private val now = 100 * day
    private val dayStart = now
    private val dayEnd = now + day

    private fun due(
        loans: List<LoanFact> = emptyList(),
        budget: BudgetFact? = null,
        sent: Set<String> = emptySet(),
    ) = ReminderPolicy.due(now, dayStart, dayEnd, loans, budget, sent)

    private fun loan(
        id: String = "l1",
        ageDays: Long = 0,
        dueAt: Long? = null,
        settled: Boolean = false,
    ) = LoanFact(id, recordedAtMillis = now - ageDays * day, dueAtMillis = dueAt, settled = settled)

    private fun budget(
        spent: Long,
        total: Long = 1000,
    ) = BudgetFact(spentCents = spent, budgetCents = total, monthKey = "2026-12")

    @Test
    fun `a loan with no due date reminds once it is 30 days old`() {
        assertEquals(listOf(ReminderKind.LOAN_30_DAYS), due(listOf(loan(ageDays = 30))).map { it.kind })
        assertTrue(due(listOf(loan(ageDays = 29))).isEmpty())
    }

    @Test
    fun `a loan with a due date never gets the 30 day nudge`() {
        assertTrue(due(listOf(loan(ageDays = 40, dueAt = now + 5 * day))).isEmpty())
    }

    @Test
    fun `a loan reaching its due date reminds on that day only`() {
        val reminders = due(listOf(loan(dueAt = now + 3600_000)))
        assertEquals(listOf(ReminderKind.LOAN_DUE_TODAY), reminders.map { it.kind })
        assertTrue(due(listOf(loan(dueAt = dayEnd + 1))).isEmpty())
        assertTrue(due(listOf(loan(dueAt = dayStart - 1))).isEmpty())
    }

    @Test
    fun `a settled loan never reminds`() {
        assertTrue(due(listOf(loan(ageDays = 60, settled = true), loan("l2", dueAt = now, settled = true))).isEmpty())
    }

    @Test
    fun `one reminder per loan per trigger`() {
        val first = due(listOf(loan(ageDays = 31))).single()
        assertTrue(due(listOf(loan(ageDays = 31)), sent = first.marks).isEmpty())
    }

    @Test
    fun `budget is silent below 80 percent`() {
        assertTrue(due(budget = budget(spent = 799)).isEmpty())
    }

    @Test
    fun `budget warns from 80 percent and is used up from 100 percent`() {
        assertEquals(ReminderKind.BUDGET_CLOSE, due(budget = budget(800)).single().kind)
        assertEquals(ReminderKind.BUDGET_USED_UP, due(budget = budget(1000)).single().kind)
        assertEquals(ReminderKind.BUDGET_USED_UP, due(budget = budget(1500)).single().kind)
    }

    @Test
    fun `each budget threshold fires once per month`() {
        val close = due(budget = budget(850)).single()
        assertTrue(due(budget = budget(850), sent = close.marks).isEmpty())
        val used = due(budget = budget(1100), sent = close.marks).single()
        assertEquals(ReminderKind.BUDGET_USED_UP, used.kind)
        assertTrue(due(budget = budget(1100), sent = close.marks + used.marks).isEmpty())
    }

    @Test
    fun `jumping straight past 100 percent sends only used up and never the close warning later`() {
        val used = due(budget = budget(1200)).single()
        assertTrue(due(budget = budget(1200), sent = used.marks).isEmpty())
    }

    @Test
    fun `a new month starts fresh`() {
        val oldMonth = due(budget = budget(900)).single()
        val nextMonth = BudgetFact(900, 1000, "2027-01")
        assertEquals(1, ReminderPolicy.due(now, dayStart, dayEnd, emptyList(), nextMonth, oldMonth.marks).size)
    }

    @Test
    fun `no budget set or a zero budget sends nothing`() {
        assertTrue(due(budget = null).isEmpty())
        assertTrue(due(budget = budget(500, total = 0)).isEmpty())
    }
}
