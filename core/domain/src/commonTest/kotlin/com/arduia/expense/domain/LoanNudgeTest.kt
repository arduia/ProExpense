package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PRD-2 R3 (C3–C5): one rule for "this loan is late".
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
    ) = Debt(
        DebtId("d-$name-$at"),
        name,
        Money(Amount(1_000), usd),
        DebtDirection.OWED_TO_ME,
        dueEpochMillis = due,
        isSettled = settled,
        recordedAtEpochMillis = at,
    )

    private fun of(vararg debts: Debt) = LoanNudge.of(PersonLedger.build(emptyList(), debts.toList(), emptyList()), now, dayEnd)

    @Test
    fun `a loan without a due date is late from day 30`() {
        assertEquals("Aiko", of(loan("Aiko", now - 30 * day))!!.first.personName)
        assertNull(of(loan("Aiko", now - 29 * day)))
    }

    @Test
    fun `a loan with a due date is late once the due date is today or past`() {
        assertEquals("Sam", of(loan("Sam", now - day, due = now))!!.first.personName)
        assertEquals("Sam", of(loan("Sam", now - day, due = now - 3 * day))!!.first.personName)
        assertNull(of(loan("Sam", now - 60 * day, due = dayEnd + day)))
    }

    @Test
    fun `a settled loan never nudges and the oldest late loan comes first with a count of the rest`() {
        val result = of(loan("New", now - 31 * day), loan("Old", now - 90 * day), loan("Done", now - 99 * day, settled = true))!!
        assertEquals("Old", result.first.personName)
        assertEquals(1, result.others)
        assertNull(of(loan("Done", now - 99 * day, settled = true)))
    }

    @Test
    fun `a loan you owe does not nudge`() {
        val owed = loan("Sam", now - 90 * day).copy(direction = DebtDirection.I_OWE)
        assertNull(of(owed))
    }

    @Test
    fun `isLate agrees with the same rule the worker uses`() {
        assertTrue(LoanNudge.isLate(0, null, 30 * day, 31 * day))
        assertFalse(LoanNudge.isLate(0, null, 30 * day - 1, 31 * day))
    }
}
