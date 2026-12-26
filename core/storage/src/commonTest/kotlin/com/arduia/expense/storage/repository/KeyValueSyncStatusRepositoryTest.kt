package com.arduia.expense.storage.repository

import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatus
import com.arduia.expense.storage.PlatformKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** REQ-SYNC-2 R7, R9: the last result survives a restart and an update, and is forgotten with the account. */
class KeyValueSyncStatusRepositoryTest {
    private val texts = mutableMapOf<String, String>()
    private val switches = mutableMapOf<String, Boolean>()
    private val store =
        object : PlatformKeyValueStore {
            override fun getString(key: String): String? = texts[key]

            override fun putString(
                key: String,
                value: String,
            ) {
                texts[key] = value
            }

            override fun getBoolean(
                key: String,
                default: Boolean,
            ): Boolean = switches[key] ?: default

            override fun putBoolean(
                key: String,
                value: Boolean,
            ) {
                switches[key] = value
            }
        }

    private fun renameFailure(
        from: String,
        to: String,
    ) = texts.keys.toList().forEach { texts[it] = texts.getValue(it).replace(from, to) }

    private fun status() = KeyValueSyncStatusRepository(store).status.value

    @Test
    fun aSync_isReadBackAfterARestart_andAFailureKeepsIt() {
        KeyValueSyncStatusRepository(store).run {
            recordSuccess(sent = 3, received = 2, atEpochMillis = 1_000)
            recordFailure(SyncFailureKind.NEWER_VERSION, atEpochMillis = 2_000)
        }
        val read = status()
        assertEquals(1_000, read.lastSuccessAtEpochMillis)
        assertEquals(SyncFailureKind.NEWER_VERSION, read.lastFailure)
    }

    @Test
    fun aFailureStoredByAnEarlierVersion_asksForAccessAgain() {
        KeyValueSyncStatusRepository(store).recordFailure(SyncFailureKind.ACCESS_NEEDED, atEpochMillis = 2_000)
        renameFailure("ACCESS_NEEDED", "SIGN_IN_EXPIRED")
        assertEquals(SyncFailureKind.ACCESS_NEEDED, status().lastFailure)
        renameFailure("SIGN_IN_EXPIRED", "FROM_A_NEWER_APP")
        assertNull(status().lastFailure)
    }

    // R10: automatic sync starts on, on any network.
    @Test
    fun aNewConnection_syncsAutomatically_onAnyNetwork() {
        assertEquals(true to false, status().run { autoEnabled to wifiOnly })
    }

    // R14: settings that were never touched stay as they were shown before the update.
    @Test
    fun someoneWhoAlreadySyncs_keepsTheEarlierDefaults() {
        KeyValueSyncStatusRepository(store).keepEarlierDefaults()
        assertEquals(false to true, status().run { autoEnabled to wifiOnly })
    }

    @Test
    fun someoneWhoAlreadySyncs_keepsTheirOwnChoices() {
        KeyValueSyncStatusRepository(store).run {
            setAuto(true)
            setWifiOnly(false)
            keepEarlierDefaults()
        }
        assertEquals(true to false, status().run { autoEnabled to wifiOnly })
    }

    @Test
    fun reset_forgetsEverything() {
        KeyValueSyncStatusRepository(store).run {
            setAuto(false)
            setWifiOnly(true)
            recordSuccess(sent = 3, received = 2, atEpochMillis = 1_000)
            reset()
        }
        assertEquals(SyncStatus(), status())
    }
}
