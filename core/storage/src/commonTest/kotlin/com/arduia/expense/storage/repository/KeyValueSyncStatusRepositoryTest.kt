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

            override fun remove(key: String) {
                texts -= key
                switches -= key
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

    // REQ-SYNC-3 C56: the PIN is still needed after a sync that failed for another reason, also after a restart.
    @Test
    fun theNeedForThePin_isKeptUntilItIsEntered() {
        KeyValueSyncStatusRepository(store).run {
            recordFailure(SyncFailureKind.PIN_NEEDED, atEpochMillis = 1_000)
            recordFailure(SyncFailureKind.OFFLINE, atEpochMillis = 2_000)
        }
        assertEquals(true to SyncFailureKind.OFFLINE, status().run { pinNeeded to lastFailure })
        KeyValueSyncStatusRepository(store).pinEntered()
        assertEquals(false to SyncFailureKind.OFFLINE, status().run { pinNeeded to lastFailure })
    }

    @Test
    fun theNeedForThePin_endsWithTheFailureThatSaidSo() {
        KeyValueSyncStatusRepository(store).run {
            recordFailure(SyncFailureKind.PIN_NEEDED, atEpochMillis = 1_000)
            pinEntered()
        }
        assertEquals(false to null, status().run { pinNeeded to lastFailure })
    }

    @Test
    fun aFinishedSync_needsNoPin() {
        KeyValueSyncStatusRepository(store).run {
            recordFailure(SyncFailureKind.PIN_NEEDED, atEpochMillis = 1_000)
            recordSuccess(sent = 0, received = 2, atEpochMillis = 2_000)
        }
        assertEquals(false, status().pinNeeded)
    }

    @Test
    fun aPhoneThatWaitedBeforeTheUpdate_stillNeedsThePin() {
        texts["sync_last_failure"] = "PIN_NEEDED,1000"
        assertEquals(true, status().pinNeeded)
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

    // REQ-MORE-5 R16: said until it was seen, also after a restart; the reason itself stays with Records.
    @Test
    fun aCopyDeletedElsewhere_isSaidUntilItWasSeen() {
        val status = KeyValueSyncStatusRepository(store)
        status.recordFailure(SyncFailureKind.COPY_DELETED, 5)
        status.recordFailure(SyncFailureKind.OFFLINE, 6)
        assertEquals(true, KeyValueSyncStatusRepository(store).status.value.isCopyDeleted)
        status.copyDeletionSeen()
        assertEquals(false, KeyValueSyncStatusRepository(store).status.value.isCopyDeleted)
    }

    // REQ-MORE-5 R15: an unfinished deletion is known after a restart, and ends when a new copy is wanted.
    @Test
    fun anUnfinishedDeletion_isRemembered_untilANewCopyIsWanted() {
        val status = KeyValueSyncStatusRepository(store)
        status.setDeletionOpen(true)
        status.recordFailure(SyncFailureKind.COPY_DELETED, 5)
        val later = KeyValueSyncStatusRepository(store)
        assertEquals(true, later.status.value.isDeletionOpen)
        later.copyWanted()
        val wanted = KeyValueSyncStatusRepository(store).status.value
        assertEquals(false, wanted.isDeletionOpen || wanted.isCopyDeleted)
        assertNull(wanted.lastFailure)
    }

    @Test
    fun reset_forgetsEverything() {
        KeyValueSyncStatusRepository(store).run {
            setAuto(false)
            setWifiOnly(true)
            recordSuccess(sent = 3, received = 2, atEpochMillis = 1_000)
            recordFailure(SyncFailureKind.PIN_NEEDED, atEpochMillis = 2_000)
            reset()
        }
        assertEquals(SyncStatus(), status())
    }
}
