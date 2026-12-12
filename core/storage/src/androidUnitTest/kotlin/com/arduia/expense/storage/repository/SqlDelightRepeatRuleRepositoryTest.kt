package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlDelightRepeatRuleRepositoryTest {
    private val database = inMemoryDatabase()
    private val repo = SqlDelightRepeatRuleRepository(database.repeatRuleQueries, Dispatchers.Unconfined) { 1_000L }

    private fun rule(
        id: String = "rule-1",
        record: String? = "rec-1",
        frequency: RepeatFrequency = RepeatFrequency.MONTHLY,
        next: Long = 20_454L,
    ) = RepeatRule(
        id = RepeatRuleId(id),
        sourceRecordId = record?.let(::RecordId),
        money = Money(Amount(65_000), CurrencyCode("USD")),
        categoryId = CategoryId("home"),
        note = "Rent",
        frequency = frequency,
        anchorDay = 1,
        anchorMonth = if (frequency == RepeatFrequency.YEARLY) 12 else null,
        nextDueEpochDay = next,
    )

    // R4 backbone: save → read round trip keeps every field.
    @Test
    fun upsert_thenGetById_roundTrips() =
        runTest {
            repo.upsert(rule(frequency = RepeatFrequency.YEARLY))
            val read = (repo.getById(RepeatRuleId("rule-1")) as Result.Success).data
            assertEquals(rule(frequency = RepeatFrequency.YEARLY).copy(updatedAtEpochMillis = 1_000L), read)
        }

    @Test
    fun observeActive_listsActiveRulesOldestDueFirst() =
        runTest {
            repo.upsert(rule("b", next = 200))
            repo.upsert(rule("a", next = 100))
            assertEquals(listOf("a", "b"), repo.observeActive().first().map { it.id.value })
        }

    @Test
    fun setNextDue_movesTheDueDate() =
        runTest {
            repo.upsert(rule())
            repo.setNextDue(RepeatRuleId("rule-1"), 30_000L)
            assertEquals(
                30_000L,
                repo
                    .observeActive()
                    .first()
                    .single()
                    .nextDueEpochDay,
            )
        }

    // R4: Stop repeating turns the rule off; it leaves the active list.
    @Test
    fun stop_removesFromActive() =
        runTest {
            repo.upsert(rule())
            repo.stop(RepeatRuleId("rule-1"))
            assertTrue(repo.observeActive().first().isEmpty())
            assertNull((repo.getForRecord(RecordId("rec-1")) as Result.Success).data)
        }

    // D9: deleting the entry stops its repeat.
    @Test
    fun stopForRecord_stopsOnlyThatRecordsRules() =
        runTest {
            repo.upsert(rule("a", record = "rec-1"))
            repo.upsert(rule("b", record = "rec-2"))
            repo.stopForRecord(RecordId("rec-1"))
            assertEquals(listOf("b"), repo.observeActive().first().map { it.id.value })
        }

    // R23 (phase A): repeat rules are in the grouped export; clear-all removes them.
    @Test
    fun export_includesRepeatRules_andClearAllRemovesThem() =
        runTest {
            repo.upsert(rule())
            val records =
                SqlDelightFinanceRecordRepository(
                    queries = database.financeRecordQueries,
                    eventQueries = database.eventQueries,
                    tombstoneQueries = database.financeRecordTombstoneQueries,
                    monthSyncQueries = database.financeRecordMonthSyncQueries,
                    dispatcher = Dispatchers.Unconfined,
                )
            val export =
                SqlDelightImportExportRepository(
                    financeRecordRepository = records,
                    eventRepository = SqlDelightEventRepository(database.eventQueries, Dispatchers.Unconfined),
                    debtRepository = SqlDelightDebtRepository(database.debtQueries, records, Dispatchers.Unconfined),
                    sharedCostRepository = SqlDelightSharedCostRepository(database.sharedCostQueries, records, Dispatchers.Unconfined),
                    repeatRuleRepository = repo,
                    dispatcher = Dispatchers.Unconfined,
                )
            val csv = (export.exportGrouped() as Result.Success).data.getValue("repeat_rules.csv")
            assertTrue(csv.lines()[1].startsWith("\"rule-1\",\"rec-1\",\"65000\",\"USD\",\"home\",\"Rent\",\"MONTHLY\""))
            SqlDelightClearDataRepository(database, Dispatchers.Unconfined).clearAll()
            assertTrue((repo.getAll() as Result.Success).data.isEmpty())
        }

    // D9 / R4: deleting the entry a repeat was set on stops that repeat in the same transaction, from any caller.
    @Test
    fun deletingTheSourceRecord_stopsItsRepeat() =
        runTest {
            val records =
                SqlDelightFinanceRecordRepository(
                    queries = database.financeRecordQueries,
                    eventQueries = database.eventQueries,
                    tombstoneQueries = database.financeRecordTombstoneQueries,
                    monthSyncQueries = database.financeRecordMonthSyncQueries,
                    dispatcher = Dispatchers.Unconfined,
                    repeatRuleQueries = database.repeatRuleQueries,
                )
            records.upsert(
                FinanceRecord(
                    id = RecordId("rec-1"),
                    money = Money(Amount(65_000), CurrencyCode("USD")),
                    homeCurrencyMoney = Money(Amount(65_000), CurrencyCode("USD")),
                    categoryId = CategoryId("home"),
                    type = RecordType.EXPENSE,
                    note = "Rent",
                    recordedAtEpochMillis = 1_000,
                ),
            )
            repo.upsert(rule())
            repo.upsert(rule(id = "rule-2", record = "rec-2"))

            records.delete(RecordId("rec-1"))

            val active = repo.observeActive().first().map { it.id.value }
            assertEquals(listOf("rule-2"), active)
        }
}
