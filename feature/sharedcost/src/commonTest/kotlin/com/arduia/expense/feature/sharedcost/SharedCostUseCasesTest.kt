package com.arduia.expense.feature.sharedcost

import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementSummary
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun sampleSharedCost(
    id: String = "sc1",
    title: String = "Dinner",
) = SharedCost(
    id = SharedCostId(id),
    title = title,
    total = Money(Amount(20_00), CurrencyCode("USD")),
    participants = listOf(Participant(ParticipantId("p1"), "Alex"), Participant(ParticipantId("p2"), "Bo")),
    splitStrategy = SplitStrategy.EqualSplit,
    recordedAtEpochMillis = 1_000L,
)

private class FakeSharedCostRepository(
    var createResult: Result<SharedCost>? = null,
    var updateResult: Result<Unit> = Result.Success(Unit),
) : SharedCostRepository {
    var lastCreateInput: SharedCostInput? = null
    var lastUpdate: SharedCost? = null

    override suspend fun create(input: SharedCostInput): Result<SharedCost> {
        lastCreateInput = input
        return createResult ?: Result.Success(
            SharedCost(
                id = SharedCostId("new"),
                title = input.title,
                total = input.total,
                participants = input.participants,
                splitStrategy = input.splitStrategy,
                recordedAtEpochMillis = input.recordedAtEpochMillis,
            ),
        )
    }

    override suspend fun getAll(): Result<List<SharedCost>> = Result.Success(emptyList())

    override suspend fun getById(id: SharedCostId): Result<SharedCost?> = Result.Success(null)

    override suspend fun update(sharedCost: SharedCost): Result<Unit> {
        lastUpdate = sharedCost
        return updateResult
    }

    var deletedId: SharedCostId? = null

    override suspend fun delete(id: SharedCostId): Result<Unit> {
        deletedId = id
        return Result.Success(Unit)
    }

    var archivedId: SharedCostId? = null

    override suspend fun archive(id: SharedCostId): Result<Unit> {
        archivedId = id
        return Result.Success(Unit)
    }

    var unarchivedId: SharedCostId? = null

    override suspend fun unarchive(id: SharedCostId): Result<Unit> {
        unarchivedId = id
        return Result.Success(Unit)
    }

    override suspend fun getSettlement(sharedCostId: SharedCostId): Result<SettlementSummary> = Result.Error("not implemented")

    override fun observeAll() = MutableStateFlow<List<SharedCost>>(emptyList()).asStateFlow()

    override fun observeAllIncludingArchived() = MutableStateFlow<List<SharedCost>>(emptyList()).asStateFlow()
}

private fun sampleInput(
    rawTotal: String = "20.00",
    mode: SplitMode = SplitMode.EQUAL,
    participantNames: List<String> = listOf("Alex", "Bo"),
    customShareRaws: List<String> = emptyList(),
    recordAsTransaction: Boolean = false,
) = SaveSharedCostInput(
    title = "Dinner",
    rawTotal = rawTotal,
    mode = mode,
    participantNames = participantNames,
    customShareRaws = customShareRaws,
    recordAsTransaction = recordAsTransaction,
)

class CreateSharedCostUseCaseTest {
    // REQ-PRD-5 R25: two friends of one name stay two people in the split.
    @Test
    fun invoke_keepsTwoFriendsOfOneNameApart() =
        runTest {
            val repo = FakeSharedCostRepository()
            val other = PersonKey.tagged("Ken", PersonKey.ofAccount("Ken", "abcd2345"))

            CreateSharedCostUseCase(repo, nowEpochMillis = { 1L })(
                sampleInput(participantNames = listOf("You", "Ken", other)).copy(friendIndices = setOf(1, 2)),
            )

            val people = repo.lastCreateInput!!.participants
            assertEquals(listOf("You", "Ken", "Ken"), people.map { it.name })
            assertEquals(listOf("ken", PersonKey.of(other)), people.drop(1).map { it.personKey })
        }

