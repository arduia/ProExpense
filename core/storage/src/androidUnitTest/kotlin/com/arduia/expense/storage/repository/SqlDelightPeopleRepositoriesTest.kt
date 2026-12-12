package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-PRD-1 R12 (payer/settled), R13 (settlements), R19 (alias answers), R20 (event link); US-PPL-1..4.
class SqlDelightPeopleRepositoriesTest {
    private val usd = CurrencyCode("USD")

    private fun records(db: com.arduia.expense.storage.db.ProExpenseDatabase) =
        SqlDelightFinanceRecordRepository(
            queries = db.financeRecordQueries,
            eventQueries = db.eventQueries,
            tombstoneQueries = db.financeRecordTombstoneQueries,
            monthSyncQueries = db.financeRecordMonthSyncQueries,
            integrityVerifier =
                com.arduia.expense.domain
                    .RecordIntegrityVerifier(),
            dispatcher = UnconfinedTestDispatcher(),
            repeatRuleQueries = db.repeatRuleQueries,
        )

    @Test
    fun `a split keeps its payer settled participants and event across a round trip`() =
        runTest {
            val db = inMemoryDatabase()
            val repo = SqlDelightSharedCostRepository(db.sharedCostQueries, records(db), UnconfinedTestDispatcher(testScheduler))
            val me = Participant(ParticipantId("me"), "You")
            val aiko = Participant(ParticipantId("a"), "Aiko")
            val created =
                (
                    repo.create(
                        SharedCostInput(
                            title = "Villa",
                            total = Money(Amount(9_000), usd),
                            participants = listOf(me, aiko),
                            recordedAtEpochMillis = 1,
                            payerId = aiko.id,
                            settledParticipantIds = setOf(me.id),
                            eventId = EventId("bali"),
                        ),
                    ) as Result.Success
                ).data
            val read = (repo.getById(created.id) as Result.Success).data!!
            assertEquals(aiko.id, read.payerId)
            assertEquals(setOf(me.id), read.settledParticipantIds)
            assertEquals(EventId("bali"), read.eventId)
        }

    @Test
    fun `a split without people fields reads back as paid by the user with nothing settled`() =
        runTest {
            val db = inMemoryDatabase()
            val repo = SqlDelightSharedCostRepository(db.sharedCostQueries, records(db), UnconfinedTestDispatcher(testScheduler))
            val input =
                SharedCostInput(
                    "Dinner",
                    Money(Amount(100), usd),
                    listOf(Participant(ParticipantId("p1"), "You"), Participant(ParticipantId("p2"), "Bob")),
                    recordedAtEpochMillis = 1,
                )
            val read = (repo.getById((repo.create(input) as Result.Success).data.id) as Result.Success).data!!
            assertEquals(null, read.payerId)
            assertTrue(read.settledParticipantIds.isEmpty())
            assertEquals(null, read.eventId)
        }

    @Test
    fun `settlements round trip in date order with their direction`() =
        runTest {
            val db = inMemoryDatabase()
            val repo = SqlDelightSettlementRepository(db.settlementQueries, UnconfinedTestDispatcher(testScheduler))
            repo.record(Settlement("b", "aiko", Money(Amount(500), usd), SettlementDirection.I_PAID_THEM, 20, "cash"))
            repo.record(Settlement("a", "aiko", Money(Amount(700), usd), SettlementDirection.THEY_PAID_ME, 10))
            val all = (repo.getAll() as Result.Success).data
            assertEquals(listOf("a", "b"), all.map { it.id })
            assertEquals(SettlementDirection.I_PAID_THEM, all[1].direction)
            assertEquals("cash", all[1].note)
        }

    @Test
    fun `an alias answer is stored once per pair whichever order it arrives in`() =
        runTest {
            val db = inMemoryDatabase()
            val repo = SqlDelightPersonAliasRepository(db.personAliasQueries, UnconfinedTestDispatcher(testScheduler))
            repo.answer(PersonAlias("dewi a.", "dewi", true))
            repo.answer(PersonAlias("dewi", "dewi a.", false))
            val all = (repo.getAll() as Result.Success).data
            assertEquals(1, all.size)
            assertEquals(PersonAlias("dewi", "dewi a.", false), all.single())
        }
}

