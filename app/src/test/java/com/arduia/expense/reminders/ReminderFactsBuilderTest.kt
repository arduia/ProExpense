package com.arduia.expense.reminders

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.notifications.MonthFact
import com.arduia.expense.feature.notifications.ReminderFacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

// REQ-PRD-1 R18/R21: what the daily check reads from storage before the pure policy decides.
class ReminderFactsBuilderTest {
    private val firstOfMonth = CalendarStart(firstDayOfWeek = 1)
    private val usd = CurrencyCode("USD")
    private val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 12, 10, 30, 0) }

    private fun loan(
        id: String,
        settled: Boolean = false,
        due: Long? = null,
    ) = Loan(
        LoanId(id),
        "Aiko",
        Money(Amount(1000), usd),
        LoanDirection.OWED_TO_ME,
        dueEpochMillis = due,
        isSettled = settled,
        recordedAtEpochMillis = 1_000L,
    )

    private val noLedger = PersonLedger.build(emptyList(), emptyList(), emptyList())
    private val fromDay15 = CalendarStart(firstDayOfWeek = 1, monthDay = 15)

    private fun build(
        loans: List<Loan>,
        budget: Long?,
    ): ReminderFacts {
        val ledger = PersonLedger.build(emptyList(), loans, emptyList())
        return ReminderFactsBuilder.build(now, loans, ledger, emptyList(), budget, firstOfMonth)
    }

    @Test
    fun `an open loan is not settled and a settled one is`() {
        val facts = build(listOf(loan("open"), loan("done", settled = true)), budget = null)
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
                .build(now, emptyList(), noLedger, listOf(lunch), null, firstOfMonth)
                .endedMonth
        }
        assertEquals(MonthFact("2026-11", hasEntries = true), fact(Calendar.NOVEMBER, 30))
        assertEquals(MonthFact("2026-11", hasEntries = false), fact(Calendar.DECEMBER, 1))
        val endOfJanuary = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 31) }
        assertEquals("2025-12", ReminderFactsBuilder.endedMonth(endOfJanuary, firstOfMonth))
    }

    // REQ-MORE-4 R13, C14: the budget and the ended month follow the chosen day.
    @Test
    fun `a month from day 15 counts its own days and is named by its first`() {
        fun facts(day: Int): ReminderFacts {
            val at = (now.clone() as Calendar).apply { set(2026, Calendar.DECEMBER, day) }
            val spent =
                listOf(
                    entryOn(Calendar.NOVEMBER, 14),
                    entryOn(Calendar.NOVEMBER, 15),
                    entryOn(Calendar.DECEMBER, 14),
                )
            return ReminderFactsBuilder.build(at, emptyList(), noLedger, spent, 50_000, fromDay15)
        }
        assertEquals(2_000L, facts(day = 14).budget?.spentCents)
        assertEquals("2026-11-15", facts(day = 14).budget?.monthKey)
        assertEquals(MonthFact("2026-10-15", hasEntries = true), facts(day = 14).endedMonth)
        assertEquals(0L, facts(day = 15).budget?.spentCents)
        assertEquals(MonthFact("2026-11-15", hasEntries = true), facts(day = 15).endedMonth)
    }

    // REQ-MORE-4: a month that holds a clock change starts and ends at midnight, not an hour off.
    @Test
    fun `a clock change moves no entry to another month`() {
        val phone = TimeZone.getDefault()
        try {
            listOf("Europe/London", "America/New_York").forEach { zone ->
                TimeZone.setDefault(TimeZone.getTimeZone(zone))
                val at = Calendar.getInstance().apply { set(2026, Calendar.APRIL, 14, 12, 0, 0) }
                val edges =
                    listOf(
                        entryOn(Calendar.MARCH, 14, hour = 23),
                        entryOn(Calendar.MARCH, 15, hour = 0),
                        entryOn(Calendar.APRIL, 14, hour = 23),
                    )
                val facts = ReminderFactsBuilder.build(at, emptyList(), noLedger, edges, 50_000, fromDay15)
                assertEquals(zone, 2_000L, facts.budget?.spentCents)
            }
        } finally {
            TimeZone.setDefault(phone)
        }
    }

    private fun entryOn(
        month: Int,
        day: Int,
        hour: Int = 12,
    ): FinanceRecord {
        val at = Calendar.getInstance().apply { set(2026, month, day, hour, 30, 0) }.timeInMillis
        val cost = Money(Amount(1_000), usd)
        val id = RecordId("$month-$day-$hour")
        return FinanceRecord(id, cost, cost, CategoryId("food"), RecordType.EXPENSE, null, at)
    }
}
