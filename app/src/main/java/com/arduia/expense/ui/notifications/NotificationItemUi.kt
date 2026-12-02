package com.arduia.expense.ui.notifications

data class NotificationItemUi(
    val id: String,
    val title: String,
    val body: String?,
    val epochMillis: Long,
)

data class NotificationDayGroup(
    val key: String,
    val label: String,
    val items: List<NotificationItemUi>,
)

fun groupNotificationsByDay(
    items: List<NotificationItemUi>,
    dayKeyOf: (Long) -> String,
    dayLabelOf: (Long) -> String,
): List<NotificationDayGroup> =
    items
        .sortedByDescending { it.epochMillis }
        .groupBy { dayKeyOf(it.epochMillis) }
        .map { (key, dayItems) ->
            NotificationDayGroup(
                key = key,
                label = dayLabelOf(dayItems.first().epochMillis),
                items = dayItems,
            )
        }
