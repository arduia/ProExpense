package com.arduia.expense.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** REQ-MORE-5 R11, R12, R19. */
@OptIn(ExperimentalCoroutinesApi::class)
class StartOverTest {
    private val log = mutableListOf<String>()
    private var hold: CompletableDeferred<Unit>? = null
    private var isFailing = false

    private val mark =
        object : StartOverMark {
            override var isSet = false
                set(value) {
                    field = value
                    log += if (value) "mark" else "unmark"
                }
        }

    private val cloud =
        object : CloudRecords {
            override suspend fun isOn() = true

            override suspend fun hasAccount() = true

            override suspend fun turnOff() = Unit

            override suspend fun removeAccount() {
                log += "account"
            }
        }

    private val data =
        object : ClearDataRepository {
            override fun observeAmounts(): Flow<DataAmounts> = flowOf(DataAmounts())

            override fun observeVersion(): Flow<String> = flowOf("")

            override suspend fun clear(
                kinds: Set<DataKind>,
                inCloudToo: Boolean,
            ) = Result.Success(Unit)

            override suspend fun clearRecords(unchangedSince: Long?) = Result.Success(true)

            override suspend fun clearAll(): Result<Unit> {
                hold?.await()
                log += "data"
                return if (isFailing) Result.Error("full") else Result.Success(Unit)
            }
        }

    private val stores =
        listOf(
            PersonalDataStore { error("locked file") },
            PersonalDataStore { log += "store" },
        )

    private val startOver = StartOver(data, cloud, stores, mark)

    @Test
    fun theAccountGoesFirst_andOneStoreThatFails_doesNotKeepTheOthers() =
        runTest {
            assertIs<Result.Success<Unit>>(startOver())
            assertEquals(listOf("mark", "account", "data", "store", "unmark"), log)
        }

    @Test
    fun whenTheDatabaseFails_nothingElseIsCleared_andNoMarkIsLeft() =
        runTest {
            isFailing = true
            assertIs<Result.Error>(startOver())
            assertEquals(listOf("mark", "account", "data", "unmark"), log)
            assertFalse(startOver.isUnfinished)
        }

    @Test
    fun finish_doesNothingWithoutAMark_andEndsWhatWasInterrupted() =
        runTest {
            startOver.finish()
            assertTrue(log.isEmpty())
            mark.isSet = true
            startOver.finish()
            assertTrue("data" in log && "store" in log)
            assertFalse(startOver.isUnfinished)
        }

    @Test
    fun leavingTheScreen_doesNotStopIt_andASecondCallerOnlyWaits() =
        runTest {
            hold = CompletableDeferred()
            val screen = launch { startOver() }
            runCurrent()
            screen.cancel()
            assertTrue(startOver.isUnfinished)
            var hasFinished = false
            val second =
                launch {
                    startOver.finish()
                    hasFinished = true
                }
            runCurrent()
            assertFalse(hasFinished)
            hold?.complete(Unit)
            second.join()
            assertEquals(1, log.count { it == "data" })
        }
}
