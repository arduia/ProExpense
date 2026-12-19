package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.PairSettlement
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.Settlement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class FakeGroup : PlanGroupRepository {
    val people = MutableStateFlow<List<PlanPerson>>(emptyList())
    val fund = MutableStateFlow<List<FundEntry>>(emptyList())
    val pairs = MutableStateFlow<List<PairSettlement>>(emptyList())

    override fun observePeople(planId: PlanId) = people.map { it }

    override suspend fun setPeople(
        planId: PlanId,
        people: List<PlanPerson>,
    ): Result<Unit> {
        this.people.value = people
        return Result.Success(Unit)
    }

    override fun observeFund(planId: PlanId) = fund.map { it }

    override suspend fun addFundEntry(entry: FundEntry): Result<Unit> {
        fund.value = fund.value + entry
        return Result.Success(Unit)
    }

    override suspend fun deleteFundEntry(id: String): Result<Unit> {
        fund.value = fund.value.filter { it.id != id }
        return Result.Success(Unit)
    }

    override fun observePairSettlements(planId: PlanId) = pairs.map { it }

    override suspend fun addPairSettlement(settlement: PairSettlement): Result<Unit> {
        pairs.value = pairs.value + settlement
        return Result.Success(Unit)
    }

    override suspend fun deletePairSettlement(id: String): Result<Unit> {
        pairs.value = pairs.value.filter { it.id != id }
        return Result.Success(Unit)
    }
}

private class FakeSettlements : SettlementRepository {
    val rows = mutableListOf<Settlement>()

    override suspend fun record(settlement: Settlement): Result<Unit> {
        rows += settlement
        return Result.Success(Unit)
    }

    override suspend fun getAll(): Result<List<Settlement>> = Result.Success(rows.toList())

    override fun observeAll() = MutableStateFlow(rows.toList())
}

// REQ-PLN-3 G1, G2, G7, G9, G12 (C1, C8, C13–C15, C18)
class GroupCostsTest {
    private val plans = FakePlans()
    private val group = FakeGroup()
    private val people = FakeSettlements()
    private var n = 0
    private val ids = { "g${n++}" }
    private val useCases = GroupUseCases(plans, group, people, PlanUseCases(plans, ids), ids, now = { 1L })
    private val usd = CurrencyCode("USD")

    @Test
    fun createNeedsAtLeastOneFriendAndAtMostNine() =
        runTest {
            assertEquals(GroupResult.Invalid(GroupInputError.NEED_A_FRIEND), useCases.create("Trip", usd, emptyList(), emptyMap()))
            assertEquals(
                GroupResult.Invalid(GroupInputError.TOO_MANY_PEOPLE),
                useCases.create("Trip", usd, (1..10).map { "f$it" }, emptyMap()),
            )
            assertTrue(plans.state.value.isEmpty())
        }

    @Test
    fun createWithFundMakesPeopleAndFundEntriesAndOnePeopleSettlementPerFriend() =
        runTest {
            val r = useCases.create("Weekend", usd, listOf("Min", "Su"), mapOf("Min" to 10_000L, "Su" to 10_000L))
            assertIs<GroupResult.Done>(r)
            assertEquals(
                PlanType.GROUP,
                plans.state.value
                    .single()
                    .type,
            )
            assertEquals(listOf("me", "Min", "Su"), group.people.value.map { it.personKey })
            assertEquals(2, group.fund.value.size)
            assertEquals(2, people.rows.size)
            assertTrue(group.fund.value.all { it.settlementId != null })
        }

    @Test
    fun duplicateFriendIsRefusedCaseInsensitively() =
        runTest {
            assertEquals(GroupResult.Invalid(GroupInputError.DUPLICATE_FRIEND), useCases.create("T", usd, listOf("Min", "min"), emptyMap()))
        }

    @Test
    fun friendInUseCannotBeRemoved() =
        runTest {
            val id = (useCases.create("Weekend", usd, listOf("Min"), emptyMap()) as GroupResult.Done).planId
            assertEquals(
                GroupResult.Invalid(GroupInputError.FRIEND_IN_USE),
                useCases.removeFriend(id, group.people.value, "Min", inUse = true),
            )
            assertIs<GroupResult.Done>(useCases.removeFriend(id, group.people.value, "Min", inUse = false))
            assertEquals(listOf("me"), group.people.value.map { it.personKey })
        }

    @Test
    fun settleReturnsTheRowIdSoItCanBeUndone() =
        runTest {
            val id = (useCases.create("Weekend", usd, listOf("Min"), emptyMap()) as GroupResult.Done).planId
            val done = useCases.settle(id, PairMoney("Min", "me", 2_000L)) as GroupResult.Done
            assertEquals(1, group.pairs.value.size)
            useCases.undoSettle(id, done.ref!!)
            assertEquals(0, group.pairs.value.size)
        }

    @Test
    fun settleAcceptsPartPaymentsAndWritesPeopleRowOnlyForPairsWithMe() =
        runTest {
            val id = (useCases.create("Weekend", usd, listOf("Min", "Su"), emptyMap()) as GroupResult.Done).planId
            assertIs<GroupResult.Done>(useCases.settle(id, PairMoney("me", "Min", 3_600L), cents = 1_000L))
            assertEquals(1, people.rows.size)
            assertIs<GroupResult.Done>(useCases.settle(id, PairMoney("Min", "Su", 1_000L)))
            assertEquals(1, people.rows.size)
            assertEquals(2, group.pairs.value.size)
            assertIs<GroupResult.Invalid>(useCases.settle(id, PairMoney("me", "Min", 500L), cents = 900L))
        }

    @Test
    fun addFriendAfterCreationWithFundAndUndoSettle() =
        runTest {
            val id = (useCases.create("Weekend", usd, listOf("Min"), emptyMap()) as GroupResult.Done).planId
            assertIs<GroupResult.Done>(useCases.addFriend(id, group.people.value, "Aye", fundCents = 5_000L))
            assertEquals(
                5_000L,
                group.fund.value
                    .single()
                    .cents,
            )
            useCases.settle(id, PairMoney("Aye", "Min", 100L))
            useCases.undoSettle(
                id,
                group.pairs.value
                    .single()
                    .id,
            )
            assertTrue(group.pairs.value.isEmpty())
        }

    @Test
    fun closeWarnsOnlyWhenSomethingIsOwedOrLeftInTheFund() {
        val settled = GroupBalances(0, 0, 10_000, 10_000, emptyList())
        assertTrue(!closeWarning(settled).needsConfirm)
        assertTrue(closeWarning(GroupBalances(0, 0, 10_800, 0, emptyList())).needsConfirm)
        assertTrue(closeWarning(GroupBalances(0, 0, 0, 0, listOf(PairMoney("Min", "Su", 1_000)))).needsConfirm)
    }
}
