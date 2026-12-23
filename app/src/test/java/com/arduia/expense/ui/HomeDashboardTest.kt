package com.arduia.expense.ui

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

/** US-HOME-5 (REQ-HOME-2): the week chart on Home. */
class HomeDashboardTest {
    private fun at(
        day: Int,
        hour: Int = 12,
    ) = Calendar.getInstance(Locale.UK).apply {
        // Locale.UK starts the week on Monday, so May 23 2022 (a Monday) begins the week.
        firstDayOfWeek = Calendar.MONDAY
        set(2022, Calendar.MAY, day, hour, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun record(
        id: String,
        cents: Long,
        day: Int,
        hour: Int = 12,
        note: String? = null,
    ) = FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(cents), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(cents), CurrencyCode("USD")),
        categoryId = CategoryId("food"),
        type = RecordType.EXPENSE,
        note = note,
        recordedAtEpochMillis = at(day, hour).timeInMillis,
    )

    // Scenario 2 (FR2): last day of the month has no days remaining after today
    @Test
    fun daysRemaining_isZeroOnLastDay() {
        assertEquals(0, daysRemainingAfterToday(at(31)))
        assertEquals(6, daysRemainingAfterToday(at(25)))
    }

    // Scenario 9
    @Test
    fun week_marksTodayAndFutureDays_andScalesBars() {
        val records = listOf(record("m", 1_000, 23), record("w", 6_290, 25))
        val week = buildHomeWeek(records, "$", at(25))
        assertEquals(7, week.days.size)
        assertEquals(2, week.todayIndex)
        assertTrue(week.days[2].isToday)
        assertFalse(week.days[1].isFuture)
        assertTrue(week.days[3].isFuture)
        assertEquals(1f, week.days[2].barFraction)
        assertEquals("$72.90", week.weekTotalLabel)
    }

    // Scenario 10
    @Test
    fun week_dayTotalCountsExpenses_andEveryEntry() {
        val records =
            listOf(
                record("a", 1_240, 25, hour = 12),
                record("b", 4_200, 25, hour = 17),
                record("i", 5_000, 25, hour = 9).copy(type = RecordType.INCOME),
            )
        val today = buildHomeWeek(records, "$", at(25)).days[2]
        assertEquals(5_440L, today.totalCents)
        assertEquals(3, today.entryCount)
    }

    // REQ-HOME-2 C14, C18 / R14, R15
    @Test
    fun pastWeek_showsItsDaysAndTotals_andNoTodayOrFuture() {
        val records = listOf(record("p", 4_830, 18), record("q", 9_000, 20), record("t", 6_290, 25))
        val week = buildHomeWeek(records, "$", at(25), weekOffset = -1)

        assertEquals(-1, week.weekOffset)
        assertEquals("May 16 – 22", week.rangeLabel)
        assertEquals("$138.30", week.weekTotalLabel)
        assertEquals("$48.30", week.days[2].totalLabel)
        assertEquals(1, week.days[2].entryCount)
        assertTrue(week.days.none { it.isToday || it.isFuture })
    }

    // REQ-HOME-2 C17 / R14
    @Test
    fun oldestWeek_cannotGoPrevious() {
        val records = listOf(record("p", 4_830, 18), record("t", 6_290, 25))

        assertTrue(buildHomeWeek(records, "$", at(25)).canGoPrevious)
        assertFalse(buildHomeWeek(records, "$", at(25), weekOffset = -1).canGoPrevious)
        assertFalse(buildHomeWeek(emptyList(), "$", at(25)).canGoPrevious)
    }

    // REQ-HOME-2 R14: a range across two months names both
    @Test
    fun rangeLabel_acrossMonths_namesBothMonths() {
        val week = buildHomeWeek(listOf(record("p", 100, 2)), "$", at(2), weekOffset = -1)

        assertEquals("Apr 25 – May 1", week.rangeLabel)
    }

    // REQ-HOME-2 C26 / R12: the week is rebuilt from the records, so a deleted entry is gone
    @Test
    fun pastWeek_afterDelete_reflectsTheRemainingEntries() {
        val before = listOf(record("p", 4_830, 18), record("x", 1_000, 18))
        val after = before.filterNot { it.id.value == "x" }

        assertEquals("$58.30", buildHomeWeek(before, "$", at(25), weekOffset = -1).days[2].totalLabel)
        assertEquals("$48.30", buildHomeWeek(after, "$", at(25), weekOffset = -1).days[2].totalLabel)
    }

    // REQ-HOME-2 R18, C28: full → whole units → short form, rounded down
    @Test
    fun barValueLabels_shortenFromFullToShortForm() {
        assertEquals(listOf("$62.90", "$62"), barValueLabels(6_290, "$"))
        assertEquals(listOf("$8"), barValueLabels(800, "$"))
        assertEquals(listOf("$1,240.50", "$1,240", "$1.2K"), barValueLabels(124_050, "$"))
        assertEquals(
            listOf("$999,999,999.99", "$999,999,999", "$999.9M"),
            barValueLabels(99_999_999_999, "$"),
        )
        assertEquals(listOf("$2,000", "$2K"), barValueLabels(200_000, "$"))
        assertTrue(barValueLabels(0, "$").isEmpty())
    }

    // REQ-HOME-2 R16: every day carries its own date for long-press and Journal
    @Test
    fun week_daysCarryTheirStartOfDay() {
        val week = buildHomeWeek(emptyList(), "$", at(25), weekOffset = -1)

        assertEquals(at(18, hour = 0).timeInMillis, week.days[2].dayStartMillis)
    }
}
