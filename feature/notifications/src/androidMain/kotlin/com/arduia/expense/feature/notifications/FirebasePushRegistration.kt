package com.arduia.expense.feature.notifications

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The FCM calls registration needs; a seam so the on/off rules are testable without Firebase. */
interface FcmClient {
    fun isAvailable(): Boolean

    fun setAutoInitEnabled(enabled: Boolean)

    /** Blocks until FCM confirms the deletion; throws when it fails. Call off the main thread. */
    fun deleteTokenBlocking()
}

class FirebaseFcmClient(
    private val context: Context,
) : FcmClient {
    override fun isAvailable(): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    override fun setAutoInitEnabled(enabled: Boolean) {
        FirebaseMessaging.getInstance().isAutoInitEnabled = enabled
    }

    override fun deleteTokenBlocking() {
        Tasks.await(FirebaseMessaging.getInstance().deleteToken())
    }
}

/** Toggles FCM auto-init; turning off also deletes the token so the device stops receiving (R6). */
class FirebasePushRegistration(
    private val client: FcmClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PushRegistration {
    override suspend fun setActive(active: Boolean) {
        if (!client.isAvailable()) return
        client.setAutoInitEnabled(active)
        if (!active) withContext(ioDispatcher) { client.deleteTokenBlocking() }
    }
}
