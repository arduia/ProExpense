package com.arduia.expense.storage

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.AppMetaSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/**
 * Lets the app open, and above all lock, while the database is being updated (REQ-SYNC-3 R35): it answers with the
 * settings as they were when the update began. Only the count of wrong PINs can change meanwhile. It is written to
 * [store] at once, so closing the app does not give new tries, and moves into the database when that is ready.
 */
class SettingsDuringUpdate(
    private val store: PlatformKeyValueStore,
) : EarlySettings {
    private sealed interface Phase {
        /** Nothing is known yet, so whoever asks for the PIN waits instead of finding none. */
        data object Unknown : Phase

        data class Updating(
            val settings: AppMetaSnapshot,
        ) : Phase

        data object Over : Phase
    }

    private val phase = MutableStateFlow<Phase>(Phase.Unknown)

    override suspend fun read(): AppMetaSnapshot? =
        when (val known = phase.first { it != Phase.Unknown }) {
            is Phase.Updating -> known.settings
            else -> null
        }

    override suspend fun update(transform: (AppMetaSnapshot) -> AppMetaSnapshot): AppMetaSnapshot? {
        phase.first { it != Phase.Unknown }
        return synchronized(this) {
            (phase.value as? Phase.Updating)?.settings?.let { old ->
                transform(old).takeIf { it.isSameButForTheLock(old) }?.also { new ->
                    if (new != old) keep(new)
                    phase.value = Phase.Updating(new)
                }
            }
        }
    }

    @Synchronized
    fun begin(settings: AppMetaSnapshot) {
        val lock = kept() ?: Lock(settings.failedAttemptCount, settings.lockoutUntil)
        phase.value =
            Phase.Updating(settings.copy(failedAttemptCount = lock.failedAttempts, lockoutUntil = lock.until))
    }

    @Synchronized
    fun end(driver: SqlDriver) {
        kept()?.let { (failedAttempts, until) ->
            ProExpenseDatabase(driver).appMetaQueries.setLock(failedAttempts, until).value
            store.putString(KEY_LOCK, "")
        }
        phase.value = Phase.Over
    }

    private fun AppMetaSnapshot.isSameButForTheLock(other: AppMetaSnapshot) =
        copy(failedAttemptCount = other.failedAttemptCount, lockoutUntil = other.lockoutUntil) == other

    private fun keep(settings: AppMetaSnapshot) {
        store.putString(KEY_LOCK, "${settings.failedAttemptCount},${settings.lockoutUntil ?: ""}")
    }

    private fun kept(): Lock? {
        val parts = store.getString(KEY_LOCK).orEmpty().split(',')
        return parts.first().toLongOrNull()?.let { Lock(it, parts.getOrNull(1)?.toLongOrNull()) }
    }

    private data class Lock(
        val failedAttempts: Long,
        val until: Long?,
    )

    private companion object {
        const val KEY_LOCK = "lock_during_update"
    }
}
