package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-HOME-4 R16, R20–R24; REQ-UI-6 R2–R6.
class HomeLayoutTest {
    private val standard = HomeLayout()

    private fun saved(
        order: List<String>? = null,
        hidden: List<String>? = null,
        shortcuts: List<String>? = null,
        mainCard: String? = null,
        isOldOrder: Boolean = false,
    ) = HomeLayout.fromNames(order, hidden, shortcuts, mainCard, isOldOrder)

    @Test
    fun `never saved means the standard Home`() {
        assertEquals(standard, saved())
        assertEquals(
            listOf(
                HomeSection.QuickAccess,
                HomeSection.Bills,
                HomeSection.Week,
                HomeSection.Today,
            ),
            standard.sections,
        )
        assertEquals(HomeMainCardChoice.MyMonth, standard.mainCard)
    }

    private val oldOrder = listOf("QuickAccess", "Bills", "Capture", "Today", "Week")

    @Test
    fun `UI-6 R5 an untouched old order becomes the new one`() {
        assertEquals(standard.sections, saved(order = oldOrder, isOldOrder = true).sections)
    }

    @Test
    fun `UI-6 R5 an untouched old order with hidden sections keeps them hidden`() {
        val layout = saved(order = oldOrder - "Bills", hidden = listOf("Bills"), isOldOrder = true)
        assertEquals(standard.sections - HomeSection.Bills, layout.sections)
    }

    @Test
    fun `UI-6 R5 an order the user arranged is kept`() {
        val arranged = listOf("Today", "QuickAccess", "Bills", "Week")
        assertEquals(arranged, saved(order = arranged, isOldOrder = true).sections.map { it.name })
    }

    @Test
    fun `UI-6 R5 Today put back above Week after the update stays there`() {
        assertEquals(oldOrder - "Capture", saved(order = oldOrder, isOldOrder = false).sections.map { it.name })
    }

    @Test
    fun `UI-6 R4 a saved Automatic opens on My month and a chosen plan is kept`() {
        assertEquals(HomeMainCardChoice.MyMonth, saved(mainCard = "Automatic").mainCard)
        assertEquals(HomeMainCardChoice.CurrentPlan, saved(mainCard = "CurrentPlan").mainCard)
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
        val layout = saved(order = listOf("Week", "Nope", "Week", "QuickAccess"))
        assertEquals(
            listOf(HomeSection.Week, HomeSection.QuickAccess, HomeSection.Bills, HomeSection.Today),
            layout.sections,
        )
        assertEquals(HomeMainCardChoice.MyMonth, saved(mainCard = "Nope").mainCard)
        assertEquals(HomeLayout.standardShortcuts, saved(shortcuts = listOf("Nope")).shortcuts)
    }

    // US-HOME-9: "Capture" was the voice and photo section, saved by versions that had it.
    @Test
    fun `a saved voice and photo section is dropped and the rest keeps its order`() {
        val shown = saved(order = listOf("Week", "Capture", "QuickAccess", "Bills", "Today"))
        assertEquals(
            listOf(HomeSection.Week, HomeSection.QuickAccess, HomeSection.Bills, HomeSection.Today),
            shown.sections,
        )
        val hidden = saved(order = listOf("QuickAccess", "Bills", "Week", "Today"), hidden = listOf("Capture"))
        assertEquals(standard, hidden)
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
