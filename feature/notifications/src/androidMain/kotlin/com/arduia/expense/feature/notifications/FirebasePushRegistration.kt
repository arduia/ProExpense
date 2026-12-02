package com.arduia.expense.feature.notifications

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging

/** Toggles FCM auto-init; turning off also deletes the token so the device stops receiving (R6). */
class FirebasePushRegistration(
    private val context: Context,
) : PushRegistration {
    override suspend fun setActive(active: Boolean) {
        if (FirebaseApp.getApps(context).isEmpty()) return
        val messaging = FirebaseMessaging.getInstance()
        messaging.isAutoInitEnabled = active
        // Firebase completes the deletion on its own executor; nothing here depends on it finishing.
        if (!active) messaging.deleteToken()
    }
}