    @Test
    fun invoke_createsEqualSplitWithParsedTotal() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = CreateSharedCostUseCase(repo, nowEpochMillis = { 1_000L })

            val result = useCase(sampleInput())

            assertTrue(result)
            assertEquals(
                2000L,
                repo.lastCreateInput
                    ?.total
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(SplitStrategy.EqualSplit, repo.lastCreateInput?.splitStrategy)
            assertEquals(2, repo.lastCreateInput?.participants?.size)
        }

    @Test
    fun invoke_buildsCustomSplitStoringSharesExactlyAsEnteredWithoutRebalancing() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = CreateSharedCostUseCase(repo, nowEpochMillis = { 1_000L })

            useCase(
                sampleInput(
                    rawTotal = "20.00",
                    mode = SplitMode.CUSTOM,
                    participantNames = listOf("Alex", "Bo"),
                    customShareRaws = listOf("5.00", "5.00"),
                ),
            )

            val strategy = repo.lastCreateInput?.splitStrategy
            assertTrue(strategy is SplitStrategy.CustomSplit)
            val shares = (strategy as SplitStrategy.CustomSplit).shares
            // Shares (5 + 5 = 10) don't sum to the $20 total — that's allowed; the total stays
            // authoritative and no participant's entered share is silently rebalanced.
            assertEquals(500L, shares[ParticipantId("alex-0-1000")]?.amount?.valueInCents)
            assertEquals(500L, shares[ParticipantId("bo-1-1000")]?.amount?.valueInCents)
        }

    @Test
    fun invoke_returnsFalseForUnparsableTotal() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = CreateSharedCostUseCase(repo, nowEpochMillis = { 1_000L })

            val result = useCase(sampleInput(rawTotal = "bad"))

            assertFalse(result)
            assertEquals(null, repo.lastCreateInput)
        }

    @Test
    fun invoke_defaultsRecordAsTransactionToFalse() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = CreateSharedCostUseCase(repo, nowEpochMillis = { 1_000L })

            useCase(sampleInput())

            assertFalse(repo.lastCreateInput?.recordAsTransaction ?: true)
        }

    @Test
    fun invoke_passesThroughAnExplicitRecordAsTransactionOptIn() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = CreateSharedCostUseCase(repo, nowEpochMillis = { 1_000L })

            useCase(sampleInput(recordAsTransaction = true))

            assertTrue(repo.lastCreateInput?.recordAsTransaction ?: false)
        }
}

class UpdateSharedCostUseCaseTest {
    @Test
    fun invoke_appliesNewTitleAndTotalToExisting() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = UpdateSharedCostUseCase(repo, nowEpochMillis = { 2_000L })
            val existing = sampleSharedCost()

            val result = useCase(existing, sampleInput(rawTotal = "30.00"))

            assertTrue(result)
            assertEquals(
                3000L,
                repo.lastUpdate
                    ?.total
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(SharedCostId("sc1"), repo.lastUpdate?.id)
        }

    @Test
    fun invoke_returnsFalseForUnparsableTotal() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = UpdateSharedCostUseCase(repo, nowEpochMillis = { 2_000L })

            val result = useCase(sampleSharedCost(), sampleInput(rawTotal = "bad"))

            assertFalse(result)
            assertEquals(null, repo.lastUpdate)
        }

    @Test
    fun invoke_passesThroughAnExplicitRecordAsTransactionOptIn() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = UpdateSharedCostUseCase(repo, nowEpochMillis = { 2_000L })

            useCase(sampleSharedCost(), sampleInput(recordAsTransaction = true))

            assertTrue(repo.lastUpdate?.recordAsTransaction ?: false)
        }
}

class DeleteSharedCostUseCaseTest {
    @Test
    fun invoke_deletesSharedCostById() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = DeleteSharedCostUseCase(repo)

            useCase("sc1")

            assertEquals(SharedCostId("sc1"), repo.deletedId)
        }
}

class ArchiveSharedCostUseCaseTest {
    @Test
    fun invoke_archivesSharedCostById() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = ArchiveSharedCostUseCase(repo)

            useCase("sc1")

