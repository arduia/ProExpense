package com.arduia.expense.ui.design

import com.arduia.expense.ui.design.DateRangeField.End
import com.arduia.expense.ui.design.DateRangeField.Start
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// REQ-UI-4 R2–R5: which date a tap changes, and what it keeps.
class DateRangeSelectionTest {
    private fun jun(day: Int) = LocalDate(2024, 6, day)

    private val set = DateRangeSelection.of(DateSpan(jun(12), jun(18)))

    @Test
    fun r2_c12_opensOnTodayWithStartHighlighted() {
        val opened = DateRangeSelection.opening(initial = null, today = jun(5))

        assertEquals(DateRangeSelection(jun(5), null, Start), opened)
        assertEquals(DateSpan(jun(5), jun(5)), opened.span)
    }

    @Test
    fun r2_opensOnTheSavedDatesWithStartHighlighted() {
        assertEquals(set, DateRangeSelection.opening(DateSpan(jun(12), jun(18)), today = jun(5)))
        assertEquals(DateRangeSelection(jun(12), jun(18), Start), set)
    }

    @Test
    fun r2_firstTapChangesTheStartThenTheEndIsAsked() {
        val opened = DateRangeSelection.opening(null, today = jun(5))

        assertEquals(DateRangeSelection(jun(12), null, End), opened.tap(jun(12)))
        assertEquals(DateRangeSelection(jun(12), jun(18), End), opened.tap(jun(12)).tap(jun(18)))
    }

    @Test
    fun r2_highlightingAFieldClearsNothing() {
        assertEquals(set.span, set.highlight(End).span)
        assertEquals(set, set.highlight(End).highlight(Start))
    }

    @Test
    fun r3_c2_movingTheEndKeepsTheStart() {
        val moved = set.highlight(End).tap(jun(20))

        assertEquals(DateSpan(jun(12), jun(20)), moved.span)
        assertEquals(9, moved.span.days)
    }

    @Test
    fun r3_movingTheStartKeepsTheEnd() {
        assertEquals(DateSpan(jun(14), jun(18)), set.tap(jun(14)).span)
    }

    @Test
    fun r3_c3_startAfterTheEndAsksForTheEndAgain() {
        assertEquals(DateRangeSelection(jun(20), null, End), set.tap(jun(20)))
    }

    @Test
    fun r3_c4_endBeforeTheStartBecomesTheStart() {
        val startOnly = DateRangeSelection(jun(12), null, End)

        assertEquals(DateRangeSelection(jun(10), null, End), startOnly.tap(jun(10)))
        assertEquals(DateRangeSelection(jun(10), null, End), set.highlight(End).tap(jun(10)))
    }

    @Test
    fun r4_c5_tappingTheSameDayTwiceIsOneDay() {
        val oneDay = DateRangeSelection.opening(null, jun(5)).tap(jun(12)).tap(jun(12))

        assertEquals(DateSpan(jun(12), jun(12)), oneDay.span)
        assertEquals(1, oneDay.span.days)
    }

    @Test
    fun r4_aSavedOneDayRangeMovesAsOneDay() {
        assertEquals(DateSpan(jun(3), jun(3)), DateRangeSelection.of(DateSpan(jun(5), jun(5))).tap(jun(3)).span)
    }

    @Test
    fun r5_c7_daysCountBothEndsAcrossTheYear() {
        assertEquals(4, DateSpan(LocalDate(2024, 12, 30), LocalDate(2025, 1, 2)).days)
        assertEquals(366, DateSpan(LocalDate(2024, 1, 1), LocalDate(2024, 12, 31)).days)
    }

    @Test
    fun aSpanCannotEndBeforeItStarts() {
        assertFailsWith<IllegalArgumentException> { DateSpan(jun(2), jun(1)) }
    }
}
