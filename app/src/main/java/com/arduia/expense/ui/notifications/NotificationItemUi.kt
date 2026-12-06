package com.arduia.expense.ui.notifications

import com.arduia.expense.ui.isOverlayVisible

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

/** Overlays draw above the PIN lock, so the screen stays hidden while the app is locked (US-AUTH-4). */
fun isNotificationsOverlayVisible(
    requested: Boolean,
    pinConfigured: Boolean?,
    unlocked: Boolean,
): Boolean = isOverlayVisible(requested, pinConfigured, unlocked)
