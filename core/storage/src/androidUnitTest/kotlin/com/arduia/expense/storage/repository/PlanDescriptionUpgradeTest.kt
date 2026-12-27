package com.arduia.expense.storage.repository

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.PlanId
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PLN-6 R10, C14 — updating the app keeps every stored plan, and the new column takes part in sync.
class PlanDescriptionUpgradeTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)

    private fun exec(sql: String) {
        driver.execute(null, sql, 0)
    }

    /** The plan table and its trigger as versions 2 and 3 shipped them, with one plan and its item. */
    private fun oldPlanTable() {
        ProExpenseDatabase.Schema.create(driver).value
        driver.dropTaxColumns()
        exec("DROP TABLE plan")
        exec(
            """
            CREATE TABLE plan (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, name_key TEXT NOT NULL UNIQUE,
                plan_type INTEGER NOT NULL, start_date TEXT, end_date TEXT, currency_code TEXT NOT NULL,
                limit_cents INTEGER, trip_currency_code TEXT, status INTEGER NOT NULL DEFAULT 0,
                is_archived INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL, closed_at INTEGER,
                updated_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        exec(
            """
            CREATE TRIGGER plan_stamp_update AFTER UPDATE OF name, name_key, plan_type, start_date, end_date,
            currency_code, limit_cents, trip_currency_code, status, is_archived, closed_at ON plan
            BEGIN
                UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
            END
            """.trimIndent(),
        )
        // Before the plan: a new item stamps the plan it belongs to.
        exec("INSERT INTO plan_item (id, plan_id, title) VALUES ('i1', 'p1', 'Venue')")
        exec(
            "INSERT INTO plan VALUES " +
                "('p1', 'Wedding', 'wedding', 0, '2026-06-04', '2026-06-06', 'USD', 200000, NULL, 0, 0, 5, NULL, 77)",
        )
    }

    private fun stamp(): Long =
        driver
            .executeQuery(
                null,
                "SELECT updated_at FROM plan WHERE id = 'p1'",
                { cursor ->
                    cursor.next()
                    QueryResult.Value(cursor.getLong(0)!!)
                },
                0,
            ).value

    @Test
    fun updatingFromTheVersionBeforeKeepsPlansAndCanTakeADescription() = keepsItsPlans(from = 3)

    @Test
    fun updatingAcrossSeveralVersionsKeepsPlansAndCanTakeADescription() {
        assertEquals(6, ProExpenseDatabase.Schema.version)
        keepsItsPlans(from = 2)
    }

    private fun keepsItsPlans(from: Long) =
        runTest {
            oldPlanTable()
            if (from < 3) exec("DROP TABLE profile_picture")
            exec("ALTER TABLE app_meta DROP COLUMN week_starts_on")
            exec("ALTER TABLE app_meta DROP COLUMN month_starts_on")

            ProExpenseDatabase.Schema.migrate(driver, from, ProExpenseDatabase.Schema.version).value

            val db = ProExpenseDatabase(driver)
            val plans = SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined)
            val items = SqlDelightPlanItemRepository(db.planQueries, db.financeRecordQueries, Dispatchers.Unconfined)
            val plan = (plans.getById(PlanId("p1")) as Result.Success).data!!
            assertEquals("Wedding", plan.name)
            assertEquals(CurrencyCode("USD"), plan.currency)
            assertEquals(200_000L, plan.limitCents)
            assertEquals("2026-06-04" to "2026-06-06", plan.startDate to plan.endDate)
            assertNull(plan.description)
            assertEquals(listOf("Venue"), items.observe(plan.id).first().map { it.title })
            assertEquals(77L, stamp())

            db.planQueries.transaction { exec("UPDATE plan SET description = 'Lake Road' WHERE id = 'p1'") }
            assertTrue(stamp() > 77L, "a changed description must be seen by sync")
        }
}
