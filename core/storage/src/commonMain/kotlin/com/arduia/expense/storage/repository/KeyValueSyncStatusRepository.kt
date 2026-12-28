package com.arduia.expense.storage.repository

import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatus
import com.arduia.expense.data.SyncStatusRepository
import com.arduia.expense.storage.PlatformKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sync result and switches in the platform key-value store: synchronous, readable from the
 * background worker, and holds only counts, times and two switches — never record content.
 */
class KeyValueSyncStatusRepository(
    private val store: PlatformKeyValueStore,
) : SyncStatusRepository {
    private val state = MutableStateFlow(read())
    override val status: StateFlow<SyncStatus> = state.asStateFlow()

    override fun setAuto(enabled: Boolean) {
        store.putBoolean(KEY_AUTO, enabled)
        state.value = state.value.copy(autoEnabled = enabled)
    }

    override fun setWifiOnly(wifiOnly: Boolean) {
        store.putBoolean(KEY_WIFI, wifiOnly)
        state.value = state.value.copy(wifiOnly = wifiOnly)
    }

    override fun recordSuccess(
        sent: Int,
        received: Int,
        atEpochMillis: Long,
        damagedFiles: Int,
    ) {
        val first = state.value.lastSuccessAtEpochMillis == null && received > 0
        store.putString(KEY_SUCCESS, "$atEpochMillis,$sent,$received,$first,$damagedFiles")
        store.putString(KEY_FAILURE, "")
        store.putBoolean(KEY_PIN_NEEDED, false)
        state.value = read()
    }

    override fun recordFailure(
        kind: SyncFailureKind,
        atEpochMillis: Long,
    ) {
        store.putString(KEY_FAILURE, "${kind.name},$atEpochMillis")
        // Another failure says nothing about the PIN, so it leaves this as it is.
        if (kind == SyncFailureKind.PIN_NEEDED) store.putBoolean(KEY_PIN_NEEDED, true)
        state.value = read()
    }

    override fun pinEntered() {
        store.putBoolean(KEY_PIN_NEEDED, false)
        if (state.value.lastFailure == SyncFailureKind.PIN_NEEDED) store.putString(KEY_FAILURE, "")
        state.value = read()
    }

    override fun reset() {
        store.putString(KEY_SUCCESS, "")
        store.putString(KEY_FAILURE, "")
        store.putBoolean(KEY_PIN_NEEDED, false)
        store.putBoolean(KEY_AUTO, defaults.autoEnabled)
        store.putBoolean(KEY_WIFI, defaults.wifiOnly)
        state.value = read()
    }

    override fun keepEarlierDefaults() {
        store.putBoolean(KEY_AUTO, store.getBoolean(KEY_AUTO, false))
        store.putBoolean(KEY_WIFI, store.getBoolean(KEY_WIFI, true))
        state.value = read()
    }

    private fun read(): SyncStatus {
        val success = store.getString(KEY_SUCCESS).orEmpty().split(",")
        val failure = store.getString(KEY_FAILURE).orEmpty().split(",")
        val failureKind = failure.firstOrNull()?.let(::failureKindOf)
        return SyncStatus(
            autoEnabled = store.getBoolean(KEY_AUTO, defaults.autoEnabled),
            wifiOnly = store.getBoolean(KEY_WIFI, defaults.wifiOnly),
            lastSuccessAtEpochMillis = success.getOrNull(0)?.toLongOrNull(),
            lastSent = success.getOrNull(1)?.toIntOrNull() ?: 0,
            lastReceived = success.getOrNull(2)?.toIntOrNull() ?: 0,
            lastWasFirstSync = success.getOrNull(FIRST_SYNC_INDEX) == "true",
            damagedFiles = success.getOrNull(DAMAGED_INDEX)?.toIntOrNull() ?: 0,
            lastFailure = failureKind,
            lastFailureAtEpochMillis = if (failureKind == null) null else failure.getOrNull(1)?.toLongOrNull(),
            // An earlier version stored only the failure.
            pinNeeded = store.getBoolean(KEY_PIN_NEEDED, failureKind == SyncFailureKind.PIN_NEEDED),
        )
    }

    /** An earlier version called missing access an expired sign-in. */
    private fun failureKindOf(name: String): SyncFailureKind? {
        val current = if (name == "SIGN_IN_EXPIRED") SyncFailureKind.ACCESS_NEEDED.name else name
        return SyncFailureKind.entries.firstOrNull { it.name == current }
    }

    private companion object {
        val defaults = SyncStatus()
        const val KEY_AUTO = "sync_auto"
        const val KEY_WIFI = "sync_wifi_only"
        const val KEY_SUCCESS = "sync_last_success"
        const val KEY_FAILURE = "sync_last_failure"
        const val KEY_PIN_NEEDED = "sync_pin_needed"
    }
}

private const val FIRST_SYNC_INDEX = 3
private const val DAMAGED_INDEX = 4
