package com.arduia.expense.feature.logging

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CivilDate
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.DueItem
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class FakeRepeatRuleRepository : RepeatRuleRepository {
    val rules = MutableStateFlow<List<RepeatRule>>(emptyList())

    override fun observeActive(): Flow<List<RepeatRule>> = rules.map { all -> all.filter { it.isActive } }

    override suspend fun getAll(): Result<List<RepeatRule>> = Result.Success(rules.value)

    override suspend fun getById(id: RepeatRuleId): Result<RepeatRule?> = Result.Success(rules.value.firstOrNull { it.id == id })

    override suspend fun getForRecord(recordId: RecordId): Result<RepeatRule?> =
        Result.Success(rules.value.firstOrNull { it.sourceRecordId == recordId && it.isActive })

    override suspend fun upsert(rule: RepeatRule): Result<Unit> {
        rules.value = rules.value.filterNot { it.id == rule.id } + rule
        return Result.Success(Unit)
    }

    override suspend fun setNextDue(
        id: RepeatRuleId,
        nextDueEpochDay: Long,
    ): Result<Unit> = edit(id) { it.copy(nextDueEpochDay = nextDueEpochDay) }

    override suspend fun stop(id: RepeatRuleId): Result<Unit> = edit(id) { it.copy(isActive = false) }

    override suspend fun stopForRecord(recordId: RecordId): Result<Unit> {
        rules.value = rules.value.map { if (it.sourceRecordId == recordId) it.copy(isActive = false) else it }
        return Result.Success(Unit)
    }

    private fun edit(
        id: RepeatRuleId,
        change: (RepeatRule) -> RepeatRule,
    ): Result<Unit> {
        rules.value = rules.value.map { if (it.id == id) change(it) else it }
        return Result.Success(Unit)
    }
}

private class DeletingRecordRepository(
    private val deleteResult: Result<Unit>,
) : FinanceRecordRepository {
    val deleted = mutableListOf<RecordId>()

    override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(emptyList())

    override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(null)

    override suspend fun upsert(record: FinanceRecord): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(id: RecordId): Result<Unit> {
        if (deleteResult is Result.Success) deleted += id
        return deleteResult
    }

    override fun observeAll(): Flow<List<FinanceRecord>> = MutableStateFlow(emptyList())

    override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = Result.Success(true)

    override suspend fun getRecordsPage(
        filter: RecordPageFilter,
        cursor: RecordPageCursor?,
        limit: Int,
    ): Result<List<FinanceRecord>> = Result.Success(emptyList())

    override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> = Result.Success(false)

    override fun observeChangeSignal() = MutableStateFlow(RecordChangeSignal(0L, 0L))
}

class RepeatUseCasesTest {
    private val utc = TimeZone.UTC
    private val repo = FakeRepeatRuleRepository()
    private val setRepeat = SetRepeatUseCase(repo, newId = { "rule-1" }, timeZone = { utc })

    private fun day(
        y: Int,
        m: Int,
        d: Int,
    ) = CivilDate(y, m, d).toEpochDay()

    private fun record(
        y: Int,
        m: Int,
        d: Int,
        type: RecordType = RecordType.EXPENSE,
    ) = FinanceRecord(
        id = RecordId("rec-1"),
        money = Money(Amount(65_000), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(65_000), CurrencyCode("USD")),
        categoryId = CategoryId("home"),
        type = type,
        note = "Rent",
        recordedAtEpochMillis = LocalDateTime(y, m, d, 9, 0).toInstant(utc).toEpochMilliseconds(),
    )

