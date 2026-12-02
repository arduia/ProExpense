package com.arduia.expense.ui.preview

import com.arduia.expense.ui.notifications.NotificationItemUi

/** 2026-12-02 12:00 UTC — a fixed "now" so day labels and times render the same everywhere. */
const val PREVIEW_NOTIFICATIONS_NOW = 1_796_212_800_000L

private const val MINUTE_MILLIS = 60_000L
private const val HOUR_MILLIS = 60 * MINUTE_MILLIS
private const val DAY_MILLIS = 24 * HOUR_MILLIS

val previewNotifications =
    listOf(
        NotificationItemUi(
            id = "n1",
            title = "Sample notification title",
            body = "Short body text that explains the notification in a sentence or two.",
            epochMillis = PREVIEW_NOTIFICATIONS_NOW - 20 * MINUTE_MILLIS,
        ),
        NotificationItemUi(
            id = "n2",
            title =
                "A much longer sample notification title that wraps onto a second line and then " +
                    "truncates after two lines of text",
            body = null,
            epochMillis = PREVIEW_NOTIFICATIONS_NOW - 2 * HOUR_MILLIS,
        ),
        NotificationItemUi(
            id = "n3",
            title = "Title with a long body",
            body =
                "Body text can run to three lines at most; anything longer is cut with an ellipsis " +
                    "so one row never dominates the list and the screen stays easy to scan quickly.",
            epochMillis = PREVIEW_NOTIFICATIONS_NOW - DAY_MILLIS,
        ),
        NotificationItemUi(
            id = "n4",
            title = "Sample notification title",
            body = "Short body.",
            epochMillis = PREVIEW_NOTIFICATIONS_NOW - DAY_MILLIS - 3 * HOUR_MILLIS,
        ),
    )
