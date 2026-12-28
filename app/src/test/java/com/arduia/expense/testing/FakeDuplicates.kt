package com.arduia.expense.testing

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
import com.arduia.expense.feature.sync.DuplicateController
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import java.util.Calendar

/** "Same expense?" with its real controller; [readGate] and [answerGate] hold the storage back. */
internal class FakeDuplicates(
    vararg pairs: DuplicatePair,
) : DuplicateCheckRepository {
    val pairs = MutableStateFlow(pairs.toList())
    var readGate: CompletableDeferred<Unit>? = null
    var answerGate: CompletableDeferred<Unit>? = null
    var fails = false
    val controller =
        DuplicateController(
            scope = CoroutineScope(Dispatchers.Unconfined),
            duplicates = this,
            categories =
                mockk<CategoryRepository> {
                    every { observeAll() } returns flowOf(listOf(Category(CategoryId("transport"), "Transport")))
                },
        )

    override fun observePairs() = pairs.onStart { readGate?.await() }

    override suspend fun keepBoth(pair: DuplicatePair): Result<Unit> = answer(pair, Unit)

    override suspend fun keepOne(pair: DuplicatePair): Result<RemovedDuplicate> =
        answer(pair, RemovedDuplicate(pair, false, emptyList(), emptyList(), false, false))

    override suspend fun undo(removed: RemovedDuplicate): Result<Unit> {
        pairs.value = listOf(removed.pair) + pairs.value
        return Result.Success(Unit)
    }

    private suspend fun <T> answer(
        pair: DuplicatePair,
        result: T,
    ): Result<T> {
        answerGate?.await()
        if (fails) return Result.Error("no")
        pairs.value = pairs.value - pair
        return Result.Success(result)
    }

    companion object {
        fun entry(
            id: String,
            note: String? = "Taxi home",
            minute: Int = 10,
            phone: String? = "Pixel 9",
            isThisPhone: Boolean = false,
            cents: Long = 1_250,
        ): DuplicateEntry {
            val money = Money(Amount(cents), CurrencyCode("USD"))
            // A day of this year, so the images do not change with the calendar.
            val at = Calendar.getInstance().apply { set(get(Calendar.YEAR), Calendar.JANUARY, 1, 18, minute, 0) }
            val record =
                FinanceRecord(
                    RecordId(id),
                    money,
                    money,
                    CategoryId("transport"),
                    RecordType.EXPENSE,
                    note,
                    at.timeInMillis,
                )
            return DuplicateEntry(record, phone, isThisPhone)
        }

        fun pair(
            name: String,
            note: String = "Taxi home",
        ) = DuplicatePair(
            entry("$name-1", note, isThisPhone = true),
            entry("$name-2", "Taxi", minute = 25, phone = "Galaxy A54"),
        )
    }
}
