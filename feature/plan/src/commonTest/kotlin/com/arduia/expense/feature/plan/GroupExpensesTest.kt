package com.arduia.expense.feature.plan

import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class FakeSharedCosts : SharedCostRepository {
    val rows = MutableStateFlow<List<SharedCost>>(emptyList())

    override suspend fun create(input: SharedCostInput): Result<SharedCost> {
        val cost =
            SharedCost(
                SharedCostId("s${rows.value.size}"),
                input.title,
                input.total,
                input.participants,
                input.splitStrategy,
                input.recordedAtEpochMillis,
                payerId = input.payerId,
                eventId = input.eventId,
            )
        rows.value = rows.value + cost
        return Result.Success(cost)
    }

    override suspend fun getAll() = Result.Success(rows.value)

    override suspend fun getById(id: SharedCostId) = Result.Success(rows.value.firstOrNull { it.id == id })

    override suspend fun update(sharedCost: SharedCost) = Result.Success(Unit)

    override suspend fun delete(id: SharedCostId) = Result.Success(Unit)

    override suspend fun archive(id: SharedCostId) = Result.Success(Unit)

    override suspend fun unarchive(id: SharedCostId) = Result.Success(Unit)

    override suspend fun getSettlement(sharedCostId: SharedCostId) = Result.Error("n/a")

    override fun observeAll() = rows

    override fun observeAllIncludingArchived() = rows
}

// REQ-PLN-3 G3, G5, G6 (fund-paid expenses and who owes whom)
class GroupExpensesTest {
    private val usd = CurrencyCode("USD")
    private val planId = PlanId("g1")
    private val plans = FakePlans(listOf(Plan(planId, "Penang", PlanType.GROUP, usd)))
    private val costs = FakeSharedCosts()
    private val useCases = GroupExpenseUseCases(plans, costs, now = { 1L })
    private val names = mapOf(ME_KEY to "You", "min" to "Min", "su" to "Su")

    private fun snapshot(fund: List<FundEntry>): GroupSnapshot =
        GroupSnapshot(
            planId,
            listOf(ME_KEY, "min", "su").map { PlanPerson(planId, it, holdsFund = it == ME_KEY) },
            fund,
            emptyList(),
            costs.rows.value,
        )

    @Test
    fun fundPaidExpenseSplitsEquallyAndLeavesFundMoneyOwed() =
        runTest {
            val put = listOf(FundEntry("f1", planId, "min", 10_000), FundEntry("f2", planId, "su", 10_000))
            assertIs<GroupResult.Done>(useCases.addEqual(planId, names, "Seafood", 15_000, FUND_KEY))
            val b = snapshot(put).balances
            assertEquals(15_000, b.fundPaidCents)
            assertEquals(5_000, b.fundLeftCents)
            assertEquals(5_000, b.myShareCents)
            assertEquals(
                listOf(PairMoney("me", "min", 5_000), PairMoney("me", "su", 5_000)),
                b.owes.sortedBy { it.toKey },
            )
        }

    @Test
    fun personPaidExpenseMakesTheOthersOweThem() =
        runTest {
            useCases.addEqual(planId, names, "Taxi", 9_000, "min")
            val b = snapshot(emptyList()).balances
            assertEquals(setOf(PairMoney("me", "min", 3_000), PairMoney("su", "min", 3_000)), b.owes.toSet())
            assertEquals(0, b.fundPaidCents)
        }

    @Test
    fun equalSplitKeepsEveryCentAndRefusesBadInput() =
        runTest {
            useCases.addEqual(planId, names, "Gum", 100, FUND_KEY)
            assertEquals(100, snapshot(emptyList()).balances.groupTotalCents)
            val bad = useCases.addEqual(planId, names, " ", 100, FUND_KEY)
            assertEquals(GroupResult.Invalid(GroupInputError.FUND_OUT_OF_RANGE), bad)
            assertTrue(costs.rows.value.size == 1)
        }

    @Test
    fun closedGroupRefusesNewExpenses() =
        runTest {
            plans.upsert(
                plans.state.value
                    .single()
                    .copy(status = PlanStatus.CLOSED),
            )
            assertEquals(GroupResult.NotEditable, useCases.addEqual(planId, names, "Late", 100, ME_KEY))
        }

    @Test
    fun observerOnlyReturnsCostsLinkedToThePlan() =
        runTest {
            useCases.addEqual(planId, names, "Seafood", 15_000, FUND_KEY)
            val other =
                costs.create(
                    SharedCostInput(
                        "Other",
                        costs.rows.value
                            .single()
                            .total,
                        costs.rows.value
                            .single()
                            .participants,
                        costs.rows.value
                            .single()
                            .splitStrategy,
                        1L,
                        payerId = null,
                        eventId = null,
                    ),
                )
            assertIs<Result.Success<SharedCost>>(other)
            val linked = costs.rows.value.filter { it.eventId?.value == "g1" }
            val snap = GroupSnapshot(planId, emptyList(), emptyList(), emptyList(), linked)
            assertEquals(1, snap.costs.size)
        }

    @Test
    fun customSplitMustAddUpToTheTotal() =
        runTest {
            val ok = useCases.add(planId, names, "Taxi", 10_000, ME_KEY, mapOf(ME_KEY to 6_000L, "min" to 4_000L))
            assertIs<GroupResult.Done>(ok)
            assertEquals(1, costs.rows.value.size)
            val bad = useCases.add(planId, names, "Taxi", 10_000, ME_KEY, mapOf(ME_KEY to 6_000L, "min" to 3_000L))
            assertIs<GroupResult.Invalid>(bad)
            assertEquals(1, costs.rows.value.size)
        }

    @Test
    fun leftToAssignIsPositiveWhenShort() {
        assertEquals(1_000L, customSplitLeftCents(10_000, mapOf("a" to 9_000L), listOf("a", "b")))
        assertEquals(-500L, customSplitLeftCents(10_000, mapOf("a" to 10_500L), listOf("a", "b")))
    }

    @Test
    fun savingMyShareWritesOneJournalRecordOfMyShareOnly() =
        runTest {
            val saved = mutableListOf<com.arduia.expense.domain.FinanceRecord>()
            val withJournal =
                GroupExpenseUseCases(plans, costs, now = { 1L }, saveRecord = {
                    saved += it
                    Result.Success(Unit)
                })
            withJournal.add(planId, names, "Dinner", 15_000, ME_KEY, null, saveMyShare = true)
            assertEquals(1, saved.size)
            assertEquals(
                5_000L,
                saved
                    .single()
                    .money.amount.valueInCents,
            )
            withJournal.add(planId, names, "Taxi", 15_000, ME_KEY, null, saveMyShare = false)
            assertEquals(1, saved.size)
        }
}
