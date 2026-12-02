package com.arduia.expense.feature.notifications

import com.google.firebase.messaging.RemoteMessage

fun RemoteMessage.toPushPayload(): PushPayload =
    PushPayload(
        messageId = messageId,
        notificationTitle = notification?.title,
        notificationBody = notification?.body,
        data = data,
        sentAtMillis = sentTime,
        collapseKey = collapseKey,
    )
