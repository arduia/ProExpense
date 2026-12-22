package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val usd = CurrencyCode("USD")
private val wedding = PlanId("p1")

// REQ-PLN-1 E11, E15–E17, E19 · C24, C25, C29, C30, C36, C37
class ConfirmBoughtTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val db = inMemoryDatabase(driver)
    private val records =
        SqlDelightFinanceRecordRepository(
            queries = db.financeRecordQueries,
            tombstoneQueries = db.financeRecordTombstoneQueries,
            dispatcher = Dispatchers.Unconfined,
        )
    private val items = SqlDelightPlanItemRepository(db.planQueries, db.financeRecordQueries, Dispatchers.Unconfined)
    private val cake = PlanItem("i1", wedding, "Cake", expectedCents = 15_000, categoryId = "shopping")

    private suspend fun seed() {
        SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined)
            .upsert(Plan(wedding, "Wedding", PlanType.EVENT, usd, 200_000L))
        items.upsert(cake)
    }

    private fun failOn(write: String) {
        driver.execute(null, "CREATE TRIGGER full_disk BEFORE $write BEGIN SELECT RAISE(ABORT, 'full'); END", 0)
    }

    private fun expense(id: String) =
        FinanceRecord(
            id = RecordId(id),
            money = Money(Amount(15_000), usd),
            homeCurrencyMoney = Money(Amount(15_000), usd),
            categoryId = CategoryId("shopping"),
            type = RecordType.EXPENSE,
            note = "Cake",
            recordedAtEpochMillis = 1_000,
            link = RecordLink.ToPlan(wedding),
        )

    private suspend fun stored() = items.observe(wedding).first().single()

    private suspend fun recordIds() = (records.getAll() as Result.Success).data.map { it.id.value }

    @Test
    fun confirmingWithAnExpenseSavesItLinksItAndTicksTheItem() =
        runTest {
            seed()
            assertEquals(Result.Success(true), items.confirmBought("i1", expense("r1")))
            assertEquals(cake.copy(bought = true, linkedRecordId = "r1"), stored())
            assertEquals(listOf("r1"), recordIds())
            assertEquals(Result.Success(true), records.verifyIntegrity(RecordId("r1")))
        }

    @Test
    fun confirmingWithoutAnExpenseOnlyTicksTheItem() =
        runTest {
            seed()
            assertEquals(Result.Success(true), items.confirmBought("i1", null))
            assertEquals(cake.copy(bought = true), stored())
            assertTrue(recordIds().isEmpty())
        }

    @Test
    fun aSecondConfirmWritesNothing() =
        runTest {
            seed()
            items.confirmBought("i1", expense("r1"))
            assertEquals(Result.Success(false), items.confirmBought("i1", expense("r2")))
            assertEquals(listOf("r1"), recordIds())
            assertEquals("r1", stored().linkedRecordId)
        }

    @Test
    fun anExpenseThatCannotBeSavedLeavesTheItemUnticked() =
        runTest {
            seed()
            failOn("INSERT ON finance_record")
            assertIs<Result.Error>(items.confirmBought("i1", expense("r1")))
            assertEquals(cake, stored())
            assertTrue(recordIds().isEmpty())
        }

    @Test
    fun aTickThatCannotBeSavedLeavesNoExpense() =
        runTest {
            seed()
            failOn("UPDATE ON plan_item")
            assertIs<Result.Error>(items.confirmBought("i1", expense("r1")))
            assertTrue(recordIds().isEmpty())
        }

    @Test
    fun anItemThatIsGoneFailsAndSavesNoExpense() =
        runTest {
            seed()
            assertIs<Result.Error>(items.confirmBought("gone", expense("r1")))
            assertTrue(recordIds().isEmpty())
        }

    @Test
    fun deletingTheCategoryClearsItFromTheItem() =
        runTest {
            seed()
            SqlDelightCategoryRepository(db.categoryQueries, Dispatchers.Unconfined).delete(CategoryId("shopping"))
            assertNull(stored().categoryId)
        }

    @Test
    fun theCategorySurvivesTheItemFileAndOlderFilesHaveNone() {
        assertEquals(listOf(cake), PlanCsv.parseItems(PlanCsv.itemsToCsv(listOf(cake))).items)
        val older =
            "id,plan_id,title,priority,expected_cents,bought,linked_record_id,position\n" +
                "i1,p1,Cake,NICE_TO_HAVE,15000,false,,0\n"
        val parsed = PlanCsv.parseItems(older)
        assertEquals(0, parsed.skipped)
        assertEquals(
            listOf(PlanItem("i1", wedding, "Cake", ItemPriority.NICE_TO_HAVE, 15_000)),
            parsed.items,
        )
    }
}
