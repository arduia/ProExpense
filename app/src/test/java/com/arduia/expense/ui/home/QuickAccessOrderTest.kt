package com.arduia.expense.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Traces to REQ-HOME-3 (R1, R2, R6, R7, R9, R10 · C1, C2, C5–C8).
class QuickAccessOrderTest {
    private val split = QuickAccessTileType.Split
    private val reports = QuickAccessTileType.Reports
    private val events = QuickAccessTileType.Events
    private val debt = QuickAccessTileType.Debt
    private val three = listOf(split, reports, events)

    @Test
    fun move_dragsRowAboveItsNeighbour() { // R1, R2 · C1
        assertEquals(listOf(split, events, reports), QuickAccessOrder.move(three, from = 2, to = 1))
    }

    @Test
    fun move_pastTheEdges_clampsAndKeepsOrder() { // R1 · C2
        assertEquals(three, QuickAccessOrder.move(three, from = 0, to = -1))
        assertEquals(three, QuickAccessOrder.move(three, from = 2, to = 3))
    }

    @Test
    fun move_withInvalidIndex_returnsOrderUnchanged() { // R10 invariant
        assertEquals(three, QuickAccessOrder.move(three, from = 5, to = 0))
        assertEquals(three, QuickAccessOrder.move(three, from = 1, to = 1))
    }

    @Test
    fun move_neverDuplicatesOrLosesTiles() { // R10 invariant
        val moved = QuickAccessOrder.move(QuickAccessTileType.entries, from = 3, to = 0)
        assertEquals(QuickAccessTileType.entries.toSet(), moved.toSet())
        assertEquals(QuickAccessTileType.entries.size, moved.size)
    }

    @Test
    fun toggle_onAvailableTile_appendsItLast() { // R6 · C5
        assertEquals(listOf(split, reports, events, debt), QuickAccessOrder.toggle(three, debt))
    }

    @Test
    fun toggle_onVisibleTile_hidesIt() { // R6 · C6
        assertEquals(listOf(split, events), QuickAccessOrder.toggle(three, reports))
    }

    @Test
    fun toggle_onTheLastVisibleTile_isANoOp() { // R7 · C7
        assertEquals(listOf(reports), QuickAccessOrder.toggle(listOf(reports), reports))
    }

    @Test
    fun canHide_isFalseOnlyWhenOneTileIsLeft() { // R7
        assertTrue(QuickAccessOrder.canHide(three))
        assertFalse(QuickAccessOrder.canHide(listOf(reports)))
    }

    @Test
    fun hidden_listsTilesNotInOrder_inDeclarationOrder() { // R6
        assertEquals(listOf(debt), QuickAccessOrder.hidden(three))
        assertEquals(emptyList<QuickAccessTileType>(), QuickAccessOrder.hidden(QuickAccessTileType.entries))
    }

    @Test
    fun moveBy_stepsOneRowAndStopsAtTheEdges() { // R9 · C8
        assertEquals(listOf(split, events, reports), QuickAccessOrder.moveBy(three, reports, delta = 1))
        assertEquals(three, QuickAccessOrder.moveBy(three, split, delta = -1))
        assertEquals(three, QuickAccessOrder.moveBy(three, events, delta = 1))
    }

    @Test
    fun moveToTop_putsTheTileFirst() { // R9
        assertEquals(listOf(events, split, reports), QuickAccessOrder.moveToTop(three, events))
        assertEquals(three, QuickAccessOrder.moveToTop(three, split))
    }

    @Test
    fun moveBy_onAHiddenTile_isANoOp() { // R9 invariant
        assertEquals(three, QuickAccessOrder.moveBy(three, debt, delta = -1))
    }
}
