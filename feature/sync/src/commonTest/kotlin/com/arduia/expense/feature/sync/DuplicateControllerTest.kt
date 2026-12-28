package com.arduia.expense.feature.sync

import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.data.DuplicateCheckRepository
import com.arduia.expense.data.DuplicateEntry
import com.arduia.expense.data.DuplicatePair
import com.arduia.expense.data.RemovedDuplicate
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Pairs in memory; [answerGate] holds an answer back so that what is shown meanwhile exists in the test. */
private class FakePairs(
    vararg pairs: DuplicatePair,
) : DuplicateCheckRepository {
    val pairs = MutableStateFlow(pairs.toList())
    var readGate: CompletableDeferred<Unit>? = null
    var answerGate: CompletableDeferred<Unit>? = null
    var fails = false
    val answers = mutableListOf<String>()

    override fun observePairs() = pairs.onStart { readGate?.await() }

    override suspend fun keepBoth(pair: DuplicatePair): Result<Unit> = answer("both", pair) { }

    override suspend fun keepOne(pair: DuplicatePair): Result<RemovedDuplicate> =
        answer("one", pair) { RemovedDuplicate(pair, false, emptyList(), emptyList(), false, false) }

    override suspend fun undo(removed: RemovedDuplicate): Result<Unit> {
        if (fails) return Result.Error("no")
        pairs.value = listOf(removed.pair) + pairs.value
        return Result.Success(Unit)
    }

    private suspend fun <T> answer(
        what: String,
        pair: DuplicatePair,
        result: () -> T,
    ): Result<T> {
        answers += "$what ${pair.id}"
        answerGate?.await()
        if (fails) return Result.Error("no")
        pairs.value = pairs.value - pair
        return Result.Success(result())
    }
}

private class FakeNames : CategoryRepository {
    private val food = Category(CategoryId("food"), "Food")

    override suspend fun getAll(): Result<List<Category>> = Result.Success(listOf(food))

    override suspend fun upsert(category: Category): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(id: CategoryId): Result<Unit> = Result.Success(Unit)

    override suspend fun reorder(orderedIds: List<CategoryId>): Result<Unit> = Result.Success(Unit)

    override fun observeAll() = MutableStateFlow(listOf(food))
}

/** REQ-SYNC-3 R17: every state between a tap and its answer. */
@OptIn(ExperimentalCoroutinesApi::class)
class DuplicateControllerTest {
    private val first = pair("a", "b")
    private val second = pair("c", "d")
    private val fake = FakePairs(first, second)
    private val seen = mutableListOf<DuplicateUiState>()
    private val answered = mutableListOf<DuplicateAnswered>()

    private fun entry(id: String) =
        Money(Amount(1_250), CurrencyCode("USD")).let {
            DuplicateEntry(FinanceRecord(RecordId(id), it, it, CategoryId("food"), RecordType.EXPENSE, null, 1), null, false)
        }

    private fun pair(
        a: String,
        b: String,
    ) = DuplicatePair(entry(a), entry(b))

    private fun test(block: suspend TestScope.(DuplicateController) -> Unit) =
        runTest(UnconfinedTestDispatcher()) {
            val controller = DuplicateController(backgroundScope, fake, FakeNames())
            backgroundScope.launch { controller.state.toList(seen) }
            backgroundScope.launch { controller.answered.toList(answered) }
            block(controller)
        }

    private val shown get() =
        seen.map {
            when (it) {
                is DuplicateUiState.Asking -> it.pair.id + (if (it.isAnswering) " busy" else "") + " of ${it.left}"
                else -> it.toString()
            }
        }

    @Test
    fun nothingIsSaid_beforeThePairsAreRead() {
        fake.pairs.value = emptyList()
        fake.readGate = CompletableDeferred()
        test {
            assertTrue(seen.isEmpty(), "the screen keeps its ring")
            fake.readGate?.complete(Unit)
            assertEquals(listOf<DuplicateUiState>(DuplicateUiState.Nothing), seen)
        }
    }

    @Test
    fun keepOne_holdsThePair_thenShowsTheNext_andNeverNothingLeft() =
        test { controller ->
            fake.answerGate = CompletableDeferred()
            controller.keepOne(first)
            controller.keepOne(first)
            controller.keepBoth(first)
            fake.answerGate?.complete(Unit)
            assertEquals(listOf("one a b"), fake.answers, "one tap, one answer")
            assertEquals(listOf("a b of 2", "a b busy of 2", "c d of 1"), shown)
            assertIs<DuplicateAnswered.Removed>(answered.single())
        }

    @Test
    fun undo_bringsThePairBackFirst() =
        test { controller ->
            controller.keepOne(first)
            controller.undo(assertIs<DuplicateAnswered.Removed>(answered.single()).removed)
            assertEquals("a b of 2", shown.last())
            assertTrue(DuplicateUiState.Nothing !in seen)
        }

    @Test
    fun theLastAnswer_endsWithNothingLeft() =
        test { controller ->
            controller.keepBoth(first)
            controller.keepBoth(second)
            assertEquals(DuplicateUiState.Nothing, seen.last())
            assertEquals(1, seen.count { it == DuplicateUiState.Nothing })
            assertTrue(answered.isEmpty(), "Keep both changes nothing that needs a message")
        }

    @Test
    fun aFailedAnswer_isSaid_andThePairCanBeAnsweredAgain() =
        test { controller ->
            fake.fails = true
            controller.keepOne(first)
            assertEquals(listOf<DuplicateAnswered>(DuplicateAnswered.Failed), answered)
            assertEquals("a b of 2", shown.last())
            fake.fails = false
            controller.keepOne(first)
            assertEquals("c d of 1", shown.last())
        }

    @Test
    fun theCategoryIsFoundForAnEntry() =
        test {
            val asking = assertIs<DuplicateUiState.Asking>(seen.last())
            assertEquals("Food", asking.categoryOf(asking.pair.earlier)?.name)
        }
}
