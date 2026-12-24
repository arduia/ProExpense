package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// REQ-PLN-6 R2, R3 (C4, C5) — how a plan's description is stored.
class PlanDescriptionTest {
    @Test
    fun outerSpaceIsTrimmedAndInnerLineBreaksStay() {
        assertEquals("Hall 2\n\nGate 20B", Plan.normaliseDescription("  \nHall 2\n\nGate 20B \n "))
    }

    @Test
    fun blankTextIsNoDescription() {
        assertNull(Plan.normaliseDescription(" \n\n  "))
        assertNull(Plan.normaliseDescription(""))
        assertNull(Plan.normaliseDescription(null))
    }

    @Test
    fun textStopsAtFiveHundredCharactersWithoutSplittingAnEmoji() {
        assertEquals("a".repeat(500), Plan.normaliseDescription("a".repeat(600)))
        assertEquals("a".repeat(499), Plan.normaliseDescription("a".repeat(499) + "\uD83C\uDF88"))
    }
}
