package com.arduia.expense.storage

import com.arduia.expense.data.StorageState
import com.arduia.expense.data.StorageState.Opening
import com.arduia.expense.data.StorageState.Ready
import com.arduia.expense.data.StorageState.Updating
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

// REQ-SYNC-3 R35, C49 — the start screen is told every step, and a failed update repeats itself.
@OptIn(ExperimentalCoroutinesApi::class)
class StorageOpenerTest {
    private val storage = "database"
    private var tries = 0

    @Test
    fun withoutAnUpdateItOnlyOpens() =
        runTest {
            val opener = StorageOpener(Dispatchers.Unconfined) { storage }
            assertEquals(listOf(Opening, Ready), statesOf(opener) { opener.start() })
            assertSame(storage, opener.open())
        }

    @Test
    fun aFailedUpdateIsRepeatedByItself_andStaysAnUpdateUntilItIsDone() =
        runTest {
            val opener =
                StorageOpener(StandardTestDispatcher(testScheduler)) { onUpdate ->
                    onUpdate()
                    if (++tries < 4) throw IOException("full")
                    storage
                }
            val seen =
                statesOf(opener) {
                    opener.start()
                    runCurrent()
                    assertEquals(1, tries)
                    advanceTimeBy(1_001)
                    assertEquals(2, tries)
                    advanceTimeBy(2_000)
                    assertEquals(3, tries)
                    advanceUntilIdle()
                }
            assertEquals(listOf(Opening, Updating, Ready), seen)
            assertEquals(4, tries)
            assertSame(storage, opener.open())
        }

    @Test
    fun theTriesOfAnUpdateThatKeepsFailing_comeOnceAMinute() =
        runTest {
            val opener =
                StorageOpener<String>(StandardTestDispatcher(testScheduler)) { onUpdate ->
                    onUpdate()
                    if (++tries > 20) "done" else error("full")
                }
            opener.start()
            advanceTimeBy(120_000)
            val before = tries
            advanceTimeBy(60_000)
            assertEquals(before + 1, tries)
            assertEquals(Updating, opener.state.value)
            advanceUntilIdle()
        }

    @Test
    fun aFailureWithoutAnUpdateIsNotShownAsOne() {
        val opener = StorageOpener<String>(Dispatchers.Unconfined) { error("no key") }
        assertFailsWith<IllegalStateException> { opener.open() }
        assertEquals(Opening, opener.state.value)
    }

    private suspend fun TestScope.statesOf(
        opener: StorageOpener<*>,
        act: () -> Unit,
    ): List<StorageState> {
        val seen = mutableListOf<StorageState>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { opener.state.collect { seen += it } }
        act()
        job.cancel()
        return seen
    }
}
