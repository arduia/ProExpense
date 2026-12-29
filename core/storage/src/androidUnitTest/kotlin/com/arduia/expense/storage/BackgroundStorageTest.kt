package com.arduia.expense.storage

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import com.arduia.expense.storage.repository.AppMetaSnapshot
import com.arduia.expense.storage.repository.oldDatabase
import com.arduia.expense.storage.repository.update
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-SYNC-3 R35, C49 — the app opens, locked, while the database is updated; records arrive when it is done.
@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundStorageTest {
    private val kept = mutableMapOf<String, String>()
    private val store =
        object : PlatformKeyValueStore {
            override fun getString(key: String) = kept[key]

            override fun putString(
                key: String,
                value: String,
            ) {
                kept[key] = value
            }

            override fun getBoolean(
                key: String,
                default: Boolean,
            ) = default

            override fun putBoolean(
                key: String,
                value: Boolean,
            ) = Unit

            override fun remove(key: String) {
                kept -= key
            }
        }
    private val before = AppMetaSnapshot.DEFAULT.copy(pinHash = "hash", themeMode = "dark", failedAttemptCount = 1)

    /** An update of which the first try fails, so there is time before the second one a second later. */
    private fun TestScope.storage(
        settings: AppMetaSnapshot? = before,
        failures: Int = 1,
    ): BackgroundStorage {
        var tries = 0
        val dispatcher = StandardTestDispatcher(testScheduler)
        return BackgroundStorage(store, {}, dispatcher, dispatcher) { onUpdate ->
            onUpdate(settings)
            if (++tries <= failures) throw IOException("not yet")
            updated()
        }
    }

    private fun updated(): SqlDriver =
        oldDatabase(6).also {
            it.execute(
                null,
                "INSERT INTO app_meta(id, home_currency_code, failed_attempt_count, biometric_enrolled, pin_hash, " +
                    "theme_mode) " +
                    "VALUES (1, 'USD', 1, 0, 'hash', 'dark')",
                0,
            )
            it.update(from = 6)
        }

    @Test
    fun thePinIsKnownDuringTheUpdate_andTheRecordsWaitForItsEnd() =
        runTest {
            val background = storage()
            val storage = background.storage
            val seen = mutableListOf<List<Friend>>()
            val friends = launch { storage.friendRepository.observeAll().collect { seen += it } }
            background.opener.start()
            runCurrent()
            assertEquals("hash", storage.appMetaStore.read().pinHash)
            assertTrue(storage.securityStateReader.hasPinConfigured())
            assertTrue(seen.isEmpty())
            advanceTimeBy(1_001)
            runCurrent()
            assertEquals(listOf(emptyList()), seen)
            storage.friendRepository.ensure("Aye")
            runCurrent()
            assertEquals(listOf("Aye"), seen.last().map { it.name })
            friends.cancel()
        }

    @Test
    fun whatIsSavedDuringTheUpdateIsStoredAfterIt() =
        runTest {
            val background = storage()
            background.opener.start()
            runCurrent()
            val saving = async { background.storage.friendRepository.ensure("Aye") }
            val theme = async { background.storage.appMetaStore.update { it.copy(themeMode = "light") } }
            runCurrent()
            assertFalse(saving.isCompleted || theme.isCompleted)
            assertEquals(
                "dark",
                background.storage.appMetaStore
                    .read()
                    .themeMode,
            )
            advanceTimeBy(1_001)
            assertTrue(saving.await() is Result.Success)
            theme.await()
            assertEquals(1, (background.storage.friendRepository.getAll() as Result.Success).data.size)
            assertEquals(
                "light",
                background.storage.appMetaStore
                    .read()
                    .themeMode,
            )
        }

    @Test
    fun wrongPinsCountDuringTheUpdate_andAfterTheAppWasClosedInTheMiddleOfIt() =
        runTest {
            val first = storage(failures = 3).also { it.opener.start() }
            runCurrent()
            first.storage.appMetaStore.update { it.copy(failedAttemptCount = 5, lockoutUntil = 99) }
            assertEquals(
                5,
                first.storage.appMetaStore
                    .read()
                    .failedAttemptCount,
            )

            val second = storage()
            second.opener.start()
            runCurrent()
            assertEquals(
                5,
                second.storage.appMetaStore
                    .read()
                    .failedAttemptCount,
            )
            assertEquals(
                99,
                second.storage.appMetaStore
                    .read()
                    .lockoutUntil,
            )
            advanceTimeBy(1_001)
            runCurrent()
            val stored = second.storage.appMetaStore.read()
            assertEquals(5, stored.failedAttemptCount)
            assertEquals(99, stored.lockoutUntil)
            assertEquals("hash", stored.pinHash)

            second.storage.lockoutRepository.resetLockout()
            val third = storage(failures = 0).also { it.opener.start() }
            runCurrent()
            assertEquals(
                1,
                third.storage.appMetaStore
                    .read()
                    .failedAttemptCount,
            )
            assertNull(
                third.storage.appMetaStore
                    .read()
                    .lockoutUntil,
            )
        }

    @Test
    fun aPinThatCannotBeReadYetIsWaitedFor_neverTakenAsNone() =
        runTest {
            val background = storage(settings = null)
            val hasPin = async { background.storage.securityStateReader.hasPinConfigured() }
            runCurrent()
            background.opener.start()
            runCurrent()
            assertFalse(hasPin.isCompleted)
            advanceTimeBy(1_001)
            assertTrue(hasPin.await())
        }
}
