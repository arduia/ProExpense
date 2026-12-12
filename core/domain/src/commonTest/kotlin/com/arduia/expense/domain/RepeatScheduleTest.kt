package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RepeatScheduleTest {
    private fun day(
        y: Int,
        m: Int,
        d: Int,
    ) = CivilDate(y, m, d).toEpochDay()

    @Test
    fun civilDate_roundTripsAcrossYearsAndEpoch() {
        assertEquals(0L, day(1970, 1, 1))
        assertEquals(CivilDate(2024, 2, 29), CivilDate.fromEpochDay(day(2024, 2, 29)))
        for (d in -800_000L..800_000L step 997) {
            assertEquals(d, CivilDate.fromEpochDay(d).toEpochDay())
        }
    }

    // R4: a monthly bill falls on the same day each month.
    @Test
    fun monthly_sameDayNextMonth() {
        assertEquals(day(2026, 1, 1), RepeatSchedule.nextAfter(RepeatFrequency.MONTHLY, 1, null, day(2025, 12, 1)))
        assertEquals(day(2026, 12, 15), RepeatSchedule.nextAfter(RepeatFrequency.MONTHLY, 15, null, day(2026, 12, 3)))
    }

    // R4: on the last day of a shorter month (Jan 31 → Feb 28/29 → Mar 31).
    @Test
    fun monthly_monthEndClampsAndRecovers() {
        val feb = RepeatSchedule.nextAfter(RepeatFrequency.MONTHLY, 31, null, day(2026, 1, 31))
        assertEquals(day(2026, 2, 28), feb)
        assertEquals(day(2026, 3, 31), RepeatSchedule.nextAfter(RepeatFrequency.MONTHLY, 31, null, feb))
        assertEquals(day(2028, 2, 29), RepeatSchedule.nextAfter(RepeatFrequency.MONTHLY, 30, null, day(2028, 1, 30)))
    }

    @Test
    fun yearly_feb29FallsOnFeb28InOtherYears() {
        assertEquals(day(2025, 2, 28), RepeatSchedule.nextAfter(RepeatFrequency.YEARLY, 29, 2, day(2024, 2, 29)))
        assertEquals(day(2028, 2, 29), RepeatSchedule.nextAfter(RepeatFrequency.YEARLY, 29, 2, day(2027, 2, 28)))
        assertEquals(day(2026, 12, 25), RepeatSchedule.nextAfter(RepeatFrequency.YEARLY, 25, 12, day(2026, 1, 1)))
    }

    @Test
    fun nextAfter_isStrictlyAfter() {
        val d = day(2026, 5, 10)
        assertTrue(RepeatSchedule.nextAfter(RepeatFrequency.MONTHLY, 10, null, d) > d)
    }
}

class DueItemsTest {
    private val usd = CurrencyCode("USD")

    private fun rule(
        id: String,
        next: Long,
        active: Boolean = true,
    ) = RepeatRule(
        id = RepeatRuleId(id),
        sourceRecordId = null,
        money = Money(Amount(1_000), usd),
        categoryId = CategoryId("home"),
        note = id,
        frequency = RepeatFrequency.MONTHLY,
        anchorDay = 1,
        anchorMonth = null,
        nextDueEpochDay = next,
        isActive = active,
    )

    // R5: only items due by today, oldest first; overdue marks dates before today.
    @Test
    fun from_filtersDueSortsOldestFirstAndMarksOverdue() {
        val items = DueItems.from(listOf(rule("b", 100), rule("future", 106), rule("a", 90), rule("stopped", 80, false)), 100)
        assertEquals(listOf("a", "b"), items.map { it.rule.id.value })
        assertEquals(listOf(true, false), items.map { it.overdue })
    }

    @Test
    fun from_noneDue_isEmpty() {
        assertEquals(emptyList(), DueItems.from(listOf(rule("x", 200)), 100))
    }

    @Test
    fun rule_yearlyNeedsMonth() {
        assertFailsWith<IllegalArgumentException> {
            rule("y", 1).copy(frequency = RepeatFrequency.YEARLY)
        }
    }
}

class BudgetAlertTest {
    // R21 / C18: nothing below 80%, warning 80–99%, used up from 100%.
    @Test
    fun from_thresholds() {
        assertEquals(BudgetAlert.NONE, BudgetAlert.from(7_999, 10_000))
        assertEquals(BudgetAlert.WARNING, BudgetAlert.from(8_000, 10_000))
        assertEquals(BudgetAlert.WARNING, BudgetAlert.from(9_999, 10_000))
        assertEquals(BudgetAlert.USED_UP, BudgetAlert.from(10_000, 10_000))
        assertEquals(BudgetAlert.USED_UP, BudgetAlert.from(91_200, 90_000))
    }

    @Test
    fun from_noBudget_isNone() {
        assertEquals(BudgetAlert.NONE, BudgetAlert.from(50_000, null))
        assertEquals(BudgetAlert.NONE, BudgetAlert.from(50_000, 0))
        assertEquals(85, BudgetAlert.percentUsed(8_500, 10_000))
    }
}
