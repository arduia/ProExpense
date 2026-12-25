package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.RecordTotals
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US-HIS-2, US-HIS-3 and US-HIS-7 on real SQL: search, filter, totals, latest entry, Undo and the first migration. */
class JournalQueriesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val database: ProExpenseDatabase = inMemoryDatabase(driver)
    private val repo =
        SqlDelightFinanceRecordRepository(
            queries = database.financeRecordQueries,
            tombstoneQueries = database.financeRecordTombstoneQueries,
            dispatcher = Dispatchers.Unconfined,
        )

    private fun record(
        id: String,
        cents: Long = 500,
        at: Long = 1_000,
        category: String = "food",
        note: String? = null,
        type: RecordType = RecordType.EXPENSE,
        link: RecordLink = RecordLink.None,
        currency: String = "USD",
        homeCents: Long = cents,
    ) = FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(cents), CurrencyCode(currency)),
        homeCurrencyMoney = Money(Amount(homeCents), CurrencyCode("USD")),
        categoryId = CategoryId(category),
        type = type,
        note = note,
        recordedAtEpochMillis = at,
        link = link,
    )

    private suspend fun ids(filter: RecordPageFilter): Set<String> =
        (repo.getRecordsPage(filter, null, 100) as Result.Success).data.map { it.id.value }.toSet()

    private suspend fun totals(filter: RecordPageFilter = RecordPageFilter()): RecordTotals =
        (repo.getTotals(filter) as Result.Success).data

    @Test
    fun search_findsNoteCategoryAndAmount() =
        runTest {
            repo.upsert(record("note", note = "Coffee with Aiko"))
            repo.upsert(record("category", category = "coffee", note = "Oat latte"))
            repo.upsert(record("amount", cents = 1_240, note = "Lunch"))
            repo.upsert(record("other", note = "Bus"))

            assertEquals(
                setOf("note", "category"),
                ids(RecordPageFilter(query = "coffee", searchCategoryIds = setOf(CategoryId("coffee")))),
            )
            assertEquals(setOf("amount"), ids(RecordPageFilter(query = "12.40", amountQuery = "12.40")))
        }

    @Test
    fun search_amount_matchesOriginalAndHomeCurrency() =
        runTest {
            repo.upsert(record("thb", cents = 35_000, currency = "THB", homeCents = 1_005))

            assertEquals(setOf("thb"), ids(RecordPageFilter(query = "350", amountQuery = "350")))
            assertEquals(setOf("thb"), ids(RecordPageFilter(query = "10.05", amountQuery = "10.05")))
        }

    @Test
    fun search_findsLinkedPersonSplitAndPlanNames_notTheStoredFormat() =
        runTest {
            exec(
                "INSERT INTO debt_record(id, person_name, amount_cents, currency_code, direction, is_settled) " +
                    "VALUES ('d1','Mina',100,'USD',0,0)",
            )
            exec(
                "INSERT INTO shared_cost(id, title, total_cents, currency_code, recorded_at, participants_json) " +
                    "VALUES ('s1','Dinner',100,'USD',1,'[{\"id\":\"p1\",\"name\":\"Ravi\"}]')",
            )
            exec(
                "INSERT INTO plan(id, name, name_key, plan_type, currency_code, created_at) " +
                    "VALUES ('p1','Bali Trip','bali trip',1,'USD',1)",
            )
            repo.upsert(record("d1", link = RecordLink.ToLoan(LoanId("d1"))))
            repo.upsert(record("split", link = RecordLink.ToSharedCost(SharedCostId("s1"))))
            repo.upsert(record("trip", link = RecordLink.ToPlan(PlanId("p1"))))

            assertEquals(setOf("d1"), ids(RecordPageFilter(query = "mina")))
            assertEquals(setOf("split"), ids(RecordPageFilter(query = "ravi")))
            assertEquals(setOf("split"), ids(RecordPageFilter(query = "dinner")))
            assertEquals(setOf("trip"), ids(RecordPageFilter(query = "bali")))
            assertEquals(emptySet(), ids(RecordPageFilter(query = "name")))
        }

    @Test
    fun search_wildcardsMatchThemselves() =
        runTest {
            repo.upsert(record("percent", note = "50% off"))
            repo.upsert(record("underscore", note = "a_b"))
            repo.upsert(record("slash", note = "c\\d"))
            repo.upsert(record("plain", note = "axb 500 off"))

            assertEquals(setOf("percent"), ids(RecordPageFilter(query = "50%")))
            assertEquals(setOf("underscore"), ids(RecordPageFilter(query = "a_b")))
            assertEquals(setOf("slash"), ids(RecordPageFilter(query = "c\\d")))
        }

    @Test
    fun filter_combinesCategoriesKindAndCurrency() =
        runTest {
            repo.upsert(record("food"))
            repo.upsert(record("bus", category = "transport"))
            repo.upsert(record("thb", category = "transport", currency = "THB"))
            repo.upsert(record("bill", category = "bills"))
            repo.upsert(record("salary", category = "food", type = RecordType.INCOME))
            repo.upsert(record("split", link = RecordLink.ToSharedCost(SharedCostId("s"))))

            val two = setOf(CategoryId("food"), CategoryId("transport"))
            assertEquals(setOf("food", "bus", "thb", "salary"), ids(RecordPageFilter(categoryIds = two)))
            assertEquals(setOf("food", "bus", "thb"), ids(RecordPageFilter(categoryIds = two, kind = RecordKindFilter.SPENT)))
            assertEquals(setOf("salary"), ids(RecordPageFilter(kind = RecordKindFilter.INCOME)))
            assertEquals(setOf("thb"), ids(RecordPageFilter(categoryIds = two, currency = CurrencyCode("THB"))))
            assertEquals(setOf("split"), ids(RecordPageFilter(categoryIds = two, kind = RecordKindFilter.SPLIT)))
            assertEquals(listOf("THB", "USD"), (repo.getCurrencies() as Result.Success).data.map { it.code })
        }

    @Test
    fun totals_coverEveryMatchInHomeCurrency_andKeepIncomeApart() =
        runTest {
            repeat(60) { repo.upsert(record("e$it", cents = 100, at = it.toLong(), note = "tea")) }
            repo.upsert(record("thb", cents = 35_000, currency = "THB", homeCents = 1_000, note = "tea"))
            repo.upsert(record("pay", cents = 9_000, type = RecordType.INCOME, note = "tea refund"))
            repo.upsert(record("group", cents = 7_000, note = "tea", link = RecordLink.ToPlan(PlanId("p"), personal = false)))

            assertEquals(RecordTotals(spentCents = 7_000, incomeCents = 9_000, count = 62), totals(RecordPageFilter(query = "tea")))
            assertEquals(RecordTotals(), totals(RecordPageFilter(query = "nothing like this")))
        }

    @Test
    fun totals_agreeWithTheListForEveryFilter() =
        runTest {
            val links = listOf(RecordLink.None, RecordLink.ToSharedCost(SharedCostId("s")), RecordLink.ToPlan(PlanId("p")))
            repeat(48) { i ->
                repo.upsert(
                    record(
                        id = "r$i",
                        cents = 100L + i,
                        at = i * 10L,
                        category = listOf("food", "bills")[i % 2],
                        note = if (i % 3 == 0) "coffee" else null,
                        type = if (i % 5 == 0) RecordType.INCOME else RecordType.EXPENSE,
                        link = links[i % 3],
                        currency = if (i % 7 == 0) "THB" else "USD",
                    ),
                )
            }
            val food = setOf(CategoryId("food"))
            val filters =
                (listOf<RecordKindFilter?>(null) + RecordKindFilter.entries).flatMap { kind ->
                    listOf(
                        RecordPageFilter(kind = kind),
                        RecordPageFilter(kind = kind, categoryIds = food),
                        RecordPageFilter(kind = kind, query = "coffee", searchCategoryIds = food),
                        RecordPageFilter(kind = kind, fromEpochMillis = 100, toEpochMillis = 300, currency = CurrencyCode("USD")),
                        RecordPageFilter(kind = kind, query = "1.1", amountQuery = "1.1"),
                    )
                }
            filters.forEach { filter ->
                val listed = (repo.getRecordsPage(filter, null, 100) as Result.Success).data
                val expected =
                    RecordTotals(
                        spentCents = listed.filter { it.type == RecordType.EXPENSE }.sumOf { it.homeCurrencyMoney.amount.valueInCents },
                        incomeCents = listed.filter { it.type == RecordType.INCOME }.sumOf { it.homeCurrencyMoney.amount.valueInCents },
                        count = listed.size,
                    )
                assertEquals(expected, totals(filter), "$filter")
            }
        }

    @Test
    fun latestBefore_followsTheFilter_andIsNullWhenNothingIsEarlier() =
        runTest {
            repo.upsert(record("old", at = 1_000, category = "bills"))
            repo.upsert(record("mid", at = 2_000))
            repo.upsert(record("edge", at = 3_000))

            assertEquals(2_000, (repo.getLatestBefore(3_000) as Result.Success).data)
            val bills = RecordPageFilter(categoryIds = setOf(CategoryId("bills")))
            assertEquals(1_000, (repo.getLatestBefore(3_000, bills) as Result.Success).data)
            assertNull((repo.getLatestBefore(1_000) as Result.Success).data)
        }

    @Test
    fun paging_staysCompleteWithASearch() =
        runTest {
            repeat(10) { repo.upsert(record("r$it", at = it / 2L, note = "tea")) }
            val filter = RecordPageFilter(query = "tea")
            val seen = mutableListOf<String>()
            var cursor: RecordPageCursor? = null
            do {
                val page = (repo.getRecordsPage(filter, cursor, 3) as Result.Success).data
                seen += page.map { it.id.value }
                cursor = page.lastOrNull()?.let { RecordPageCursor(it.recordedAtEpochMillis, it.id) }
            } while (page.isNotEmpty())
            assertEquals(10, seen.toSet().size)
            assertEquals(10, seen.size)
        }

    @Test
    fun restore_bringsTheEntryBackUnchanged_andWithdrawsTheDeletion() =
        runTest {
            val original = record("gone", note = "Haircut", cents = 1_500)
            repo.upsert(original)
            repo.delete(original.id)
            val deletedAt = database.financeRecordTombstoneQueries.selectDeletedAt("gone").executeAsOne()

            assertTrue(repo.restore(original) is Result.Success)

            val back = assertNotNull((repo.getById(original.id) as Result.Success).data)
            assertEquals(original, back.copy(integrity = null))
            assertNull(database.financeRecordTombstoneQueries.selectDeletedAt("gone").executeAsOneOrNull())
            assertTrue(
                database.financeRecordQueries
                    .selectRecordById("gone")
                    .executeAsOne()
                    .updated_at > deletedAt,
            )
        }

    @Test
    fun recentSearches_keepTheLastFiveNewestFirst_withoutRepeats() =
        runTest {
            val recents = SqlDelightRecentSearchRepository(database.recentSearchQueries, Dispatchers.Unconfined)
            listOf("one", "two", "three", "four", "five", "six", " Three ", "  ").forEach { recents.remember(it) }

            assertEquals(listOf("Three", "six", "five", "four", "two"), current())
            recents.remove("six")
            assertEquals(listOf("Three", "five", "four", "two"), current())
            recents.clear()
            assertEquals(emptyList(), current())
        }

    @Test
    fun clearingExpensesOrEverything_removesRecentSearches() =
        runTest {
            val recents = SqlDelightRecentSearchRepository(database.recentSearchQueries, Dispatchers.Unconfined)
            val clear = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)
            recents.remember("mina")
            clear.clearLoans()
            assertEquals(listOf("mina"), current())
            clear.clearExpenses()
            assertEquals(emptyList(), current())
            recents.remember("mina")
            clear.clearAll()
            assertEquals(emptyList(), current())
        }

    @Test
    fun upgradingFromVersion1_keepsEntries_andAddsRecentSearches() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            ProExpenseDatabase.Schema.create(driver).value
            driver.execute(null, "DROP TABLE recent_search", 0)
            driver.execute(null, "DROP TABLE profile_picture", 0)
            val old = ProExpenseDatabase(driver)
            val oldRepo =
                SqlDelightFinanceRecordRepository(
                    queries = old.financeRecordQueries,
                    tombstoneQueries = old.financeRecordTombstoneQueries,
                    dispatcher = Dispatchers.Unconfined,
                )
            oldRepo.upsert(record("kept", note = "before the update"))

            // 3 to 4 adds a column to a table this database already has in full; PlanDescriptionUpgradeTest covers it.
            ProExpenseDatabase.Schema.migrate(driver, 1, 3).value

            assertEquals("before the update", (oldRepo.getById(RecordId("kept")) as Result.Success).data?.note)
            old.recentSearchQueries.upsertSearch("coffee", 1)
            old.recentSearchQueries.upsertSearch("Coffee", 2)
            assertEquals(listOf("Coffee"), old.recentSearchQueries.selectRecent(5).executeAsList())
        }

    private fun current(): List<String> = database.recentSearchQueries.selectRecent(10).executeAsList()

    private fun exec(sql: String) {
        driver.execute(null, sql, 0)
    }
}
