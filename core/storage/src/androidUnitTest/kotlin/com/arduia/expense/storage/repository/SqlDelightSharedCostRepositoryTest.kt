package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun sharedCostRepo(database: ProExpenseDatabase): SqlDelightSharedCostRepository {
    val financeRecordRepository =
        SqlDelightFinanceRecordRepository(
            queries = database.financeRecordQueries,
            eventQueries = database.eventQueries,
            tombstoneQueries = database.financeRecordTombstoneQueries,
            monthSyncQueries = database.financeRecordMonthSyncQueries,
            dispatcher = Dispatchers.Unconfined,
        )
    return SqlDelightSharedCostRepository(database.sharedCostQueries, financeRecordRepository, Dispatchers.Unconfined)
}

class SqlDelightSharedCostRepositoryTest {
    private val home = CurrencyCode("USD")

    @Test
    fun create_then_getById_returnsSame() =
        runTest {
            val repo = sharedCostRepo(inMemoryDatabase())
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants =
                        listOf(
                            Participant(ParticipantId("p1"), "Alice"),
                            Participant(ParticipantId("p2"), "Bob"),
                        ),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )

            val created = repo.create(input)
            assertTrue(created is Result.Success)
            val createdId = (created as Result.Success<*>).data.let { it as com.arduia.expense.domain.SharedCost }.id