    // R4: Monthly on an entry dated Dec 1 is first due Jan 1, with the entry's fields copied.
    @Test
    fun setRepeat_monthly_firstDueIsNextMonth() =
        runTest {
            val rule = (setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY) as Result.Success).data!!
            assertEquals(day(2026, 1, 1), rule.nextDueEpochDay)
            assertEquals("Rent", rule.note)
            assertEquals(RecordId("rec-1"), rule.sourceRecordId)
        }

    @Test
    fun setRepeat_yearly_usesTheEntrysMonth() =
        runTest {
            val rule = (setRepeat(record(2024, 2, 29), RepeatFrequency.YEARLY) as Result.Success).data!!
            assertEquals(2, rule.anchorMonth)
            assertEquals(day(2025, 2, 28), rule.nextDueEpochDay)
        }

    // R4: Off is the same as Stop repeating.
    @Test
    fun setRepeat_off_stopsTheRule() =
        runTest {
            setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY)
            assertNull((setRepeat(record(2025, 12, 1), null) as Result.Success).data)
            assertTrue(repo.observeActive().first().isEmpty())
        }

    @Test
    fun setRepeat_onIncome_isRejected() =
        runTest {
            assertIs<Result.Error>(setRepeat(record(2025, 12, 1, RecordType.INCOME), RepeatFrequency.MONTHLY))
            assertTrue(repo.rules.value.isEmpty())
        }

    @Test
    fun setRepeat_switchMonthlyToYearly_keepsOneRule() =
        runTest {
            setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY)
            setRepeat(record(2025, 12, 1), RepeatFrequency.YEARLY)
            assertEquals(1, repo.rules.value.size)
            assertEquals(
                RepeatFrequency.YEARLY,
                repo.rules.value
                    .single()
                    .frequency,
            )
        }

    // R5: the Due card lists rules due by today.
    @Test
    fun observeDueItems_derivesFromActiveRules() =
        runTest {
            setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY)
            val observe = ObserveDueItemsUseCase(repo) { day(2026, 1, 3) }
            val items = observe().first()
            assertEquals(1, items.size)
            assertTrue(items.single().overdue)
            assertTrue(ObserveDueItemsUseCase(repo) { day(2025, 12, 31) }().first().isEmpty())
        }

    // R4: Skip moves past the date; Undo puts it back.
    @Test
    fun skip_thenUndo_restoresTheDate() =
        runTest {
            val rule = (setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY) as Result.Success).data!!
            val item = DueItem(rule, rule.nextDueEpochDay, overdue = false)
            val previous = (SkipDueUseCase(repo)(item) as Result.Success).data
            assertEquals(
                day(2026, 2, 1),
                repo.rules.value
                    .single()
                    .nextDueEpochDay,
            )
            UndoSkipUseCase(repo)(rule.id, previous)
            assertEquals(
                day(2026, 1, 1),
                repo.rules.value
                    .single()
                    .nextDueEpochDay,
            )
        }

    // TD Q2: Log advances from the logged due date, not from today; a repeat call does nothing.
    @Test
    fun markDueLogged_advancesFromDueDateOnce() =
        runTest {
            val rule = (setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY) as Result.Success).data!!
            val markLogged = MarkDueLoggedUseCase(repo)
            markLogged(rule.id, day(2026, 1, 1))
            markLogged(rule.id, day(2026, 1, 1))
            assertEquals(
                day(2026, 2, 1),
                repo.rules.value
                    .single()
                    .nextDueEpochDay,
            )
        }

    @Test
    fun stopRepeat_removesFromDue() =
        runTest {
            val rule = (setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY) as Result.Success).data!!
            StopRepeatUseCase(repo)(rule.id)
            assertTrue(repo.observeActive().first().isEmpty())
        }

    // D9: deleting the entry stops its repeat; a failed delete changes nothing.
    @Test
    fun deleteRecord_stopsItsRepeat_onlyWhenDeleted() =
        runTest {
            setRepeat(record(2025, 12, 1), RepeatFrequency.MONTHLY)
            DeleteRecordUseCase(DeletingRecordRepository(Result.Error("disk")), repo)(RecordId("rec-1"))
            assertEquals(1, repo.observeActive().first().size)
            val records = DeletingRecordRepository(Result.Success(Unit))
            DeleteRecordUseCase(records, repo)(RecordId("rec-1"))
            assertEquals(listOf(RecordId("rec-1")), records.deleted)
            assertTrue(repo.observeActive().first().isEmpty())
        }

    @Test
    fun dueDateTimeMillis_keepsDueDayWithCurrentTime() {
        val now = LocalDateTime(2026, 1, 20, 14, 30).toInstant(utc).toEpochMilliseconds()
        val dated = dueDateTimeMillis(day(2026, 1, 1), now, utc)
        assertEquals(LocalDateTime(2026, 1, 1, 14, 30).toInstant(utc).toEpochMilliseconds(), dated)
        assertEquals(day(2026, 1, 1), localEpochDay(dated, utc))
    }
}
