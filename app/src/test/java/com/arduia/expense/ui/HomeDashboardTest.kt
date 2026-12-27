package com.arduia.expense.ui

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.weekBarLabels
import com.arduia.expense.ui.preview.HOME_WEEK_OTHER
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** US-HOME-5 (REQ-HOME-2): the week chart on Home. */
class HomeDashboardTest {
    private val may = DateSpan(LocalDate(2022, 5, 1), LocalDate(2022, 5, 31))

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
        assertEquals(0, daysRemainingAfterToday(LocalDate(2022, 5, 31), may))
        assertEquals(6, daysRemainingAfterToday(LocalDate(2022, 5, 25), may))
    }

    // REQ-MORE-4: a clock change inside the month or the week moves no entry over its edge.
    @Test
    fun monthAndWeek_overAClockChange_startAtMidnight() {
        val phone = TimeZone.getDefault()
        try {
            listOf("Europe/London", "America/New_York").forEach { zone ->
                TimeZone.setDefault(TimeZone.getTimeZone(zone))
                // The clocks move on Mar 27 in London, on Mar 13 in New York.
                val changeDay = if (zone == "Europe/London") 27 else 13

                fun march(
                    day: Int,
                    hour: Int,
                ) = at(day, hour).apply { set(Calendar.MONTH, Calendar.MARCH) }

                fun spent(
                    day: Int,
                    hour: Int,
                ) = record("$day-$hour", 100, day).copy(recordedAtEpochMillis = march(day, hour).timeInMillis)
                val now = march(changeDay, 12).apply { firstDayOfWeek = Calendar.SUNDAY }
                val edges =
                    listOf(spent(changeDay - 1, 23), spent(changeDay, 0), spent(changeDay, 23), spent(changeDay + 1, 0))

                val oneDay = LocalDate(2022, 3, changeDay)
                assertEquals(zone, 200L, monthExpenseCents(edges, now, DateSpan(oneDay, oneDay)))
                val week = buildHomeWeek(edges, "$", now)
                assertEquals(zone, listOf(2, 1, 0, 0, 0, 0, 0), week.days.map { it.entryCount })
            }
        } finally {
            TimeZone.setDefault(phone)
        }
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
        assertEquals("May 16–22", week.rangeLabel)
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

    // REQ-HOME-5 R3: whole units to the nearest, "<$1" under one, then a short form rounded down
    @Test
    fun barLabels_areWholeUnits_thenShort() {
        assertEquals(listOf("$63"), weekBarLabels(6_290, "$"))
        assertEquals(listOf("$36"), weekBarLabels(3_550, "$"))
        assertEquals(listOf("<$1"), weekBarLabels(40, "$"))
        assertEquals(listOf("$1,241", "$1.2K"), weekBarLabels(124_050, "$"))
        assertEquals(listOf("$999,999,999", "$999.9M").last(), weekBarLabels(99_999_999_999, "$").last())
        assertTrue(weekBarLabels(0, "$").isEmpty())
    }

    // REQ-HOME-5 R1, R2: average over elapsed days; change from the same days of the week before
    @Test
    fun week_averageAndChange_useTheDaysSoFar() {
        val records = listOf(record("last", 9_000, 17), record("late", 5_000, 21), record("now", 7_680, 24))
        val week = buildHomeWeek(records, "$", at(26))
        assertEquals(1_920L, week.averageCents)
        assertEquals(-1_320L, week.changeCents)
    }

    // REQ-HOME-5 R2: nothing to compare with before the first entry
    @Test
    fun week_withNothingBefore_hasNoChange() {
        assertNull(buildHomeWeek(listOf(record("a", 1_200, 23)), "$", at(23)).changeCents)
    }

    // REQ-HOME-5 R5: the user's own "Other" and uncategorised entries stay in the last cell
    @Test
    fun week_otherCategories_areAlwaysInOther() {
        val records =
            listOf(
                record("a", 900, 23).copy(categoryId = CategoryId("mine")),
                record("b", 100, 23),
                record("c", 500, 23).copy(categoryId = CategoryId("uncategorized")),
            )
        val week = buildHomeWeek(records, "$", at(25), categoryNames = mapOf("mine" to "Other", "food" to "Food"))
        assertEquals(listOf("food", HOME_WEEK_OTHER), week.categories.map { it.id })
        assertEquals(1_400L, week.categories.last().totalCents)
    }

    // REQ-HOME-5 R16: the menu lists every week back to the first entry's, with its total
    @Test
    fun week_menuListsWeeksBackToTheFirstEntry() {
        val week = buildHomeWeek(listOf(record("a", 700, 3), record("b", 100, 24)), "$", at(25))
        assertEquals(listOf(0, -1, -2, -3), week.weeks.map { it.offset })
        assertEquals(listOf("$1", "$0", "$0", "$7"), week.weeks.map { it.totalLabel })
    }

    // REQ-HOME-5 R15: the biggest entry of a category, named by its note
    @Test
    fun week_biggestEntry_isNamedByNoteElseCategory() {
        val records = listOf(record("a", 900, 23, note = "Dinner"), record("b", 100, 24))
        val biggest = buildHomeWeek(records, "$", at(25)).categories.single().biggest
        assertEquals("a", biggest.recordId)
        assertEquals("Dinner", biggest.title)
    }

    // REQ-HOME-2 R16: every day carries its own date for long-press and Journal
    @Test
    fun week_daysCarryTheirStartOfDay() {
        val week = buildHomeWeek(emptyList(), "$", at(25), weekOffset = -1)

        assertEquals(at(18, hour = 0).timeInMillis, week.days[2].dayStartMillis)
    }
}
