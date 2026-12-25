package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PRD-2 R3, REQ-HOME-4 R26: one rule for "this loan is late", and the mark it gives a friend.
class LoanNudgeTest {
    private val usd = CurrencyCode("USD")
    private val day = LoanNudge.DAY_MILLIS
    private val now = 100 * day
    private val dayEnd = now + day

    private fun loan(
        name: String,
        at: Long,
        due: Long? = null,
        settled: Boolean = false,
    ) = Loan(
        LoanId("d-$name-$at"),
        name,
        Money(Amount(1_000), usd),
        LoanDirection.OWED_TO_ME,
        dueEpochMillis = due,
        isSettled = settled,
        recordedAtEpochMillis = at,
    )

    private fun ledger(vararg loans: Loan) = PersonLedger.build(emptyList(), loans.toList(), emptyList())

    private fun lateNames(vararg loans: Loan) = LoanNudge.late(ledger(*loans), now, dayEnd).map { it.personName }

    private fun mark(vararg loans: Loan) = LoanNudge.markFor(ledger(*loans).people().single(), now, now, dayEnd)

    @Test
    fun `a loan without a due date is late from day 30`() {
        assertEquals(listOf("Aiko"), lateNames(loan("Aiko", now - 30 * day)))
        assertEquals(emptyList(), lateNames(loan("Aiko", now - 29 * day)))
    }

    @Test
    fun `a loan with a due date is late once the due date is today or past`() {
        assertEquals(listOf("Sam"), lateNames(loan("Sam", now - day, due = now)))
        assertEquals(listOf("Sam"), lateNames(loan("Sam", now - day, due = now - 3 * day)))
        assertEquals(emptyList(), lateNames(loan("Sam", now - 60 * day, due = dayEnd + day)))
    }

    @Test
    fun `a settled loan is never late and the oldest late loan comes first`() {
        val done = loan("Done", now - 99 * day, settled = true)
        assertEquals(listOf("Old", "New"), lateNames(loan("New", now - 31 * day), loan("Old", now - 90 * day), done))
    }

    @Test
    fun `the mark says overdue before due today before waiting`() {
        val waiting = loan("Sam", now - 40 * day)
        val dueToday = loan("Sam", now - day, due = now)
        val overdue = loan("Sam", now - 2 * day, due = now - 1)
        assertEquals(LateMark.Waiting(now - 40 * day), mark(waiting, loan("Sam", now - 35 * day)))
        assertEquals(LateMark.DueToday, mark(waiting, dueToday))
        assertEquals(LateMark.Overdue, mark(waiting, dueToday, overdue))
    }

    @Test
    fun `no mark before a loan is late, once it is settled, or when you owe them more`() {
        assertNull(mark(loan("Sam", now - 29 * day)))
        assertNull(mark(loan("Sam", now - 40 * day, settled = true), loan("Sam", now)))
        val iOwe =
            loan("Sam", now).copy(
                id = LoanId("mine"),
                money = Money(Amount(2_000), usd),
                direction = LoanDirection.I_OWE,
            )
        assertNull(mark(loan("Sam", now - 40 * day), iOwe))
    }

    @Test
    fun `a loan you owe does not nudge`() {
        val owed = loan("Sam", now - 90 * day).copy(direction = LoanDirection.I_OWE)
        assertEquals(emptyList(), lateNames(owed))
    }

    @Test
    fun `isLate agrees with the same rule the worker uses`() {
        assertTrue(LoanNudge.isLate(0, null, 30 * day, 31 * day))
        assertFalse(LoanNudge.isLate(0, null, 30 * day - 1, 31 * day))
    }
}