// REQ-PRD-1 R23 (people data survives export → import); US-IE-1 / US-PPL-5.
class PeopleDataRoundTripTest {
    private val usd = CurrencyCode("USD")

    private fun build(
        db: com.arduia.expense.storage.db.ProExpenseDatabase,
    ): Triple<
        SqlDelightImportExportRepository,
        SqlDelightSharedCostRepository,
        Pair<SqlDelightSettlementRepository, SqlDelightPersonAliasRepository>,
    > {
        val d = kotlinx.coroutines.Dispatchers.Unconfined
        val records =
            SqlDelightFinanceRecordRepository(
                queries = db.financeRecordQueries,
                eventQueries = db.eventQueries,
                tombstoneQueries = db.financeRecordTombstoneQueries,
                monthSyncQueries = db.financeRecordMonthSyncQueries,
                dispatcher = d,
            )
        val debts = SqlDelightDebtRepository(db.debtQueries, records, d)
        val splits = SqlDelightSharedCostRepository(db.sharedCostQueries, records, d)
        val settlements = SqlDelightSettlementRepository(db.settlementQueries, d)
        val aliases = SqlDelightPersonAliasRepository(db.personAliasQueries, d)
        val io =
            SqlDelightImportExportRepository(
                records,
                SqlDelightEventRepository(db.eventQueries, d),
                debts,
                splits,
                settlementRepository = settlements,
                personAliasRepository = aliases,
                dispatcher = d,
            )
        return Triple(io, splits, settlements to aliases)
    }

    @Test
    fun `loans splits settlements and answers come back after an export and an import`() =
        runTest {
            val source = inMemoryDatabase()
            val (io, splits, rest) = build(source)
            val me = Participant(ParticipantId("me"), "You")
            val aiko = Participant(ParticipantId("a"), "Aiko, \"A\"")
            splits.create(
                SharedCostInput(
                    "Villa",
                    Money(Amount(9_000), usd),
                    listOf(me, aiko),
                    recordedAtEpochMillis = 5,
                    payerId = aiko.id,
                    settledParticipantIds = setOf(me.id),
                    eventId = EventId("bali"),
                ),
            )
            rest.first.record(Settlement("s1", "aiko", Money(Amount(100), usd), SettlementDirection.THEY_PAID_ME, 7, "cash"))
            rest.second.answer(PersonAlias("dewi", "dewi a.", true))
            val files = (io.exportGrouped() as Result.Success).data

            val target = inMemoryDatabase()
            val (io2, splits2, rest2) = build(target)
            val summary = (io2.importPeopleData(files) as Result.Success).data

            assertEquals(0, summary.skippedCount)
            val back = (splits2.getAll() as Result.Success).data.single()
            assertEquals(aiko.id, back.payerId)
            assertEquals(setOf(me.id), back.settledParticipantIds)
            assertEquals(EventId("bali"), back.eventId)
            assertEquals("Aiko, \"A\"", back.participants[1].name)
            assertEquals("cash", (rest2.first.getAll() as Result.Success).data.single().note)
            assertTrue((rest2.second.getAll() as Result.Success).data.single().isSamePerson)
        }

    @Test
    fun `an older backup without people files imports nothing and fails nothing`() =
        runTest {
            val (io, _, _) = build(inMemoryDatabase())
            val summary = (io.importPeopleData(mapOf("expenses.csv" to "id")) as Result.Success).data
            assertEquals(0, summary.importedCount)
            assertEquals(0, summary.skippedCount)
        }

    @Test
    fun `a split row from before people data is skipped not imported blank`() =
        runTest {
            val (io, splits, _) = build(inMemoryDatabase())
            val old =
                "id,title,total_cents,currency_code,participant_count,recorded_at,archived\n" +
                    "\"x\",\"T\",\"100\",\"USD\",\"2\",\"1\",\"0\""
            val summary = (io.importPeopleData(mapOf("shared_costs.csv" to old)) as Result.Success).data
            assertEquals(1, summary.skippedCount)
            assertTrue((splits.getAll() as Result.Success).data.isEmpty())
        }
}
