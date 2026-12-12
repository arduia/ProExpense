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
