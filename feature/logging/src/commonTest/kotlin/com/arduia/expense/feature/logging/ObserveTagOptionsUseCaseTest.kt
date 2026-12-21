package com.arduia.expense.feature.logging

import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.DebtId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class FakePlanRepository(
    initial: List<Plan> = emptyList(),
) : PlanRepository {
    private val flow = MutableStateFlow(initial)

    override fun observeAll() = flow.asStateFlow()

    override suspend fun getAll(): Result<List<Plan>> = Result.Success(flow.value)

    override suspend fun getById(id: PlanId): Result<Plan?> = Result.Success(flow.value.find { it.id == id })

    override suspend fun upsert(plan: Plan): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(id: PlanId): Result<Unit> = Result.Success(Unit)

    override suspend fun getTripCategoryPlans(id: PlanId): Result<Map<String, Long>> = Result.Success(emptyMap())

    override suspend fun setTripCategoryPlans(
        id: PlanId,
        plannedCents: Map<String, Long>,
    ): Result<Unit> = Result.Success(Unit)
}

private class FakeDebtRepository(
    initial: List<Debt> = emptyList(),
) : DebtRepository {
    private val flow = MutableStateFlow(initial)

    override suspend fun getAll(): Result<List<Debt>> = Result.Success(flow.value)

    override suspend fun getById(id: DebtId): Result<Debt?> = Result.Success(flow.value.find { it.id == id })

    override suspend fun upsert(debt: Debt): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(id: DebtId): Result<Unit> = Result.Success(Unit)

    override suspend fun findByPersonName(personName: String): Result<List<Debt>> = Result.Success(emptyList())

    override fun observeAll() = flow.asStateFlow()
}

class ObserveTagOptionsUseCaseTest {
    @Test
    fun invoke_combinesEventsAndDebtsIntoTagOptions() =
        runTest {
            val event =
                Plan(
                    PlanId("ev1"),
                    "Trip",
                    PlanType.EVENT,
                    CurrencyCode("USD"),
                    5_000,
                    "2026-01-01",
                    "2026-01-02",
                    status = PlanStatus.ACTIVE,
                )
            val debt =
                Debt(
                    id = DebtId("d1"),
                    personName = "Alex",
                    money = Money(Amount(20_00), CurrencyCode("USD")),
                    direction = DebtDirection.OWED_TO_ME,
                )
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(listOf(event)), FakeDebtRepository(listOf(debt)))

            val options = useCase().first()

            assertEquals(2, options.size)
            assertEquals(setOf("ev1", "d1"), options.map { it.id }.toSet())
        }

    // REQ-PLN-1 E12 follow-up: the picker shows each plan's own type icon, so the option carries its type.
    @Test
    fun invoke_carriesThePlanTypeSoThePickerCanShowItsIcon() =
        runTest {
            fun plan(
                id: String,
                type: PlanType,
            ) = Plan(PlanId(id), id, type, CurrencyCode("USD"), 5_000, status = PlanStatus.ACTIVE)
            val plans = listOf(plan("e", PlanType.EVENT), plan("t", PlanType.TRIP), plan("g", PlanType.GROUP))
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(plans), FakeDebtRepository())

            val types = useCase().first().associate { it.id to it.planType }

            assertEquals(mapOf("e" to PlanType.EVENT, "t" to PlanType.TRIP, "g" to PlanType.GROUP), types)
        }

    @Test
    fun invoke_marksClosedEventsSoTheyCanBeExcludedFromLinkableOptions() =
        runTest {
            val active =
                Plan(
                    PlanId("ev1"),
                    "Trip",
                    PlanType.EVENT,
                    CurrencyCode("USD"),
                    5_000,
                    "2026-01-01",
                    "2026-01-02",
                    status = PlanStatus.ACTIVE,
                )
            val closed =
                Plan(
                    PlanId("ev2"),
                    "Wedding",
                    PlanType.EVENT,
                    CurrencyCode("USD"),
                    5_000,
                    "2026-01-01",
                    "2026-01-02",
                    status = PlanStatus.CLOSED,
                )
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(listOf(active, closed)), FakeDebtRepository())

            val options = useCase().first()

            assertEquals(false, options.first { it.id == "ev1" }.eventIsClosed)
            assertEquals(true, options.first { it.id == "ev2" }.eventIsClosed)
        }

    @Test
    fun invoke_emitsEmptyListWhenNoEventsOrDebts() =
        runTest {
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(), FakeDebtRepository())

            val options = useCase().first()

            assertEquals(emptyList(), options)
        }

    @Test
    fun invoke_offersEventsTripsAndGroupsButHidesArchivedPlans() =
        runTest {
            val usd = CurrencyCode("USD")
            val plans =
                listOf(
                    Plan(PlanId("e"), "Party", PlanType.EVENT, usd, 5_000),
                    Plan(PlanId("t"), "Bali", PlanType.TRIP, usd),
                    Plan(PlanId("g"), "Dinner", PlanType.GROUP, usd),
                    Plan(PlanId("a"), "Old", PlanType.EVENT, usd, 5_000, archived = true),
                )
            val options = ObserveTagOptionsUseCase(FakePlanRepository(plans), FakeDebtRepository()).invoke().first()
            assertEquals(setOf("e", "t", "g"), options.map { it.id }.toSet())
        }
}
