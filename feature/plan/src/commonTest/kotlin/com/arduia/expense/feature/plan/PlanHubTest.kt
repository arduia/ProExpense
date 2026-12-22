package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal val usd = CurrencyCode("USD")

private fun plan(
    id: String,
    name: String = id,
    type: PlanType = PlanType.EVENT,
    limit: Long? = 10_000,
    end: String? = null,
    status: PlanStatus = PlanStatus.ACTIVE,
    archived: Boolean = false,
    closedAt: Long? = null,
) = Plan(
    PlanId(id),
    name,
    type,
    usd,
    limit,
    if (end !=
        null
    ) {
        "2026-01-01"
    } else {
        null
    },
    end,
    status = status,
    archived = archived,
    closedAtEpochMillis = closedAt,
)

internal fun record(
    planId: String,
    cents: Long,
    at: Long = 1,
) = FinanceRecord(
    RecordId("r$cents$at"),
    Money(Amount(cents), usd),
    Money(Amount(cents), usd),
    CategoryId("c"),
    RecordType.EXPENSE,
    null,
    at,
    RecordLink.ToPlan(PlanId(planId)),
)

// PC5 — hub ordering and filters; state matrix rows for the hub
class PlanHubTest {
    @Test
    fun activeSortsByEndDateThenUndatedByLatestExpenseAndHidesArchived() {
        val plans =
            listOf(
                plan("late", end = "2026-09-01"),
                plan("soon", end = "2026-03-01"),
                plan("undatedOld"),
                plan("undatedNew"),
                plan("hidden", archived = true),
            )
        val records = listOf(record("undatedOld", 1, at = 5), record("undatedNew", 1, at = 9))
        val ids = filterAndSort(summarize(plans, records), PlanHubFilter.ACTIVE).map { it.plan.id.value }
        assertEquals(listOf("soon", "late", "undatedNew", "undatedOld"), ids)
    }

    @Test
    fun closedSortsByClosedDateNewestFirstAndAllListsActiveThenClosed() {
        val plans =
            listOf(
                plan("a"),
                plan("c1", status = PlanStatus.CLOSED, closedAt = 10),
                plan("c2", status = PlanStatus.CLOSED, closedAt = 20),
            )
        val s = summarize(plans, emptyList())
        assertEquals(listOf("c2", "c1"), filterAndSort(s, PlanHubFilter.CLOSED).map { it.plan.id.value })
        assertEquals(listOf("a", "c2", "c1"), filterAndSort(s, PlanHubFilter.ALL).map { it.plan.id.value })
    }

    @Test
    fun spentCountsEveryLinkedRecordInFullForEventsAndGroups() {
        // REQ-PLN-4 S5, S8 — a group's Spent is its linked expenses in full, against its total budget.
        val plans = listOf(plan("e", limit = 10_000), plan("g", type = PlanType.GROUP, limit = 10_000))
        val s = summarize(plans, listOf(record("e", 2_500), record("e", 2_500, at = 2), record("g", 4_000)))
        assertEquals(5_000L, s.first { it.plan.id.value == "e" }.spentCents)
        assertEquals(50, s.first { it.plan.id.value == "e" }.progress!!.percent)
        assertEquals(4_000L, s.first { it.plan.id.value == "g" }.spentCents)
        assertEquals(40, s.first { it.plan.id.value == "g" }.progress!!.percent)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun changingTheFilterNeverEmitsAnEmptyOrLoadingStateInBetween() =
        runTest {
            val plans =
                MutableStateFlow(
                    listOf(plan("a", end = "2026-03-01"), plan("c", status = PlanStatus.CLOSED, closedAt = 1)),
                )
            val filter = MutableStateFlow(PlanHubFilter.ACTIVE)
            val seen = mutableListOf<PlanHubState>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    observePlanHub(plans, MutableStateFlow(emptyList()), filter).toList(seen)
                }
            filter.value = PlanHubFilter.CLOSED
            filter.value = PlanHubFilter.ALL
            job.cancel()
            assertIs<PlanHubState.Loading>(seen.first())
            val loaded = seen.drop(1)
            assertTrue(loaded.all { it is PlanHubState.Loaded && !it.isEmpty && !it.isFilteredEmpty })
            assertEquals(
                listOf(PlanHubFilter.ACTIVE, PlanHubFilter.CLOSED, PlanHubFilter.ALL),
                loaded.map { (it as PlanHubState.Loaded).filter },
            )
        }

    @Test
    fun filteredEmptyIsOnlyReportedWhenPlansExistButNoneMatch() {
        val loaded = PlanHubState.Loaded(PlanHubFilter.CLOSED, emptyList(), totalCount = 2, archivedCount = 0)
        assertTrue(loaded.isFilteredEmpty && !loaded.isEmpty)
        assertTrue(PlanHubState.Loaded(PlanHubFilter.ACTIVE, emptyList(), 0, 0).isEmpty)
    }
}

