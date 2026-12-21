package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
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
    val payments = MutableStateFlow<List<FundPayment>>(emptyList())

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

    override fun observeFundPayments(planId: PlanId) = payments.map { list -> list.filter { it.planId == planId } }

    override suspend fun addFundPayment(payment: FundPayment): Result<Unit> {
        payments.value = payments.value.filter { it.recordId != payment.recordId } + payment
        return Result.Success(Unit)
    }

    override suspend fun deleteFundPayment(recordId: String): Result<Unit> {
        payments.value = payments.value.filter { it.recordId != recordId }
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

// REQ-PLN-3 G1, G2, G9, G12; REQ-PLN-4 S8, S9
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

    // REQ-PLN-4 S3: a group cost is kept in the currency chosen on the setup screen, not the home currency.
    @Test
    fun createKeepsTheChosenCurrency() =
        runTest {
            useCases.create("Bangkok", CurrencyCode("THB"), listOf("Min"), emptyMap())
            assertEquals(
                CurrencyCode("THB"),
                plans.state.value
                    .single()
                    .currency,
            )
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
    fun anExpenseCanBeMarkedPaidFromTheFundAndSwitchedBack() =
        runTest {
            val id = (useCases.create("Weekend", usd, listOf("Min"), mapOf("Min" to 5_000L)) as GroupResult.Done).planId
            assertIs<GroupResult.Done>(useCases.markPaidFromFund(id, "r1"))
            assertEquals(listOf("r1"), group.payments.value.map { it.recordId })
            assertIs<GroupResult.Done>(useCases.markPaidFromFund(id, "r1"))
            assertEquals(1, group.payments.value.size)
            assertIs<GroupResult.Done>(useCases.unmarkPaidFromFund(id, "r1"))
            assertTrue(group.payments.value.isEmpty())
        }

    @Test
    fun aClosedGroupRefusesAFundMark() =
        runTest {
            val id = (useCases.create("Weekend", usd, listOf("Min"), emptyMap()) as GroupResult.Done).planId
            plans.state.value = plans.state.value.map { it.copy(status = com.arduia.expense.domain.PlanStatus.CLOSED) }
            assertEquals(GroupResult.NotEditable, useCases.markPaidFromFund(id, "r1"))
        }

    @Test
    fun addFriendAfterCreationWithFund() =
        runTest {
            val id = (useCases.create("Weekend", usd, listOf("Min"), emptyMap()) as GroupResult.Done).planId
            assertIs<GroupResult.Done>(useCases.addFriend(id, group.people.value, "Aye", fundCents = 5_000L))
            assertEquals(
                5_000L,
                group.fund.value
                    .single()
                    .cents,
            )
        }

    @Test
    fun closeAsksOnlyWhenMoneyIsLeftInTheFund() {
        assertTrue(!needsCloseConfirm(GroupMoney(0, 0, 10_000, 10_000)))
        assertTrue(needsCloseConfirm(GroupMoney(0, 0, 10_800, 0)))
        assertTrue(!needsCloseConfirm(GroupMoney(20_000, 0, 5_000, 8_000)))
    }
}
