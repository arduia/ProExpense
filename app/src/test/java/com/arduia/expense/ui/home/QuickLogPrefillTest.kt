package com.arduia.expense.ui.home

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.MakerSignature
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.domain.TaxCalculator
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.entry.toCopyEntryState
import com.arduia.expense.feature.logging.entry.toDueEntryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
            link = RecordLink.ToPlan(PlanId("trip")),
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

    // REQ-LOG-2: the tax belongs to the receipt it was read from, so a copy starts without one.
    @Test
    fun logAgain_leavesTheTaxBehind() {
        val taxed = coffee.copy(tax = TaxCalculator.included(coffee.money, TaxPercent(800)))
        assertNotNull(taxed.tax)
        assertNull(taxed.toCopyEntryState(now).tax)
    }

    // REQ-SYNC-3 C18: the due date names the entry, so the same bill logged on two phones is one.
    @Test
    fun dueLog_carriesTheIdOfItsDueDate_andACopyDoesNot() {
        val rent = rule("USD")
        val expected = MakerSignature.bill(rent.id, 20_400L).value
        assertEquals(expected, rent.toDueEntryState(now, "USD").recordId)
        assertEquals(expected, rent.toDueEntryState(now + 5_000, "EUR").recordId)
        assertNull(coffee.toCopyEntryState(now).recordId)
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

    // REQ-HIS-3 C19: the rate of a weak currency survives, so saving again gives the stored home value.
    @Test
    fun logAgain_keepsTheRateOfAWeakCurrency() {
        val state = foreign(cents = 5_000_000, home = 305).toCopyEntryState(now)
        assertEquals("0.000061", state.exchangeRateRaw)
        assertEquals("1.08", foreign(cents = 4500, home = 4860).toCopyEntryState(now).exchangeRateRaw)
    }

    // A foreign entry with no home value asks for the rate instead of assuming 1.
    @Test
    fun logAgain_asksForARateThatWasNeverRecorded() {
        assertEquals("", foreign(cents = 4500, home = 0).toCopyEntryState(now).exchangeRateRaw)
        assertEquals("1", coffee.toCopyEntryState(now).exchangeRateRaw)
    }

    private fun foreign(
        cents: Long,
        home: Long,
    ) = coffee.copy(
        money = Money(Amount(cents), CurrencyCode("IDR")),
        homeCurrencyMoney = Money(Amount(home), CurrencyCode("USD")),
    )
}
