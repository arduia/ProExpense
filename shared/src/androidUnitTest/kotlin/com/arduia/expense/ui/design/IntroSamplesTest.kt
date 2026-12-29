package com.arduia.expense.ui.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** US-ONB-1 Scenarios 10 and 11 (REQ-ONB-1 R29, R35; C27, C31): the sample amounts add up. */
class IntroSamplesTest {
    @Test
    fun c31_event_spentAndLeft_makeTheLimit() {
        val spent = IntroSamples.eventSpent.sumOf { it.second }
        assertEquals(IntroSamples.EVENT_LIMIT, spent + IntroSamples.EVENT_LEFT)
        assertEquals(38, IntroSamples.EVENT_USED_PERCENT)
    }

    @Test
    fun c31_day_entriesMakeTheTotal() {
        assertEquals(IntroSamples.DAY_TOTAL, IntroSamples.day.sumOf { it.third })
    }

    @Test
    fun c27_calendar_eachDayHasOneLevel_allInTheMonth() {
        val levels = with(IntroSamples) { listOf(daysWithoutSpending, daysMiddle, daysHigh) }
        assertEquals(levels.sumOf { it.size }, levels.flatten().toSet().size)
        assertTrue(levels.flatten().all { it in 1..IntroSamples.DAYS_IN_MONTH })
        assertTrue(levels.all { it.isNotEmpty() })
    }
}
