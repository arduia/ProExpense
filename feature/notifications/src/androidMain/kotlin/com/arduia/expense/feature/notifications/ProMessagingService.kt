package com.arduia.expense.feature.notifications

import android.content.Intent
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.NotificationParams
import com.google.firebase.messaging.RemoteMessage

/** Runs without Koin: FCM can start the process in the background before the UI ever does. */
class ProMessagingService : FirebaseMessagingService() {
    // The SDK would show a notification-payload message itself while backgrounded, skipping the
    // opt-in policy, parser and channels (REQ-NOTIF-2 R12), so those never reach super.
    override fun handleIntent(intent: Intent) {
        val extras = intent.extras
        if (intent.action == ACTION_RECEIVE && extras != null && NotificationParams.isNotification(extras)) {
            handle(RemoteMessage(extras))
        } else {
            super.handleIntent(intent)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) = handle(message)

    private fun handle(message: RemoteMessage) {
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

    private companion object {
        const val ACTION_RECEIVE = "com.google.android.c2dm.intent.RECEIVE"
    }
}
