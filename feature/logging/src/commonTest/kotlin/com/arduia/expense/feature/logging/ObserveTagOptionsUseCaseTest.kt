package com.arduia.expense.feature.logging

import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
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

internal class FakePlanRepository(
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

internal class FakeLoanRepository(
    initial: List<Loan> = emptyList(),
) : LoanRepository {
    private val flow = MutableStateFlow(initial)

    override suspend fun getAll(): Result<List<Loan>> = Result.Success(flow.value)

    override suspend fun getById(id: LoanId): Result<Loan?> = Result.Success(flow.value.find { it.id == id })

    override suspend fun upsert(loan: Loan): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(id: LoanId): Result<Unit> = Result.Success(Unit)

    override suspend fun findByPersonName(personName: String): Result<List<Loan>> = Result.Success(emptyList())

    override fun observeAll() = flow.asStateFlow()
}

class ObserveTagOptionsUseCaseTest {
    @Test
    fun invoke_combinesEventsAndLoansIntoTagOptions() =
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
            val loan =
                Loan(
                    id = LoanId("d1"),
                    personName = "Alex",
                    money = Money(Amount(20_00), CurrencyCode("USD")),
                    direction = LoanDirection.OWED_TO_ME,
                )
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(listOf(event)), FakeLoanRepository(listOf(loan)))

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
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(plans), FakeLoanRepository())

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
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(listOf(active, closed)), FakeLoanRepository())

            val options = useCase().first()

            assertEquals(false, options.first { it.id == "ev1" }.eventIsClosed)
            assertEquals(true, options.first { it.id == "ev2" }.eventIsClosed)
        }

    @Test
    fun invoke_emitsEmptyListWhenNoEventsOrLoans() =
        runTest {
            val useCase = ObserveTagOptionsUseCase(FakePlanRepository(), FakeLoanRepository())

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
            val options = ObserveTagOptionsUseCase(FakePlanRepository(plans), FakeLoanRepository()).invoke().first()
            assertEquals(setOf("e", "t", "g"), options.map { it.id }.toSet())
        }
}