internal class FakePlans(
    initial: List<Plan> = emptyList(),
) : PlanRepository {
    val state = MutableStateFlow(initial)

    override fun observeAll() = state

    override suspend fun getAll(): Result<List<Plan>> = Result.Success(state.value)

    override suspend fun getById(id: PlanId): Result<Plan?> = Result.Success(state.value.firstOrNull { it.id == id })

    override suspend fun upsert(plan: Plan): Result<Unit> {
        state.value = state.value.filter { it.id != plan.id } + plan
        return Result.Success(Unit)
    }

    override suspend fun delete(id: PlanId): Result<Unit> {
        state.value = state.value.filter { it.id != id }
        return Result.Success(Unit)
    }

    override suspend fun getTripCategoryPlans(id: PlanId): Result<Map<String, Long>> = Result.Success(emptyMap())

    override suspend fun setTripCategoryPlans(
        id: PlanId,
        plannedCents: Map<String, Long>,
    ): Result<Unit> = Result.Success(Unit)

    val rates = MutableStateFlow<List<PlanRate>>(emptyList())

    override fun observeRates(id: PlanId) = rates.map { list -> list.filter { it.planId == id } }

    override suspend fun getRates(id: PlanId): Result<List<PlanRate>> =
        Result.Success(rates.value.filter { it.planId == id })
}

// PC6, PC7, PC9, PC10
class PlanUseCasesTest {
    private var n = 0
    private val repo = FakePlans()
    private val uc = PlanUseCases(repo) { "id${n++}" }

    @Test
    fun createBlocksInvalidInputAndSavesValid() =
        runTest {
            assertEquals(
                PlanSaveResult.Invalid(PlanInputError.LIMIT_REQUIRED),
                uc.create(PlanType.EVENT, "Party", usd, null, null, null),
            )
            assertIs<PlanSaveResult.Saved>(uc.create(PlanType.EVENT, "Party", usd, 5_000, null, null))
            assertEquals(
                PlanSaveResult.Invalid(PlanInputError.DUPLICATE_NAME),
                uc.create(PlanType.TRIP, "party ", usd, null, null, null),
            )
            assertIs<PlanSaveResult.Saved>(uc.create(PlanType.TRIP, "Bali", usd, null, null, null))
        }

    @Test
    fun closedPlanIsReadOnlyUntilReopened() =
        runTest {
            val id = (uc.create(PlanType.EVENT, "Party", usd, 5_000, null, null) as PlanSaveResult.Saved).id
            uc.close(id)
            assertEquals(PlanSaveResult.NotEditable, uc.edit(id, "Party 2", 6_000, null, null))
            uc.reopen(id)
            assertIs<PlanSaveResult.Saved>(uc.edit(id, "Party 2", 6_000, null, null))
        }

    // REQ-PLN-4 S3: every plan type keeps the currency it was created in.
    @Test
    fun everyTypeKeepsTheCurrencyItWasCreatedIn() =
        runTest {
            uc.create(PlanType.EVENT, "Party", CurrencyCode("EUR"), 5_000, null, null)
            uc.create(PlanType.TRIP, "Tokyo", CurrencyCode("JPY"), null, null, null)
            assertEquals(
                listOf(CurrencyCode("EUR"), CurrencyCode("JPY")),
                repo.state.value.map { it.currency },
            )
        }

    @Test
    fun currencyChangesOnlyWhileNothingIsLinked() =
        runTest {
            val id = (uc.create(PlanType.EVENT, "Party", usd, 5_000, null, null) as PlanSaveResult.Saved).id
            uc.edit(id, "Party", 5_000, null, null, currency = CurrencyCode("EUR"), hasLinkedExpenses = true)
            assertEquals(
                usd,
                repo.state.value
                    .single()
                    .currency,
            )
            uc.edit(id, "Party", 5_000, null, null, currency = CurrencyCode("EUR"), hasLinkedExpenses = false)
            assertEquals(
                CurrencyCode("EUR"),
                repo.state.value
                    .single()
                    .currency,
            )
        }

    @Test
    fun archiveAndUnarchiveKeepTheStatus() =
        runTest {
            val id = (uc.create(PlanType.EVENT, "Party", usd, 5_000, null, null) as PlanSaveResult.Saved).id
            uc.close(id)
            uc.archive(id)
            assertTrue(
                repo.state.value
                    .single()
                    .archived,
            )
            uc.unarchive(id)
            assertEquals(
                PlanStatus.CLOSED,
                repo.state.value
                    .single()
                    .status,
            )
        }
}
