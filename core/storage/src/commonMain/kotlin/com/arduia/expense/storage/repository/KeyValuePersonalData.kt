package com.arduia.expense.storage.repository

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.PersonalDataStore
import com.arduia.expense.data.SignOutMark
import com.arduia.expense.data.SignOutStep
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

class KeyValueSignOutMark(
    private val store: PlatformKeyValueStore,
) : SignOutMark {
    override var step: SignOutStep?
        get() = store.getString(KEY)?.let(::parse)
        set(value) = if (value == null) store.remove(KEY) else store.putString(KEY, render(value))

    private fun render(step: SignOutStep): String =
        listOf(
            step.isRemoving,
            step.wasRecordsOn,
            step.checkedAt ?: "",
            step.keptFrom.orEmpty(),
            step.keptAmounts.orEmpty(),
        ).joinToString(SEPARATOR)

    private fun parse(text: String): SignOutStep? {
        val parts = text.split(SEPARATOR)
        if (parts.size != PARTS) return null
        val (isRemoving, wasRecordsOn, checkedAt, keptFrom, keptAmounts) = parts
        return SignOutStep(
            isRemoving = isRemoving.toBoolean(),
            wasRecordsOn = wasRecordsOn.toBoolean(),
            checkedAt = checkedAt.toLongOrNull(),
            keptFrom = keptFrom.ifEmpty { null },
            keptAmounts = keptAmounts.ifEmpty { null },
        )
    }

    private companion object {
        const val KEY = "sign_out_running"
        const val SEPARATOR = "|"
        const val PARTS = 5
    }
}
