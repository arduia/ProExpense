package com.arduia.expense.ui.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-HOME-1 R5 / C4: rows are grouped by calendar day, newest first. */
class NotificationGroupingTest {
    private val dayMillis = 24L * 60 * 60 * 1000

    private fun group(items: List<NotificationItemUi>) =
        groupNotificationsByDay(
            items = items,
            dayKeyOf = { (it / dayMillis).toString() },
            dayLabelOf = { "day-${it / dayMillis}" },
        )

    private fun item(
        id: String,
        epochMillis: Long,
    ) = NotificationItemUi(id = id, title = id, body = null, epochMillis = epochMillis)

    @Test
    fun c3_noItems_producesNoGroups() {
        assertTrue(group(emptyList()).isEmpty())
    }

    @Test
    fun c4_groupsAreNewestDayFirst_andRowsNewestFirstWithinADay() {
        val groups =
            group(
                listOf(
                    item("yesterday-early", dayMillis + 1_000),
                    item("today-early", 2 * dayMillis + 1_000),
                    item("today-late", 2 * dayMillis + 9_000),
                    item("yesterday-late", dayMillis + 9_000),
                ),
            )

        assertEquals(listOf("day-2", "day-1"), groups.map { it.label })
        assertEquals(listOf("today-late", "today-early"), groups[0].items.map { it.id })
        assertEquals(listOf("yesterday-late", "yesterday-early"), groups[1].items.map { it.id })
    }

    @Test
    fun c4_itemsOnTheSameDay_collapseIntoOneGroup() {
        val groups = group(listOf(item("a", 5_000), item("b", 6_000), item("c", 7_000)))

        assertEquals(1, groups.size)
        assertEquals(3, groups.single().items.size)
    }
}
