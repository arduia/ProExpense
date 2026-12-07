package com.arduia.expense.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-UI-2 R7 (C8, C11) and TD-UI-2 back-stack rules for the Navigation 3 shell. */
class ShellBackStackTest {
    @Test
    fun newStack_holdsOnlyTheTabsRoot() {
        val stack = ShellBackStack()

        assertEquals(listOf(ShellRoute.Tabs), stack.entries)
    }

    @Test
    fun open_pushesTheRouteOnTop() {
        val stack = ShellBackStack()

        stack.open(ShellRoute.Reports)

        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.Reports), stack.entries)
        assertEquals(ShellRoute.Reports, stack.top)
    }

    @Test
    fun open_twiceInARow_pushesOneEntry() {
        val stack = ShellBackStack()

        stack.open(ShellRoute.QuickLog)
        stack.open(ShellRoute.QuickLog)

        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.QuickLog), stack.entries)
    }

    @Test
    fun open_routeAlreadyDeeper_movesItToTheTop() {
        val stack = ShellBackStack(listOf(ShellRoute.Tabs, ShellRoute.Categories, ShellRoute.QuickLog))

        stack.open(ShellRoute.Categories)

        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.QuickLog, ShellRoute.Categories), stack.entries)
    }

    @Test
    fun open_root_isIgnored() {
        val stack = ShellBackStack()

        stack.open(ShellRoute.Tabs)

        assertEquals(listOf(ShellRoute.Tabs), stack.entries)
    }

    @Test
    fun close_removesTheRouteWhereverItIs() {
        val stack = ShellBackStack(listOf(ShellRoute.Tabs, ShellRoute.QuickLog, ShellRoute.Categories))

        stack.close(ShellRoute.QuickLog)

        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.Categories), stack.entries)
    }

    @Test
    fun close_root_keepsTheRoot() {
        val stack = ShellBackStack()

        stack.close(ShellRoute.Tabs)

        assertEquals(listOf(ShellRoute.Tabs), stack.entries)
    }

    @Test
    fun closeIf_removesEveryMatchingRoute() {
        val stack = ShellBackStack(listOf(ShellRoute.Tabs, ShellRoute.EditRecord("a"), ShellRoute.Categories))

        stack.closeIf { it is ShellRoute.EditRecord }

        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.Categories), stack.entries)
    }

    @Test
    fun pop_removesTheTopAndReportsIt() {
        val stack = ShellBackStack(listOf(ShellRoute.Tabs, ShellRoute.Debt))

        assertTrue(stack.pop())
        assertEquals(listOf(ShellRoute.Tabs), stack.entries)
    }

    @Test
    fun pop_atTheRoot_doesNothing() {
        val stack = ShellBackStack()

        assertFalse(stack.pop())
        assertEquals(listOf(ShellRoute.Tabs), stack.entries)
    }

    @Test
    fun contains_findsRoutesAnywhereInTheStack() {
        val stack = ShellBackStack(listOf(ShellRoute.Tabs, ShellRoute.Notifications, ShellRoute.HomeBudget))

        assertTrue(ShellRoute.Notifications in stack)
        assertFalse(ShellRoute.Reports in stack)
    }

    @Test
    fun restoredStack_withoutRoot_getsTheRootBack() {
        val stack = ShellBackStack(listOf(ShellRoute.Reports))

        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.Reports), stack.entries)
    }

    @Test
    fun ids_roundTripEveryRoute() {
        val all =
            listOf(
                ShellRoute.Tabs,
                ShellRoute.QuickLog,
                ShellRoute.EditRecord("rec-1"),
                ShellRoute.Categories,
                ShellRoute.SharedCosts,
                ShellRoute.Debt,
                ShellRoute.PinSetup,
                ShellRoute.Reports,
                ShellRoute.HomeBudget,
                ShellRoute.Notifications,
            )

        all.forEach { route -> assertEquals(route, ShellRoute.fromId(route.id)) }
    }

    @Test
    fun fromId_unknownId_isNull() {
        assertEquals(null, ShellRoute.fromId("nope"))
    }

    @Test
    fun saveAndRestore_keepsTheStackInOrder() {
        val stack = ShellBackStack(listOf(ShellRoute.Tabs, ShellRoute.EditRecord("rec:9"), ShellRoute.Categories))

        val restored = ShellBackStack.restore(stack.save())

        assertEquals(stack.entries.toList(), restored.entries.toList())
    }

    // REQ-UI-3 R5 / Q3: opening a Reports day in Journal closes Reports, so back from Journal lands on Home.
    @Test
    fun reportsOpenDay_closesReports_leavingOnlyTheTabsRoot() {
        val stack = ShellBackStack(listOf(ShellRoute.Tabs, ShellRoute.Reports))

        stack.close(ShellRoute.Reports)

        assertEquals(listOf(ShellRoute.Tabs), stack.entries)
    }

    // REQ-UI-3 R3: Quick log opened from a Journal day sits above the tabs; closing it returns to Journal.
    @Test
    fun quickLogFromAJournalDay_closesBackToTheTabs() {
        val stack = ShellBackStack()

        stack.open(ShellRoute.QuickLog)
        stack.close(ShellRoute.QuickLog)

        assertEquals(listOf(ShellRoute.Tabs), stack.entries)
    }
}
