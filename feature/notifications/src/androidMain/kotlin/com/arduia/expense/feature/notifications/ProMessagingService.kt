package com.arduia.expense.feature.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Runs without Koin: FCM can start the process in the background before the UI ever does. */
class ProMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val incoming =
            IncomingMessage(
                title = message.notification?.title ?: message.data[DATA_TITLE],
                body = message.notification?.body ?: message.data[DATA_BODY],
            )
        val decision =
            IncomingMessagePolicy.decide(
                message = incoming,
                enabled = SharedPrefsNotificationSettingsStore(this).isEnabled(),
                permitted = NotificationPermission.isGranted(this),
                fallbackTitle = applicationInfo.loadLabel(packageManager).toString(),
            )
        if (decision is NotificationDecision.Show) NotificationPoster(this).post(decision)
    }

    // No backend exists yet (REQ-NOTIF-1 scope) — the token is never sent anywhere.
    override fun onNewToken(token: String) = Unit

    private companion object {
        const val DATA_TITLE = "title"
        const val DATA_BODY = "body"
    }
}
