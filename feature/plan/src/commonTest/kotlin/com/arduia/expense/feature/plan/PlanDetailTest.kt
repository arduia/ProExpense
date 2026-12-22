package com.arduia.expense.feature.plan

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Answers only when the test says so, so the in-between states exist. */
internal class SlowRecords : FinanceRecordRepository {
    val rows = MutableSharedFlow<List<FinanceRecord>>(replay = 1)

    override fun observeAll(): Flow<List<FinanceRecord>> = rows

    override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(emptyList())

    override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(null)

    override suspend fun upsert(record: FinanceRecord): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(id: RecordId): Result<Unit> = Result.Success(Unit)

    override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = Result.Success(true)

    override suspend fun getRecordsPage(
        filter: RecordPageFilter,
        cursor: RecordPageCursor?,
        limit: Int,
    ): Result<List<FinanceRecord>> = Result.Success(emptyList())

    override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> = Result.Success(false)

    override fun observeChangeSignal(): Flow<RecordChangeSignal> = flowOf(RecordChangeSignal(0, 0))
}

internal object NoItems : PlanItemRepository {
    override fun observe(planId: PlanId) = flowOf(emptyList<PlanItem>())

    override fun observeAll() = flowOf(emptyList<PlanItem>())

    override suspend fun upsert(item: PlanItem): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(itemId: String): Result<Unit> = Result.Success(Unit)

    override suspend fun confirmBought(
        itemId: String,
        record: FinanceRecord?,
    ): Result<Boolean> = Result.Success(true)
}

// REQ-PLN-5 state matrix: plan page — loading, loaded, missing; fund removal; archived name
class PlanDetailTest {
    private val pid = PlanId("g1")
    private val plans = FakePlans(listOf(Plan(pid, "Penang", PlanType.GROUP, usd, 100_000L)))
    private val records = SlowRecords()
    private val group = FakeGroup()
    private val observe = ObservePlanDetail(plans, records, NoItems, group)

    @Test
    fun thePageLoadsUntilEverySourceAnsweredThenShowsThePlanAndClosesWhenItIsDeleted() =
        runTest {
            val seen = mutableListOf<PlanDetailState>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { observe(pid).toList(seen) }
            assertEquals(listOf<PlanDetailState>(PlanDetailState.Loading), seen)

            records.rows.emit(listOf(record("g1", 500), record("other", 900)))
            val loaded = assertIs<PlanDetailState.Loaded>(seen.last())
            assertEquals(
                listOf(500L),
                loaded.detail.linked.map {
                    it.money.amount.valueInCents
                },
            )
            assertEquals(2, seen.size)

            plans.delete(pid)
            assertEquals(PlanDetailState.Missing, seen.last())
            job.cancel()
        }

    @Test
    fun removingAFundEntryTakesOnlyThatEntryOut() =
        runTest {
            val useCases = GroupUseCases(plans, group, PlanUseCases(plans) { "x" }, { "x" }, now = { 1L })
            group.setPeople(pid, listOf(PlanPerson(pid, "me", true), PlanPerson(pid, "min")))
            group.fund.value = listOf(FundEntry("f1", pid, "min", 100), FundEntry("f2", pid, "min", 200))

            assertIs<GroupResult.Done>(useCases.removeFund(pid, "f1"))

            assertEquals(listOf("f2"), group.fund.value.map { it.id })
        }

    @Test
    fun anArchivedPlanWithTheSameNameIsNamedAsSuch() =
        runTest {
            val old = plans.state.value.single()
            plans.upsert(old.copy(archived = true))

            val result = PlanUseCases(plans) { "x" }.create(PlanType.TRIP, "penang", usd, null, null, null)

            assertEquals(PlanSaveResult.Invalid(PlanInputError.DUPLICATE_ARCHIVED_NAME), result)
        }
}
