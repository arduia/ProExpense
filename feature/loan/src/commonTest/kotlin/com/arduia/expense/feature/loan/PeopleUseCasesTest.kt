package com.arduia.expense.feature.loan

import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendLink
import com.arduia.expense.domain.FriendLinkState
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.SettleCheck
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class FakeSettlements : SettlementRepository {
    val recorded = mutableListOf<Settlement>()

    override suspend fun record(settlement: Settlement): Result<Unit> {
        recorded += settlement
        return Result.Success(Unit)
    }

    override suspend fun getAll() = Result.Success(recorded.toList())

    override fun observeAll(): Flow<List<Settlement>> = flowOf(recorded.toList())
}

private class FakeAliases : PersonAliasRepository {
    val answers = mutableListOf<PersonAlias>()

    override suspend fun answer(alias: PersonAlias): Result<Unit> {
        answers += alias
        return Result.Success(Unit)
    }

    override suspend fun getAll() = Result.Success(answers.toList())

    override fun observeAll(): Flow<List<PersonAlias>> = flowOf(answers.toList())
}

// REQ-PRD-1 R11–R14, R16, R19; US-PPL-1..4. Cases C11–C15, C20–C23.
@OptIn(ExperimentalCoroutinesApi::class)
class PeopleUseCasesTest {
    private val usd = CurrencyCode("USD")

    private fun loan(
        name: String,
        cents: Long,
        at: Long = 0,
        dir: LoanDirection = LoanDirection.OWED_TO_ME,
    ) = Loan(LoanId("$name-$cents"), name, Money(Amount(cents), usd), dir, recordedAtEpochMillis = at)

    private fun people(
        loans: Flow<List<Loan>>,
        aliases: Flow<List<PersonAlias>> = flowOf(emptyList()),
    ) = ObservePeopleUseCase(flowOf(emptyList()), loans, flowOf(emptyList()), aliases, flowOf(emptyList()))