            assertEquals(SharedCostId("sc1"), repo.archivedId)
        }
}

// REQ-SHC-2 R7, C7
class UnarchiveSharedCostUseCaseTest {
    @Test
    fun invoke_unarchivesSharedCostById() =
        runTest {
            val repo = FakeSharedCostRepository()
            val useCase = UnarchiveSharedCostUseCase(repo)

            useCase("sc1")

            assertEquals(SharedCostId("sc1"), repo.unarchivedId)
        }
}

// REQ-PRD-1 R12 (payer + settled), R20 (event link); US-SHC-6.
class SharedCostPeopleFieldsTest {
    private fun input(
        names: List<String> = listOf("You", "Aiko", "Sam"),
        payerIndex: Int = 0,
        settled: Set<Int> = emptySet(),
        event: String? = null,
    ) = SaveSharedCostInput("Villa", "90.00", SplitMode.EQUAL, names, emptyList(), false, payerIndex, settled, event)

    @Test
    fun `a new split is paid by the user with nothing settled unless told otherwise`() =
        runTest {
            val repo = FakeSharedCostRepository()
            CreateSharedCostUseCase(repo) { 5L }(input())
            assertEquals(null, repo.lastCreateInput!!.payerId)
            assertTrue(repo.lastCreateInput!!.settledParticipantIds.isEmpty())
            assertEquals(null, repo.lastCreateInput!!.eventId)
        }

    @Test
    fun `choosing another payer and settled people stores their participant ids`() =
        runTest {
            val repo = FakeSharedCostRepository()
            CreateSharedCostUseCase(repo) { 5L }(input(payerIndex = 1, settled = setOf(0, 2), event = "bali"))
            val saved = repo.lastCreateInput!!
            assertEquals(saved.participants[1].id, saved.payerId)
            assertEquals(setOf(saved.participants[0].id, saved.participants[2].id), saved.settledParticipantIds)
            assertEquals("bali", saved.eventId!!.value)
        }

    @Test
    fun `the payer is never listed as settled and a bad payer index means the user paid`() =
        runTest {
            val repo = FakeSharedCostRepository()
            CreateSharedCostUseCase(repo) { 5L }(input(payerIndex = 1, settled = setOf(1, 2)))
            assertEquals(setOf(repo.lastCreateInput!!.participants[2].id), repo.lastCreateInput!!.settledParticipantIds)
            CreateSharedCostUseCase(repo) { 5L }(input(payerIndex = 9))
            assertEquals(null, repo.lastCreateInput!!.payerId)
        }

    @Test
    fun `editing a split keeps participant ids so its payer and settled stay valid`() =
        runTest {
            val repo = FakeSharedCostRepository()
            val existing =
                sampleSharedCost().copy(
                    payerId = ParticipantId("p2"),
                    settledParticipantIds = setOf(ParticipantId("p1")),
                )
            UpdateSharedCostUseCase(repo) { 9L }(existing, input(names = listOf("Alex", "Bo"), payerIndex = 1, settled = setOf(0)))
            val saved = repo.lastUpdate!!
            assertEquals(listOf(ParticipantId("p1"), ParticipantId("p2")), saved.participants.map { it.id })
            assertEquals(ParticipantId("p2"), saved.payerId)
            assertEquals(setOf(ParticipantId("p1")), saved.settledParticipantIds)
        }

    @Test
    fun `removing the payer from an edited split falls back to the user as payer`() =
        runTest {
            val repo = FakeSharedCostRepository()
            val three =
                sampleSharedCost().copy(
                    participants =
                        listOf(
                            Participant(ParticipantId("p1"), "Alex"),
                            Participant(ParticipantId("p2"), "Bo"),
                            Participant(ParticipantId("p3"), "Cy"),
                        ),
                    payerId = ParticipantId("p3"),
                )
            UpdateSharedCostUseCase(repo) { 9L }(three, input(names = listOf("Alex", "Bo"), payerIndex = 5))
            assertEquals(null, repo.lastUpdate!!.payerId)
        }
}
