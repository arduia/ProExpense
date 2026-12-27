package com.arduia.expense.storage

import com.arduia.expense.data.StorageState
import com.arduia.expense.data.StorageState.Failed
import com.arduia.expense.data.StorageState.Opening
import com.arduia.expense.data.StorageState.Ready
import com.arduia.expense.data.StorageState.Updating
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

// REQ-SYNC-3 R35, C49 — the start screen is told every step, and a failed update can be tried again.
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
    fun aFailedUpdateWaitsForTryAgain_thenOpensOnce() {
        val seen = mutableListOf<StorageState>()
        lateinit var opener: StorageOpener<String>
        opener =
            StorageOpener(Dispatchers.Unconfined) { onUpdate ->
                onUpdate()
                seen += opener.state.value
                if (++tries < 3) throw IOException("full")
                storage
            }
        opener.start()
        repeat(3) {
            seen += opener.state.value
            opener.retry()
        }
        assertEquals(listOf(Updating, Failed, Updating, Failed, Updating, Ready), seen)
        assertEquals(3, tries)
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
