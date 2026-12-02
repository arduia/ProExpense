package com.arduia.expense.feature.notifications

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Toggles FCM auto-init; turning off also deletes the token so the device stops receiving (R6). */
class FirebasePushRegistration(
    private val context: Context,
) : PushRegistration {
    override suspend fun setActive(active: Boolean) {
        if (FirebaseApp.getApps(context).isEmpty()) return
        val messaging = FirebaseMessaging.getInstance()
        messaging.isAutoInitEnabled = active
        if (!active) {
            suspendCancellableCoroutine { continuation ->
                messaging.deleteToken().addOnCompleteListener { task ->
                    val error = task.exception
                    if (error == null) continuation.resume(Unit) else continuation.resumeWithException(error)
                }
            }
        }
    }
}
