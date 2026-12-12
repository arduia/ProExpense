package com.arduia.expense.ui.home

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.feature.logging.entry.toCopyEntryState
import com.arduia.expense.feature.logging.entry.toDueEntryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** REQ-PRD-1 R3 (Log again) and R4 (Due → Log) prefill the entry; nothing is saved here. */
class QuickLogPrefillTest {
    private val now = 1_765_000_000_000L

    private val coffee =
        FinanceRecord(
            id = RecordId("c1"),
            money = Money(Amount(450), CurrencyCode("USD")),
            homeCurrencyMoney = Money(Amount(450), CurrencyCode("USD")),
            categoryId = CategoryId("coffee"),
            type = RecordType.EXPENSE,
            note = "Flat white",
            recordedAtEpochMillis = now - 86_400_000L,
            link = RecordLink.ToEvent(EventId("trip")),
        )

    private fun rule(currency: String) =
        RepeatRule(
            id = RepeatRuleId("r1"),
            sourceRecordId = RecordId("rent"),
            money = Money(Amount(65_000), CurrencyCode(currency)),
            categoryId = CategoryId("home"),
            note = "Rent",
            frequency = RepeatFrequency.MONTHLY,
            anchorDay = 1,
            anchorMonth = null,
            nextDueEpochDay = 20_400L,
        )

    // C10: the copy keeps amount, category and note, is dated now and drops the event tag (D13).
    @Test
    fun logAgain_copiesTheEntryDatedNow_withoutItsTag() {
        val state = coffee.toCopyEntryState(now)
        assertEquals("4.50", state.rawAmount)
        assertEquals("coffee", state.selectedCategoryId)
        assertEquals("Flat white", state.note)
        assertEquals(now, state.recordedAtEpochMillis)
        assertNull(state.linkedTagId)
    }

    // R4: a home-currency bill keeps rate 1; a foreign one asks for today's rate (D14).
    @Test
    fun dueLog_prefillsTheBill_andAsksForTheRateOnlyWhenForeign() {
        val home = rule("USD").toDueEntryState(now, homeCurrencyCode = "USD")
        assertEquals("650", home.rawAmount)
        assertEquals("Rent", home.note)
        assertEquals(now, home.recordedAtEpochMillis)
        assertEquals("1", home.exchangeRateRaw)

        val foreign = rule("EUR").toDueEntryState(now, homeCurrencyCode = "USD")
        assertEquals("EUR", foreign.currencyCode)
        assertEquals("", foreign.exchangeRateRaw)
    }
}