    @Test
    fun `nothing is emitted until every source has loaded so no empty flash`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val slowLoans =
                flow {
                    gate.await()
                    emit(listOf(loan("Dewi", 100)))
                }
            val seen = mutableListOf<PeopleData>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { people(slowLoans)().toList(seen) }
            assertTrue(seen.isEmpty())
            gate.complete(Unit)
            job.join()
            assertEquals(1, seen.size)
            assertEquals(
                1,
                seen
                    .single()
                    .ledger
                    .people()
                    .size,
            )
        }

    // REQ-PRD-5 R32: a connected friend is never shown as "not connected" while the connections load.
    @Test
    fun `nothing is emitted until the connections are known too`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val link =
                FriendLink("k", "ken", "a1", FriendLinkState.CONNECTED, true, true, 0L, isByCode = true, isSignedIn = false)
            val slowLinks =
                flow {
                    gate.await()
                    emit(listOf(link))
                }
            val none = flowOf(emptyList<PersonAlias>())
            val friends = flowOf(listOf(Friend("k", "Ken")))
            val loans = flowOf(listOf(loan("Ken", 100)))
            val observe = ObservePeopleUseCase(flowOf(emptyList()), loans, flowOf(emptyList()), none, friends, slowLinks)
            val seen = mutableListOf<PeopleData>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { observe().toList(seen) }
            assertTrue(seen.isEmpty())
            gate.complete(Unit)
            job.join()
            assertTrue(seen.isNotEmpty() && seen.all { it.link("k")?.isConnected == true })
        }

    // US-PPL-5 Scenario 10: the page of a renamed person never closes for a moment.
    @Test
    fun `during a rename the old or the new name is known at every moment`() =
        runTest {
            listOf(true, false).forEach { friendsFirst ->
                val loans = MutableStateFlow(listOf(loan("Person 2", 3_000)))
                val friends = MutableStateFlow(listOf(Friend("p", "Person 2")))
                val none = flowOf(emptyList<PersonAlias>())
                val observe = ObservePeopleUseCase(flowOf(emptyList()), loans, flowOf(emptyList()), none, friends)
                val seen = mutableListOf<PeopleData>()
                val job = launch(UnconfinedTestDispatcher(testScheduler)) { observe().toList(seen) }
                val steps = listOf({ friends.value = listOf(Friend("p", "Mir")) }, { loans.value = listOf(loan("Mir", 3_000)) })
                (if (friendsFirst) steps else steps.reversed()).forEach { it() }
                assertTrue(seen.all { it.knows(PersonKey.of("Person 2")) || it.knows(PersonKey.of("Mir")) })
                assertEquals(false, seen.last().knows(PersonKey.of("Person 2")))
                assertEquals(false, seen.last().knows(null))
                job.cancel()
            }
        }

    @Test
    fun `an answer arriving later changes the result in one emission without a people gap`() =
        runTest {
            val aliases = MutableStateFlow(emptyList<PersonAlias>())
            val seen = mutableListOf<PeopleData>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    people(flowOf(listOf(loan("Dewi", 3_000), loan("Dewi A.", 1_500))), aliases)().toList(seen)
                }
            assertEquals(listOf("dewi" to "dewi a."), seen.last().pendingPairs)
            aliases.value = listOf(PersonAlias("dewi", "dewi a.", true))
            assertEquals(
                1,
                seen
                    .last()
                    .ledger
                    .people()
                    .size,
            )
            assertTrue(seen.last().pendingPairs.isEmpty())
            assertTrue(seen.all { it.ledger.people().isNotEmpty() })
            job.cancel()
        }

    @Test
    fun `a different people answer keeps two people and stops asking`() =
        runTest {
            val data =
                people(
                    flowOf(listOf(loan("Dewi", 3_000), loan("Dewi A.", 1_500))),
                    flowOf(listOf(PersonAlias("dewi", "dewi a.", false))),
                )().toList().single()
            assertEquals(2, data.ledger.people().size)
            assertTrue(data.pendingPairs.isEmpty())
        }

    @Test
    fun `settling in full records a payment toward the user when the person owes`() =
        runTest {
            val repo = FakeSettlements()
            val ledger = PersonLedger.build(emptyList(), listOf(loan("Aiko", 4_500)), emptyList())
            val balance = ledger.balance(PersonKey.of("Aiko"), usd)!!
            val out = RecordSettlementUseCase(repo, { 10L })(balance, "45.00")
            assertEquals(SettleOutcome.Recorded, out)
            assertEquals(SettlementDirection.THEY_PAID_ME, repo.recorded.single().direction)
            assertEquals(
                4_500,
                repo.recorded
                    .single()
                    .money.amount.valueInCents,
            )
        }

    @Test
    fun `settling what the user owes records the I paid them direction`() =
        runTest {
            val repo = FakeSettlements()
            val ledger = PersonLedger.build(emptyList(), listOf(loan("Sam", 1_250, dir = LoanDirection.I_OWE)), emptyList())
            RecordSettlementUseCase(repo, { 10L })(ledger.balance("sam", usd)!!, "12.50")
            assertEquals(SettlementDirection.I_PAID_THEM, repo.recorded.single().direction)
        }

    @Test
    fun `too much zero and unreadable amounts are refused and nothing is saved`() =
        runTest {
            val repo = FakeSettlements()
            val balance = PersonLedger.build(emptyList(), listOf(loan("Aiko", 4_500)), emptyList()).balance("aiko", usd)!!
            val use = RecordSettlementUseCase(repo, { 10L })
            assertEquals(SettleOutcome.Invalid(SettleCheck.TooMuch), use(balance, "45.01"))
            assertEquals(SettleOutcome.Invalid(SettleCheck.NotPositive), use(balance, "0"))
            assertEquals(SettleOutcome.Invalid(SettleCheck.NotPositive), use(balance, "abc"))
            assertEquals(SettleOutcome.Invalid(SettleCheck.NotPositive), use(balance, "1000000000.00"))
            assertTrue(repo.recorded.isEmpty())
        }

    @Test
    fun `a payment date in the future is refused and a past date is stored`() =
        runTest {
            val repo = FakeSettlements()
            val balance = PersonLedger.build(emptyList(), listOf(loan("Aiko", 4_500)), emptyList()).balance("aiko", usd)!!
            val use = RecordSettlementUseCase(repo, { 100L })
            assertEquals(SettleOutcome.Invalid(SettleCheck.InFuture), use(balance, "10.00", atEpochMillis = 101L))
            assertTrue(repo.recorded.isEmpty())
            assertEquals(SettleOutcome.Recorded, use(balance, "10.00", atEpochMillis = 40L))
            assertEquals(40L, repo.recorded.single().recordedAtEpochMillis)
        }

    @Test
    fun `a same person answer is stored for the pair`() =
        runTest {
            val repo = FakeAliases()
            assertTrue(AnswerSamePersonUseCase(repo)("dewi", "dewi a.", true))
            assertEquals(PersonAlias("dewi", "dewi a.", true), repo.answers.single())
        }

    @Test
    fun `a shared summary holds open items oldest first and leaves settled ones out`() =
        runTest {
            val loans =
                listOf(
                    loan("Aiko", 3_000, at = 2),
                    loan("Aiko", 1_000, at = 1),
                    Loan(LoanId("done"), "Aiko", Money(Amount(900), usd), LoanDirection.OWED_TO_ME, isSettled = true),
                )
            val balance = PersonLedger.build(emptyList(), loans, emptyList()).balance("aiko", usd)!!
            val summary = PersonSummary.of(balance)
            assertEquals(listOf(1L, 2L), summary.lines.map { it.atEpochMillis })
            assertEquals(4_000, summary.net.amount.valueInCents)
            assertIs<Boolean>(summary.isOwedToYou)
        }

    @Test
    fun `friends are part of what must load before the ledger is shown`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val slowFriends =
                flow<List<Friend>> {
                    gate.await()
                    emit(emptyList())
                }
            val seen = mutableListOf<PeopleData>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    ObservePeopleUseCase(
                        flowOf(emptyList()),
                        flowOf(emptyList()),
                        flowOf(emptyList()),
                        flowOf(emptyList()),
                        slowFriends,
                    )().toList(seen)
                }
            assertTrue(seen.isEmpty())
            gate.complete(Unit)
            assertEquals(1, seen.size)
            job.cancel()
        }
}
