package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-HOME-4 R16, R20–R24.
class HomeLayoutTest {
    private val standard = HomeLayout()

    private fun saved(
        order: List<String>? = null,
        hidden: List<String>? = null,
        shortcuts: List<String>? = null,
        mainCard: String? = null,
    ) = HomeLayout.fromNames(order, hidden, shortcuts, mainCard)

    @Test
    fun `never saved means the standard Home`() {
        assertEquals(standard, saved())
        assertEquals(
            listOf(
                HomeSection.QuickAccess,
                HomeSection.Bills,
                HomeSection.Capture,
                HomeSection.Today,
                HomeSection.Week,
            ),
            standard.sections,
        )
    }

    @Test
    fun `C20 a moved section keeps its place through saving`() {
        val moved = standard.moveSection(3, 0)
        assertEquals(HomeSection.Today, moved.sections.first())
        assertEquals(moved, saved(order = moved.sections.map { it.name }))
    }

    @Test
    fun `a section is always in exactly one group`() {
        var layout = standard
        HomeSection.entries.forEach { section ->
            layout = layout.toggle(section)
            assertEquals(HomeSection.entries.toSet(), (layout.sections + layout.hiddenSections).toSet())
            assertEquals(HomeSection.entries.size, layout.sections.size + layout.hiddenSections.size)
        }
        assertEquals(emptyList(), layout.sections)
        assertEquals(listOf(HomeSection.Bills), layout.toggle(HomeSection.Bills).sections)
    }

    @Test
    fun `everything hidden stays hidden after a restart`() {
        val names = HomeSection.entries.map { it.name }
        assertEquals(emptyList(), saved(order = emptyList(), hidden = names).sections)
    }

    @Test
    fun `damaged names fall back and a missing section goes to its standard place`() {
        val layout = saved(order = listOf("Week", "Nope", "Week", "QuickAccess"), hidden = listOf("Capture"))
        assertEquals(
            listOf(HomeSection.Week, HomeSection.QuickAccess, HomeSection.Bills, HomeSection.Today),
            layout.sections,
        )
        assertEquals(HomeMainCardChoice.Automatic, saved(mainCard = "Nope").mainCard)
        assertEquals(HomeLayout.standardShortcuts, saved(shortcuts = listOf("Nope")).shortcuts)
    }

    @Test
    fun `C22 a fifth shortcut is not added`() {
        assertEquals(standard, standard.toggle(HomeShortcut.Categories))
        assertEquals(false, standard.canAddShortcut)
    }

    @Test
    fun `C23 the last shortcut stays`() {
        val one = standard.copy(shortcuts = listOf(HomeShortcut.Reports))
        assertEquals(one, one.toggle(HomeShortcut.Reports))
    }

    @Test
    fun `C25 the order saved by the earlier version is kept`() {
        assertEquals(
            listOf(HomeShortcut.Split, HomeShortcut.Reports),
            saved(shortcuts = listOf("Split", "Reports")).shortcuts,
        )
        assertEquals(
            HomeLayout.standardShortcuts,
            saved(shortcuts = listOf("Reports", "Debt", "Split", "Events")).shortcuts,
        )
    }

    @Test
    fun `R23 a saved Plans shortcut becomes Friends in the same place and only once`() {
        assertEquals(
            listOf(HomeShortcut.Friends, HomeShortcut.Reports),
            saved(shortcuts = listOf("Events", "Reports", "Friends")).shortcuts,
        )
    }

    @Test
    fun `moving outside the list changes nothing`() {
        assertEquals(standard, standard.moveSection(0, 9))
        assertEquals(standard, standard.moveShortcut(-1, 2))
    }
}
