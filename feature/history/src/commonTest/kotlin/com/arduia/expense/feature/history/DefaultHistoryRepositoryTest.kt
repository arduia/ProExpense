package com.arduia.expense.feature.history

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.DebtId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SharedCostId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultHistoryRepositoryTest {
    private class FakeFinanceRecordRepository(
        private val records: List<FinanceRecord>,
    ) : FinanceRecordRepository {
        override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(records)

        override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(records.firstOrNull { it.id == id })

        override suspend fun upsert(record: FinanceRecord): Result<Unit> = Result.Success(Unit)

        override suspend fun delete(id: RecordId): Result<Unit> = Result.Success(Unit)

        override fun observeAll(): Flow<List<FinanceRecord>> = flowOf(records)

        override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = Result.Success(records.any { it.id == id })

        override suspend fun getRecordsPage(
            filter: RecordPageFilter,
            cursor: RecordPageCursor?,
            limit: Int,
        ): Result<List<FinanceRecord>> {
            val sorted =
                records.sortedWith(
                    compareByDescending<FinanceRecord> { it.recordedAtEpochMillis }.thenByDescending { it.id.value },
                )
            val fromEpochMillis = filter.fromEpochMillis
            val toEpochMillis = filter.toEpochMillis
            val query = filter.query
            val filtered =
                sorted.filter { record ->
                    (filter.categoryIds.isEmpty() || record.categoryId in filter.categoryIds) &&
                        (fromEpochMillis == null || record.recordedAtEpochMillis >= fromEpochMillis) &&
                        (toEpochMillis == null || record.recordedAtEpochMillis <= toEpochMillis) &&
                        (query.isNullOrBlank() || (record.note?.contains(query, ignoreCase = true) ?: false))
                }
            val afterCursor =
                if (cursor == null) {
                    filtered
                } else {
                    filtered.filter {
                        it.recordedAtEpochMillis < cursor.recordedAtEpochMillis ||
                            (it.recordedAtEpochMillis == cursor.recordedAtEpochMillis && it.id.value < cursor.recordId.value)
                    }
                }
            return Result.Success(afterCursor.take(limit))
        }

        override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> =
            Result.Success(records.any { it.categoryId == categoryId })

        override fun observeChangeSignal() = flowOf(RecordChangeSignal(records.size.toLong(), 0L))
    }

    private val usd = CurrencyCode("USD")

    private fun atUtc(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 12,
    ): Long = LocalDateTime(year, month, day, hour, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()

    private fun record(
        id: String,
        epochMillis: Long,
        homeCents: Long,
        type: RecordType = RecordType.EXPENSE,
        category: String = "food",
        note: String? = null,
        currency: CurrencyCode = usd,
        link: RecordLink = RecordLink.None,
    ) = FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(homeCents), currency),
        homeCurrencyMoney = Money(Amount(homeCents), usd),
        categoryId = CategoryId(category),
        type = type,
        note = note,
        recordedAtEpochMillis = epochMillis,
        link = link,
    )

    private fun repository(records: List<FinanceRecord>) =
        DefaultHistoryRepository(
            financeRecordRepository = FakeFinanceRecordRepository(records),
        )

    @Test
    fun getRecords_filtersByCategoryDateAndQuery() =
        runTest {
            val records =
                listOf(
                    record("a", atUtc(2026, 6, 10), 100, category = "food", note = "Coffee shop"),
                    record("b", atUtc(2026, 6, 20), 200, category = "transport", note = "Taxi"),
                    record("c", atUtc(2026, 7, 1), 300, category = "food", note = "Groceries"),
                )
            val repo = repository(records)

            val byCategory = repo.getRecords(RecordHistoryFilter(categoryIds = setOf(CategoryId("food"))))
            assertTrue(byCategory is Result.Success)
            assertEquals(setOf("a", "c"), byCategory.data.map { it.id.value }.toSet())

            val byRange =
                repo.getRecords(
                    RecordHistoryFilter(fromEpochMillis = atUtc(2026, 6, 1), toEpochMillis = atUtc(2026, 6, 30)),
                )
            assertTrue(byRange is Result.Success)
            assertEquals(setOf("a", "b"), byRange.data.map { it.id.value }.toSet())

            val byQuery = repo.getRecords(RecordHistoryFilter(query = "coffee"))
            assertTrue(byQuery is Result.Success)
            assertEquals(listOf("a"), byQuery.data.map { it.id.value })
        }

    @Test
    fun getRecords_kindFilter_isMutuallyExclusiveWithCategoryAndReciprocal() =
        runTest {
            val records =
                listOf(
                    record("food", atUtc(2026, 6, 10), 100, category = "food"),
                    record(
                        "split",
                        atUtc(2026, 6, 11),
                        200,
                        category = "shopping",
                        link = RecordLink.ToSharedCost(SharedCostId("split-1")),
                    ),
                    record(
                        "debt",
                        atUtc(2026, 6, 12),
                        300,
                        category = "shopping",
                        link = RecordLink.ToDebt(DebtId("debt")),
                    ),
                )
            val repo = repository(records)

            val splitOnly = repo.getRecords(RecordHistoryFilter(kind = RecordKindFilter.SPLIT))
            assertTrue(splitOnly is Result.Success)
            assertEquals(listOf("split"), splitOnly.data.map { it.id.value })

            val debtOnly = repo.getRecords(RecordHistoryFilter(kind = RecordKindFilter.DEBT))
            assertTrue(debtOnly is Result.Success)
            assertEquals(listOf("debt"), debtOnly.data.map { it.id.value })

            // Picking the real "Shopping" category must not also pull in the Split/Debt records
            // bookkeeped under that same sentinel category id.
            val byShoppingCategory = repo.getRecords(RecordHistoryFilter(categoryIds = setOf(CategoryId("shopping"))))
            assertTrue(byShoppingCategory is Result.Success)
            assertEquals(emptyList(), byShoppingCategory.data.map { it.id.value })
        }

    @Test
    fun getSummary_monthly_sumsExpensesInMonthOnly() =
        runTest {
            val records =
                listOf(
                    record("a", atUtc(2026, 6, 5), 100),
                    record("b", atUtc(2026, 6, 15), 200),
                    record("income", atUtc(2026, 6, 20), 9999, type = RecordType.INCOME),
                    record("other-month", atUtc(2026, 7, 1), 300),
                )
            val repo = repository(records)

            val result = repo.getSummary(SummaryPeriod.MONTHLY, atUtc(2026, 6, 10))
            assertTrue(result is Result.Success)
            assertEquals(2, result.data.recordCount)
            assertEquals(300L, result.data.totalInHomeCurrency.amount.valueInCents)
            assertEquals(usd, result.data.totalInHomeCurrency.currency)
        }

    @Test
    fun getSummary_daily_boundsToAnchorDay() =
        runTest {
            val records =
                listOf(
                    record("a", atUtc(2026, 6, 10, hour = 0), 100),
                    record("b", atUtc(2026, 6, 10, hour = 23), 200),
                    record("before", atUtc(2026, 6, 9, hour = 23), 400),
                    record("after", atUtc(2026, 6, 11, hour = 0), 500),
                )
            val repo = repository(records)

            val result = repo.getSummary(SummaryPeriod.DAILY, atUtc(2026, 6, 10))
            assertTrue(result is Result.Success)
            assertEquals(2, result.data.recordCount)
            assertEquals(300L, result.data.totalInHomeCurrency.amount.valueInCents)
        }

    @Test
    fun getSummary_emptyPeriod_returnsZeroInHomeCurrency() =
        runTest {
            val records =
                listOf(
                    record("other-month", atUtc(2026, 7, 1), 300),
                )
            val repo = repository(records)

            val result = repo.getSummary(SummaryPeriod.MONTHLY, atUtc(2026, 6, 10))
            assertTrue(result is Result.Success)
            assertEquals(0, result.data.recordCount)
            assertEquals(0L, result.data.totalInHomeCurrency.amount.valueInCents)
            assertEquals(CurrencyCode("USD"), result.data.totalInHomeCurrency.currency)
        }

    @Test
    fun getRecordsPage_mapsRecordHistoryFilterOntoPageFilterAndDelegates() =
        runTest {
            val records =
                listOf(
                    record("a", atUtc(2026, 6, 10), 100, category = "food", note = "Coffee shop"),
                    record("b", atUtc(2026, 6, 20), 200, category = "transport", note = "Taxi"),
                )
            val repo = repository(records)

            val page =
                repo.getRecordsPage(
                    filter = RecordHistoryFilter(categoryIds = setOf(CategoryId("food"))),
                    limit = 10,
                )

            assertTrue(page is Result.Success)
            assertEquals(listOf("a"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_passesCursorThrough() =
        runTest {
            val records =
                listOf(
                    record("a", atUtc(2026, 6, 10), 100),
                    record("b", atUtc(2026, 6, 20), 200),
                )
            val repo = repository(records)
            val cursor = RecordPageCursor(atUtc(2026, 6, 20), RecordId("b"))

            val page = repo.getRecordsPage(cursor = cursor, limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(listOf("a"), page.data.map { it.id.value })
        }

    @Test
    fun hasAnyRecordIn_delegatesToExistsByCategory() =
        runTest {
            val records = listOf(record("a", atUtc(2026, 6, 10), 100, category = "food"))
            val repo = repository(records)

            assertEquals(true, (repo.hasAnyRecordIn(CategoryId("food")) as Result.Success).data)
            assertEquals(false, (repo.hasAnyRecordIn(CategoryId("transport")) as Result.Success).data)
        }

    // REQ-PLN-1 E12 / C19: an event-only expense is not personal spending.
    @Test
    fun eventOnlyExpensesStayOutOfRecordsAndSummary() =
        runTest {
            val records =
                listOf(
                    record("mine", atUtc(2026, 6, 10), 100),
                    record("trip", atUtc(2026, 6, 10), 900, link = RecordLink.ToPlan(PlanId("bali"), personal = false)),
                    record("shown", atUtc(2026, 6, 10), 50, link = RecordLink.ToPlan(PlanId("bali"))),
                )
            val repo = repository(records)

            val all = repo.getRecords()
            assertTrue(all is Result.Success)
            assertEquals(setOf("mine", "shown"), all.data.map { it.id.value }.toSet())

            val month = repo.getSummary(SummaryPeriod.MONTHLY, atUtc(2026, 6, 15))
            assertTrue(month is Result.Success)
            assertEquals(150L, month.data.totalInHomeCurrency.amount.valueInCents)
        }
}
