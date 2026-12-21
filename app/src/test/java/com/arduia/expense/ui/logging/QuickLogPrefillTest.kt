package com.arduia.expense.ui.logging

import com.arduia.expense.feature.logging.entry.planEntryState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

// REQ-PLN-4 S8: an expense started from a plan opens in the plan's currency, today, with the item's cost and title.
class QuickLogPrefillTest {
    private val now =
        Calendar
            .getInstance()
            .apply { set(2026, Calendar.DECEMBER, 20, 14, 5, 0) }
            .timeInMillis

    @Test
    fun aForeignCurrencyPlanStartsInItsCurrencyAndAsksForTheRate() {
        val state = planEntryState("12.50", "Tickets", "THB", "USD", "travel", now)
        assertEquals("THB", state.currencyCode)
        assertEquals("USD", state.homeCurrencyCode)
        assertEquals("", state.exchangeRateRaw)
        assertEquals("12.50", state.rawAmount)
        assertEquals("Tickets", state.note)
        assertEquals("travel", state.selectedCategoryId)
        assertEquals(now, state.recordedAtEpochMillis)
        assertEquals("December 20, 2026", state.dateLabel)
        assertEquals("2:05 PM", state.timeLabel)
    }

    @Test
    fun aHomeCurrencyPlanNeedsNoRate() {
        val state = planEntryState("", "", "USD", "USD", "food", now)
        assertEquals("1", state.exchangeRateRaw)
    }
}
