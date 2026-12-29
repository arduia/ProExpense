package com.arduia.expense.storage.repository

import com.arduia.expense.storage.PlatformKeyValueStore
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// US-MORE-5 / Scenario 2 (online by default), Scenario 4 (the choice survives a restart)
class KeyValueConnectivityModeRepositoryTest {
    private class MapStore(
        val backing: MutableMap<String, Any?> = mutableMapOf(),
    ) : PlatformKeyValueStore {
        override fun getString(key: String) = backing[key] as? String

        override fun putString(
            key: String,
            value: String,
        ) {
            backing[key] = value
        }

        override fun getBoolean(
            key: String,
            default: Boolean,
        ) = backing[key] as? Boolean ?: default

        override fun putBoolean(
            key: String,
            value: Boolean,
        ) {
            backing[key] = value
        }

        override fun remove(key: String) {
            backing -= key
        }
    }

    @Test
    fun startsOnline() = assertFalse(KeyValueConnectivityModeRepository(MapStore()).offline.value)

    @Test
    fun offlineChoiceIsReadBackByANewInstance() {
        val store = MapStore()
        KeyValueConnectivityModeRepository(store).setOffline(true)
        assertTrue(KeyValueConnectivityModeRepository(store).offline.value)
    }

    @Test
    fun goingOnlineAgainIsStored() {
        val store = MapStore()
        val repo = KeyValueConnectivityModeRepository(store)
        repo.setOffline(true)
        repo.setOffline(false)
        assertFalse(repo.offline.value)
        assertFalse(KeyValueConnectivityModeRepository(store).offline.value)
    }
}