            val fetched = repo.getById(createdId)
            assertTrue(fetched is Result.Success)
            val fetchedData = (fetched as Result.Success<*>).data as com.arduia.expense.domain.SharedCost?
            assertNotNull(fetchedData)
            assertEquals(createdId, fetchedData.id)
            assertEquals("Dinner", fetchedData.title)
        }

    @Test
    fun update_replacesFields() =
        runTest {
            val repo = sharedCostRepo(inMemoryDatabase())
            val input =
                SharedCostInput(
                    title = "Original",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )

            val created = repo.create(input)
            assertTrue(created is Result.Success)
            val createdSharedCost = (created as Result.Success<*>).data as com.arduia.expense.domain.SharedCost
            val id = createdSharedCost.id

            val updated = createdSharedCost.copy(title = "Updated")
            val updateResult = repo.update(updated)
            assertTrue(updateResult is Result.Success)

            val fetched = repo.getById(id)
            assertTrue(fetched is Result.Success)
            val fetchedData = (fetched as Result.Success<*>).data as com.arduia.expense.domain.SharedCost?
            assertEquals("Updated", fetchedData?.title)
        }

    @Test
    fun delete_removesRow() =
        runTest {
            val repo = sharedCostRepo(inMemoryDatabase())
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )

            val created = repo.create(input)
            assertTrue(created is Result.Success)
            val createdSharedCost = (created as Result.Success<*>).data as com.arduia.expense.domain.SharedCost
            val id = createdSharedCost.id

            val deleteResult = repo.delete(id)
            assertTrue(deleteResult is Result.Success)

            val fetched = repo.getById(id)
            assertTrue(fetched is Result.Success)
            val fetchedData = (fetched as Result.Success<*>).data as com.arduia.expense.domain.SharedCost?
            assertNull(fetchedData)
        }

    @Test
    fun observeAll_emitsCreated() =
        runTest {
            val repo = sharedCostRepo(inMemoryDatabase())
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )

            val created = repo.create(input)
            assertTrue(created is Result.Success)

            val all = repo.observeAll().first()
            assertEquals(1, all.size)
            assertEquals("Dinner", all.single().title)
        }

    /**
     * Blocker guard: a custom split with 2+ participants (every real split — minimum is 2 people)
     * used to disappear from the list entirely after saving. `parseStrategyJson`'s previous regex
     * couldn't span the nested per-participant `{...}` objects inside `"shares":{...}`, so decoding
     * threw, and `observeAll()`'s per-row `runCatching { }.getOrNull()` silently dropped the row.
     */
    @Test
    fun observeAll_emitsCreatedCustomSplitWithMultipleParticipants() =
        runTest {
            val repo = sharedCostRepo(inMemoryDatabase())
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(120_00), home),
                    participants =
                        listOf(
                            Participant(ParticipantId("p1"), "Alice"),
                            Participant(ParticipantId("p2"), "Bob"),
                        ),
                    splitStrategy =
                        SplitStrategy.CustomSplit(
                            shares =
                                mapOf(
                                    ParticipantId("p1") to Money(Amount(75_00), home),
                                    ParticipantId("p2") to Money(Amount(45_00), home),
                                ),
                        ),
                    recordedAtEpochMillis = 1000,
                )

            val created = repo.create(input)
            assertTrue(created is Result.Success)

            val all = repo.observeAll().first()
            assertEquals(listOf("Dinner"), all.map { it.title })
            val shares = all.single().shares()
            assertEquals(75_00L, shares[ParticipantId("p1")]?.amount?.valueInCents)
            assertEquals(45_00L, shares[ParticipantId("p2")]?.amount?.valueInCents)
        }

    @Test
    fun observeAll_skipsRowWithUnmappableParticipants_insteadOfThrowing() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )
            repo.create(input)
            // An empty participants list fails SharedCost's "at least one participant" invariant on
            // decode — must not take down the whole flow for every other, valid row.
            database.sharedCostQueries.insertSharedCost(
                id = "sc-bad",
                title = "Corrupt",
                total_cents = 100_00,
                currency_code = "USD",
                recorded_at = 1000,
                participants_json = "[]",
                custom_shares_json = null,
                is_archived = 0,
                record_as_transaction = 0,
                payer_participant_id = null,
                settled_participant_ids_json = "[]",
                event_id = null,
            )

            val all = repo.observeAll().first()
            assertEquals(listOf("Dinner"), all.map { it.title })
        }

    @Test
    fun create_withRecordAsTransactionTrue_writesLinkedFinanceRecordForTheTotal() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants =
                        listOf(
                            Participant(ParticipantId("p1"), "Alice"),
                            Participant(ParticipantId("p2"), "Bob"),
                        ),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                    recordAsTransaction = true,
                )

            val created = repo.create(input)
            val id = (created as Result.Success<com.arduia.expense.domain.SharedCost>).data.id

            val record = database.financeRecordQueries.selectRecordById(id.value).executeAsOneOrNull()
            assertNotNull(record)
            assertEquals(100_00L, record.amount_cents)
            assertEquals(
                RecordLink.ToSharedCost(id),
                com.arduia.expense.storage.mapping
                    .toRecordLink(record.tag_type, record.tag_id),
            )
        }

    /** Core of the "not included as an expense by default" fix (US-SHC-4). */
    @Test
    fun create_withRecordAsTransactionFalse_writesNoLinkedFinanceRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )

            val created = repo.create(input)
            val id = (created as Result.Success<com.arduia.expense.domain.SharedCost>).data.id

            assertNull(database.financeRecordQueries.selectRecordById(id.value).executeAsOneOrNull())
        }

    @Test
    fun update_updatesTheSameLinkedRecordRatherThanCreatingASecondOne() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                    recordAsTransaction = true,
                )
            val created = (repo.create(input) as Result.Success<com.arduia.expense.domain.SharedCost>).data

            repo.update(created.copy(total = Money(Amount(200_00), home)))

            assertEquals(
                1,
                database.financeRecordQueries
                    .selectAllRecords()
                    .executeAsList()
                    .size,
            )
            val record = database.financeRecordQueries.selectRecordById(created.id.value).executeAsOneOrNull()
            assertEquals(200_00L, record?.amount_cents)
        }

    @Test
    fun update_togglingRecordAsTransactionOff_removesAPreviouslyLinkedRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                    recordAsTransaction = true,
                )
            val created = (repo.create(input) as Result.Success<com.arduia.expense.domain.SharedCost>).data
            assertNotNull(database.financeRecordQueries.selectRecordById(created.id.value).executeAsOneOrNull())

            repo.update(created.copy(recordAsTransaction = false))

            assertNull(database.financeRecordQueries.selectRecordById(created.id.value).executeAsOneOrNull())
        }

    @Test
    fun delete_alsoDeletesTheLinkedFinanceRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                    recordAsTransaction = true,
                )
            val created = (repo.create(input) as Result.Success<com.arduia.expense.domain.SharedCost>).data

            repo.delete(created.id)

            assertNull(database.financeRecordQueries.selectRecordById(created.id.value).executeAsOneOrNull())
        }

    @Test
    fun archive_hidesFromObserveAll_butGetAllStillReturnsIt() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )
            val created = (repo.create(input) as Result.Success<com.arduia.expense.domain.SharedCost>).data

            val archiveResult = repo.archive(created.id)

            assertTrue(archiveResult is Result.Success)
            val all = (repo.getAll() as Result.Success<List<com.arduia.expense.domain.SharedCost>>).data
            assertEquals(listOf(true), all.map { it.isArchived })
            assertEquals(0, repo.observeAll().first().size)
        }

    // REQ-SHC-2 R7, C2, C7, C11 (T1/T4: archive and restore move a split in one emission)
    @Test
    fun unarchive_returnsSplitToObserveAll_andKeepsItsPosition() =
        runTest {
            val repo = sharedCostRepo(inMemoryDatabase())

            fun input(
                title: String,
                at: Long,
            ) = SharedCostInput(
                title = title,
                total = Money(Amount(100_00), home),
                participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                splitStrategy = SplitStrategy.EqualSplit,
                recordedAtEpochMillis = at,
            )
            val old = (repo.create(input("Old", 1000)) as Result.Success<com.arduia.expense.domain.SharedCost>).data
            repo.create(input("New", 2000))
            repo.archive(old.id)
            assertEquals(listOf("New"), repo.observeAll().first().map { it.title })

            val result = repo.unarchive(old.id)

            assertTrue(result is Result.Success)
            assertEquals(listOf("New", "Old"), repo.observeAll().first().map { it.title })
            assertEquals(false, repo.getById(old.id).let { (it as Result.Success).data!!.isArchived })
        }

    // REQ-SHC-2 R5, R12: one stream carries both lists so a split is never in neither
    @Test
    fun observeAllIncludingArchived_hasEverySplit_withTheArchivedFlag() =
        runTest {
            val repo = sharedCostRepo(inMemoryDatabase())

            fun input(
                title: String,
                at: Long,
            ) = SharedCostInput(
                title = title,
                total = Money(Amount(100_00), home),
                participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                splitStrategy = SplitStrategy.EqualSplit,
                recordedAtEpochMillis = at,
            )
            val a = (repo.create(input("A", 1000)) as Result.Success<com.arduia.expense.domain.SharedCost>).data
            repo.create(input("B", 2000))

            repo.archive(a.id)
            val all = repo.observeAllIncludingArchived().first()

            assertEquals(listOf("B" to false, "A" to true), all.map { it.title to it.isArchived })
        }

    @Test
    fun archive_stillResolvableByGetById() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )
            val created = (repo.create(input) as Result.Success<com.arduia.expense.domain.SharedCost>).data

            repo.archive(created.id)

            val fetched = (repo.getById(created.id) as Result.Success<com.arduia.expense.domain.SharedCost?>).data
            assertNotNull(fetched)
            assertTrue(fetched.isArchived)
        }

    @Test
    fun archive_doesNotTouchTheLinkedFinanceRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                    recordAsTransaction = true,
                )
            val created = (repo.create(input) as Result.Success<com.arduia.expense.domain.SharedCost>).data

            repo.archive(created.id)

            assertNotNull(database.financeRecordQueries.selectRecordById(created.id.value).executeAsOneOrNull())
        }

    @Test
    fun getSettlement_worksForArchivedSplit() =
        runTest {
            val database = inMemoryDatabase()
            val repo = sharedCostRepo(database)
            val input =
                SharedCostInput(
                    title = "Dinner",
                    total = Money(Amount(100_00), home),
                    participants =
                        listOf(
                            Participant(ParticipantId("p1"), "Alice"),
                            Participant(ParticipantId("p2"), "Bob"),
                        ),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 1000,
                )
            val created = (repo.create(input) as Result.Success<com.arduia.expense.domain.SharedCost>).data
            repo.archive(created.id)

            val settlement = repo.getSettlement(created.id)

            assertTrue(settlement is Result.Success)
        }
}
