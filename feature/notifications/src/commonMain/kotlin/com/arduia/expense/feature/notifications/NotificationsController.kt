package com.arduia.expense.feature.notifications

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

/** Persisted opt-in flag; must be readable without DI because pushes can arrive before Koin starts. */
interface NotificationSettingsStore {
    fun isEnabled(): Boolean

    fun setEnabled(enabled: Boolean)
}

/** Push transport registration (FCM on Android). Inactive means no token and no network call. */
interface PushRegistration {
    suspend fun setActive(active: Boolean)
}

/** Applies the user's Notifications toggle — REQ-NOTIF-1 R3, R6, R10. */
class NotificationsController(
    private val store: NotificationSettingsStore,
    private val registration: PushRegistration,
) {
    fun isEnabled(): Boolean = store.isEnabled()

    // Serialized so a slow token deletion from an "off" can't land after a later "on" re-registered.
    private val mutex = Mutex()

    /** Returns false when registration failed; the stored choice is kept either way (R10). */
    suspend fun setEnabled(enabled: Boolean): Boolean =
        mutex.withLock {
            store.setEnabled(enabled)
            val outcome = runCatching { registration.setActive(enabled) }
            (outcome.exceptionOrNull() as? CancellationException)?.let { throw it }
            outcome.isSuccess
        }
}
