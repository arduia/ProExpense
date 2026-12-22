package com.arduia.expense.data

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** US-HIS-7 Scenarios 3 and 4. */
class DeleteWithUndoTest {
    private val usd = CurrencyCode("USD")

    private fun record(link: RecordLink = RecordLink.None) =
        FinanceRecord(
            id = RecordId("r"),
            money = Money(Amount(500), usd),
            homeCurrencyMoney = Money(Amount(500), usd),
            categoryId = CategoryId("food"),
            type = RecordType.EXPENSE,
            note = "Lunch",
            recordedAtEpochMillis = 1_000,
            link = link,
        )

    @Test
    fun plainEntry_isDeletedAtOnce_andUndoRestoresTheSameEntry() =
        runTest {
            val records = Records(record())
            val delete = DeleteWithUndo(records, Rules())

            val outcome = delete.request(RecordId("r"))

            assertEquals(DeleteWithUndo.Outcome.Deleted(record()), outcome)
            assertTrue(records.stored.isEmpty())
            delete.undo((outcome as DeleteWithUndo.Outcome.Deleted).record)
            assertEquals(listOf(record()), records.stored)
        }

    @Test
    fun repeatingEntry_asksFirst_andStaysUntilConfirmed() =
        runTest {
            val records = Records(record())
            val delete = DeleteWithUndo(records, Rules(repeats = true))

            assertEquals(DeleteWithUndo.Outcome.NeedsConfirmation(repeats = true), delete.request(RecordId("r")))
            assertEquals(1, records.stored.size)
        }

    @Test
    fun planEntry_asksFirst() =
        runTest {
            val records = Records(record(RecordLink.ToPlan(PlanId("bali"))))

            assertEquals(
                DeleteWithUndo.Outcome.NeedsConfirmation(repeats = false),
                DeleteWithUndo(records, Rules()).request(RecordId("r")),
            )
            assertEquals(1, records.stored.size)
        }

    @Test
    fun missingEntryOrFailedDelete_isReported() =
        runTest {
            assertEquals(DeleteWithUndo.Outcome.Failed, DeleteWithUndo(Records(), Rules()).request(RecordId("r")))
            val failing = Records(record(), failDelete = true)
            assertEquals(DeleteWithUndo.Outcome.Failed, DeleteWithUndo(failing, Rules()).request(RecordId("r")))
        }

    private class Records(
        vararg initial: FinanceRecord,
        private val failDelete: Boolean = false,
    ) : FinanceRecordRepository {
        val stored = initial.toMutableList()

        override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(stored)

        override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(stored.firstOrNull { it.id == id })

        override suspend fun upsert(record: FinanceRecord): Result<Unit> = Result.Success(Unit)

        override suspend fun delete(id: RecordId): Result<Unit> {
            if (failDelete) return Result.Error("disk")
            stored.removeAll { it.id == id }
            return Result.Success(Unit)
        }

        override suspend fun restore(record: FinanceRecord): Result<Unit> {
            stored += record
            return Result.Success(Unit)
        }

        override fun observeAll(): Flow<List<FinanceRecord>> = emptyFlow()

        override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = Result.Success(true)

        override suspend fun getRecordsPage(
            filter: RecordPageFilter,
            cursor: RecordPageCursor?,
            limit: Int,
        ): Result<List<FinanceRecord>> = Result.Success(stored)

        override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> = Result.Success(false)

        override fun observeChangeSignal(): Flow<RecordChangeSignal> = emptyFlow()
    }

    private inner class Rules(
        private val repeats: Boolean = false,
    ) : RepeatRuleRepository {
        private val rule =
            RepeatRule(
                id = RepeatRuleId("rule"),
                sourceRecordId = RecordId("r"),
                money = Money(Amount(500), usd),
                categoryId = CategoryId("food"),
                note = null,
                frequency = RepeatFrequency.MONTHLY,
                anchorDay = 1,
                anchorMonth = null,
                nextDueEpochDay = 0,
            )

        override fun observeActive(): Flow<List<RepeatRule>> = emptyFlow()

        override suspend fun getAll(): Result<List<RepeatRule>> = Result.Success(emptyList())

        override suspend fun getById(id: RepeatRuleId): Result<RepeatRule?> = Result.Success(null)

        override suspend fun getForRecord(recordId: RecordId): Result<RepeatRule?> = Result.Success(rule.takeIf { repeats })

        override suspend fun upsert(rule: RepeatRule): Result<Unit> = Result.Success(Unit)

        override suspend fun setNextDue(
            id: RepeatRuleId,
            nextDueEpochDay: Long,
        ): Result<Unit> = Result.Success(Unit)

        override suspend fun stop(id: RepeatRuleId): Result<Unit> = Result.Success(Unit)

        override suspend fun stopForRecord(recordId: RecordId): Result<Unit> = Result.Success(Unit)
    }
}
