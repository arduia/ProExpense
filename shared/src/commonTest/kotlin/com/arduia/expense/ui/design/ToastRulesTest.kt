package com.arduia.expense.ui.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-UI-5 R6 and R9: how long each kind stays, and when a drag puts it away. */
class ToastRulesTest {
    @Test
    fun r6_doneAndRemovedWithoutAnAction_stay3Seconds() {
        listOf(ProToastKind.Done, ProToastKind.Removed, ProToastKind.Archived).forEach {
            assertEquals(3_000L, toastMillis(it, hasAction = false), it.name)
        }
    }

    @Test
    fun r6_problemAndNote_stay5Seconds() {
        assertEquals(5_000L, toastMillis(ProToastKind.Problem, hasAction = false))
        assertEquals(5_000L, toastMillis(ProToastKind.Note, hasAction = false))
    }

    @Test
    fun r6_anyKindWithAnAction_stays5Seconds() =
        ProToastKind.entries.forEach { assertEquals(5_000L, toastMillis(it, hasAction = true), it.name) }

    @Test
    fun r9_aThirdOfTheWay_putsItAway() {
        assertTrue(released(dx = 121f))
        assertTrue(released(dx = -121f))
        assertTrue(released(dy = 24f))
    }

    @Test
    fun r9_aShortDrag_springsBack() {
        assertFalse(released(dx = 100f))
        assertFalse(released(dy = 15f))
    }

    @Test
    fun r9_aFlingTheSameWay_putsItAway() {
        assertTrue(released(dx = 40f, velocityX = 900f))
        assertTrue(released(dy = 10f, velocityY = 900f))
    }

    @Test
    fun r9_aFlingBack_orAnUpwardDrag_doesNot() {
        assertFalse(released(dx = 40f, velocityX = -900f))
        assertFalse(released(dy = -200f, velocityY = -900f))
    }

    private fun released(
        dx: Float = 0f,
        dy: Float = 0f,
        velocityX: Float = 0f,
        velocityY: Float = 0f,
    ) = ToastDrag(dx, dy, velocityX, velocityY).putsAway(width = 360f, downTravel = 68f, flingVelocity = 600f)
}
