package com.arduia.expense.reminders

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.DebtId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.notifications.MonthFact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

// REQ-PRD-1 R18/R21: what the daily check reads from storage before the pure policy decides.
class ReminderFactsBuilderTest {
    private val usd = CurrencyCode("USD")
    private val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 12, 10, 30, 0) }

    private fun debt(
        id: String,
        settled: Boolean = false,
        due: Long? = null,
    ) = Debt(
        DebtId(id),
        "Aiko",
        Money(Amount(1000), usd),
        DebtDirection.OWED_TO_ME,
        dueEpochMillis = due,
        isSettled = settled,
        recordedAtEpochMillis = 1_000L,
    )

    private fun build(
        debts: List<Debt>,
        budget: Long?,
    ) = ReminderFactsBuilder.build(now, debts, PersonLedger.build(emptyList(), debts, emptyList()), emptyList(), budget)

    @Test
    fun `an open loan is not settled and a settled one is`() {
        val facts = build(listOf(debt("open"), debt("done", settled = true)), budget = null)
        assertFalse(facts.loans.first { it.id == "open" }.settled)
        assertTrue(facts.loans.first { it.id == "done" }.settled)
    }

    @Test
    fun `today spans local midnight to midnight`() {
        val facts = build(emptyList(), budget = null)
        assertEquals(24 * 60 * 60 * 1000L, facts.dayEndMillis - facts.dayStartMillis)
        assertTrue(facts.nowMillis in facts.dayStartMillis until facts.dayEndMillis)
    }

    @Test
    fun `no budget or a zero budget gives no budget fact`() {
        assertNull(build(emptyList(), budget = null).budget)
        assertNull(build(emptyList(), budget = 0).budget)
    }

    @Test
    fun `the budget fact carries the month key`() {
        assertEquals("2026-12", build(emptyList(), budget = 50_000).budget?.monthKey)
    }

    // REQ-REP-2 R14: any entry of the month before counts, and only of that month.
    @Test
    fun `the ended month knows whether it has entries`() {
        fun fact(
            month: Int,
            day: Int,
        ): MonthFact? {
            val at = (now.clone() as Calendar).apply { set(2026, month, day) }.timeInMillis
            val cost = Money(Amount(1_000), usd)
            val lunch = FinanceRecord(RecordId("r"), cost, cost, CategoryId("food"), RecordType.EXPENSE, null, at)
            return ReminderFactsBuilder
                .build(now, emptyList(), PersonLedger.build(emptyList(), emptyList(), emptyList()), listOf(lunch), null)
                .endedMonth
        }
        assertEquals(MonthFact("2026-11", hasEntries = true), fact(Calendar.NOVEMBER, 30))
        assertEquals(MonthFact("2026-11", hasEntries = false), fact(Calendar.DECEMBER, 1))
        val endOfJanuary = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 31) }
        assertEquals("2025-12", ReminderFactsBuilder.endedMonth(endOfJanuary))
    }
}
