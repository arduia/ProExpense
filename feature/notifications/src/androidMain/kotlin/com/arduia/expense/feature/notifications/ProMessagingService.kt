package com.arduia.expense.feature.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Runs without Koin: FCM can start the process in the background before the UI ever does. */
class ProMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val result =
            PushNotificationParser(clock = System::currentTimeMillis).parse(
                payload = message.toPushPayload(),
                fallbackTitle = applicationInfo.loadLabel(packageManager).toString(),
            )
        val decision =
            NotificationPolicy.decide(
                result = result,
                enabled = SharedPrefsNotificationSettingsStore(this).isEnabled(),
                permitted = NotificationPermission.isGranted(this),
            )
        if (decision is NotificationDecision.Show) NotificationPoster(this).post(decision.notification)
    }

    // No backend exists yet (REQ-NOTIF-1 scope) — the token is never sent anywhere.
    override fun onNewToken(token: String) = Unit
}
