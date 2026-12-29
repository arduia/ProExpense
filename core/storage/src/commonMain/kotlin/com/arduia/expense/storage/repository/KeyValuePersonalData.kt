package com.arduia.expense.storage.repository

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.PersonalDataStore
import com.arduia.expense.data.StartOverMark
import com.arduia.expense.data.SyncStatusRepository
import com.arduia.expense.storage.LOCK_DURING_UPDATE
import com.arduia.expense.storage.PlatformKeyValueStore

/** What the storage keeps in the platform's own store, in front of the database. */
class KeyValuePersonalData(
    private val store: PlatformKeyValueStore,
    private val syncStatus: SyncStatusRepository,
    private val connectivity: ConnectivityModeRepository,
) : PersonalDataStore {
    override suspend fun clear() {
        // These two also hold their values in memory.
        syncStatus.reset()
        connectivity.setOffline(false)
        KEYS.forEach(store::remove)
    }

    private companion object {
        val KEYS =
            KeyValueSyncStatusRepository.KEYS +
                KeyValueConnectivityModeRepository.KEY_OFFLINE +
                AppMetaLocaleRepository.KEY_LANGUAGE_TAG +
                AppMetaThemeRepository.KEY_LAUNCH_THEME +
                AppMetaProfileRepository.KEY_ONBOARDING_COMPLETE +
                AppMetaProfileRepository.KEY_DISPLAY_NAME +
                LOCK_DURING_UPDATE
    }
}

class KeyValueStartOverMark(
    private val store: PlatformKeyValueStore,
) : StartOverMark {
    override var isSet: Boolean
        get() = store.getBoolean(KEY, false)
        set(value) = if (value) store.putBoolean(KEY, true) else store.remove(KEY)

    private companion object {
        const val KEY = "start_over_running"
    }
}
