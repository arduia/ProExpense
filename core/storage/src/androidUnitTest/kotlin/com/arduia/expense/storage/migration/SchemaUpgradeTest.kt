package com.arduia.expense.storage.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.Result
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.SqlDelightCategoryRepository
import com.arduia.expense.storage.repository.SqlDelightFinanceRecordRepository
import com.arduia.expense.storage.repository.SqlDelightFriendRepository
import com.arduia.expense.storage.repository.SqlDelightLoanRepository
import com.arduia.expense.storage.repository.SqlDelightPersonAliasRepository
import com.arduia.expense.storage.repository.SqlDelightPlanGroupRepository
import com.arduia.expense.storage.repository.SqlDelightPlanItemRepository
import com.arduia.expense.storage.repository.SqlDelightPlanRepository
import com.arduia.expense.storage.repository.SqlDelightRepeatRuleRepository
import com.arduia.expense.storage.repository.SqlDelightSettlementRepository
import com.arduia.expense.storage.repository.SqlDelightSharedCostRepository
import com.arduia.expense.storage.repository.inMemoryDatabase
import com.arduia.expense.storage.repository.oldDatabase
import com.arduia.expense.storage.repository.update
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-SYNC-3 R21, R22 · C27, C47, C49; REQ-PLN-6 C14, REQ-MORE-4, REQ-LOG-2 C2.
class SchemaUpgradeTest {
    private fun <T> ok(result: Result<T>): T = (result as Result.Success).data

    @Test
    fun anUpdatedDatabaseHasTheSameTablesAsANewOne() {
        val new = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { inMemoryDatabase(it) }
        for (version in 1..12) {
            val updated = oldDatabase(version).also { it.update(version) }
            assertEquals(schemaOf(new), schemaOf(updated), "from version $version")
        }
        assertEquals(13, ProExpenseDatabase.Schema.version)
    }

    @Test
    fun everyVersionUpdatesDirectlyAndKeepsWhatItHad() =
        runTest {
            for (version in 1..6) {
                val driver = oldDatabase(version)
                driver.seedOldest()
                val db = driver.update(version)

                val record = ok(SqlDelightFinanceRecordRepository(db, Unconfined).getById(RecordId("r1")))!!
                assertEquals(1_200, record.money.amount.valueInCents)
                assertEquals(RecordLink.ToPlan(PlanId("p1")), record.link)
                assertNull(record.tax)
                val plan = ok(SqlDelightPlanRepository(db, Unconfined).getById(PlanId("p1")))!!
                assertEquals("Wedding" to null, plan.name to plan.description)
                assertEquals(listOf("Venue"), SqlDelightPlanItemRepository(db, Unconfined).observe(plan.id).first().map { it.title })
                val meta = db.appMetaQueries.selectMeta().executeAsOne()
                assertEquals("Maya", meta.display_name)
                assertEquals("dark", meta.theme_mode)
                assertEquals("region" to 1L, meta.week_starts_on to meta.month_starts_on)
                assertEquals(0L, meta.tax_enabled)
                db.recentSearchQueries.upsertSearch("coffee", 1)
                db.profilePictureQueries.upsertPicture(2, null)
            }
        }

    @Test
    fun everyKindOfDataIsThereAfterTheUpdate() =
        runTest {
            val driver = oldDatabase(6)
            driver.seedOldest()
            driver.seedEverything()
            val db = driver.update(6)

            val records = SqlDelightFinanceRecordRepository(db, Unconfined)
            val links = ok(records.getAll()).associate { it.id.value to it.link.toString().substringBefore("(") }
            assertEquals(setOf("r1", "r2", "r3", "r4", "r5", "r6"), links.keys)
            assertEquals("ToSharedCost" to "ToLoan", links["r3"] to links["r4"])
            assertEquals(RecordLink.ToPlan(PlanId("p1"), personal = false), ok(records.getById(RecordId("r2")))!!.link)
            assertEquals(RecordLink.None, ok(records.getById(RecordId("r5")))!!.link, "the loan is gone")
            assertEquals("gone-category", ok(records.getById(RecordId("r6")))!!.categoryId.value)
            assertEquals(100, ok(records.getById(RecordId("r6")))!!.tax?.amount?.valueInCents)

            val group = SqlDelightPlanGroupRepository(db, Unconfined)
            assertEquals(listOf("r1"), group.observeFundPayments(PlanId("p1")).first().map { it.recordId })
            assertEquals(
                setOf("me", "aiko"),
                group
                    .observePeople(PlanId("p1"))
                    .first()
                    .map { it.personKey }
                    .toSet(),
            )
            assertEquals(
                listOf(Triple("aiko", 5_000L, "s1")),
                group.observeFund(PlanId("p1")).first().map { Triple(it.personKey, it.cents, it.settlementId) },
            )

            val splits = SqlDelightSharedCostRepository(db, records, Unconfined)
            val dinner = ok(splits.getById(SharedCostId("c1")))!!
            assertEquals(listOf("You", "Aiko Tanaka", "Ben", "Ben"), dinner.participants.map { it.name })
            val shares = (dinner.splitStrategy as SplitStrategy.CustomSplit).shares
            assertEquals(listOf(1_000L, 2_000L, 3_000L, 4_000L), dinner.participants.map { shares[it.id]?.amount?.valueInCents })
            assertEquals(dinner.participants[1].id, dinner.payerId)
            assertEquals(setOf(dinner.participants[2].id), dinner.settledParticipantIds)
            assertEquals("p1", dinner.eventId?.value)

            val loans = ok(SqlDelightLoanRepository(db, records, Unconfined).getAll())
            assertEquals(setOf("Aiko Tanaka", "Ben"), loans.map { it.personName }.toSet())
            assertEquals(listOf("aiko tanaka"), ok(SqlDelightSettlementRepository(db, Unconfined).getAll()).map { it.personKey })
            assertEquals(1, ok(SqlDelightRepeatRuleRepository(db, Unconfined).getAll()).size)

            val friends = SqlDelightFriendRepository(db, Unconfined)
            // REQ-SHC-3 R15, C17: everybody who would be in Friends is there, and the next start adds nobody.
            assertEquals(listOf("Aiko Tanaka", "Ben"), ok(friends.getAll()).map { it.name }.sorted())
            assertTrue(dinner.participants.drop(1).all { it.isFriend })
            assertEquals(0, ok(friends.linkAll()))
            assertContentEquals(byteArrayOf(1, 2), ok(friends.photo("f1")))
            // REQ-SYNC-3 C77: sent once after the update, and any later photo of another phone wins.
            assertEquals(
                listOf("f1@1 photo-6631"),
                driver.rows("SELECT id || '@' || changed_at || ' ' || sync_month FROM photo") { it.text(0) },
            )
            assertEquals(
                listOf(PersonAlias("aiko tanaka", "ben", false), PersonAlias("ben", "benny", true)),
                ok(SqlDelightPersonAliasRepository(db, Unconfined).getAll()),
            )
            val custom = ok(SqlDelightCategoryRepository(db, Unconfined).getAll()).single { it.id.value == "c-pets" }
            assertEquals("Pets", custom.name)
        }

    @Test
    fun theUpdateItselfIsNotAnEdit_andTheNextEditIsNewerThanAnyOldOne() =
        runTest {
            val driver = oldDatabase(6)
            driver.seedOldest()
            driver.exec("UPDATE finance_record SET updated_at = 9000000000000 WHERE id = 'r1'")
            val db = driver.update(6)

            val before = db.syncQueries.selectClock().executeAsOne()
            assertEquals(0L, before.last)
            assertEquals(0, driver.rows("SELECT count(*) FROM record WHERE changed_by <> ''") { it.number(0) }.single())
            db.recordQueries.setPaidFromFund("r1", "p1")
            assertEquals(
                9_000_000_000_001,
                db.syncQueries
                    .selectClock()
                    .executeAsOne()
                    .last,
            )
        }

    @Test
    fun deletionsBecomeDeletedRows_soAnOldCopyCannotBringThemBack() {
        val driver = oldDatabase(6)
        driver.seedOldest()
        driver.exec("INSERT INTO finance_record_tombstone VALUES ('gone', '2026-05', 700, 1)")
        listOf("DEBT", "FRIEND", "PLAN", "SETTLEMENT", "SHARED_COST").forEach {
            driver.exec("INSERT INTO people_tombstone VALUES ('$it', 'gone', 800)")
        }
        driver.update(6)

        assertEquals(
            listOf("700|700|2026-05"),
            driver.rows("SELECT changed_at, deleted_at, sync_month FROM record WHERE id = 'gone'") { row ->
                (0..2).joinToString("|") { row.getString(it).orEmpty() }
            },
        )
        listOf("loan", "person", "plan", "settlement", "split").forEach { table ->
            assertEquals(listOf(800L), driver.rows("SELECT deleted_at FROM $table WHERE id = 'gone'") { it.number(0) }, table)
        }
    }

    // Every phone must make the same IDs, or the first sync would bring everything twice.
    @Test
    fun twoPhonesGiveTheSameNamesAndSharesTheSameIds() {
        fun ids(): List<String> {
            val driver = oldDatabase(6)
            driver.seedOldest()
            driver.seedEverything()
            driver.update(6)
            return listOf("person", "split_share", "plan_person", "plan_budget", "plan_rate", "person_distinct")
                .flatMap { table -> driver.rows("SELECT id FROM $table ORDER BY id") { it.text(0) } }
        }
        assertEquals(ids(), ids())
        assertTrue("me" in ids())
    }

    // C49: the check stops an update that would lose money; the driver's transaction then keeps the old database.
    @Test
    fun aDifferenceInASumStopsTheUpdate() {
        val driver = oldDatabase(6)
        driver.seedOldest()
        driver.update(6)
        driver.exec("CREATE TABLE old_plan (id TEXT)")
        driver.exec("CREATE TABLE old_finance_record AS SELECT * FROM record")
        driver.exec("UPDATE old_finance_record SET amount_cents = amount_cents + 1")

        assertFailsWith<IllegalStateException> { SchemaSevenCheck(driver).compare() }
    }

    private fun schemaOf(driver: JdbcSqliteDriver): Map<String, String> =
        driver
            .rows("SELECT name, coalesce(sql, '') FROM sqlite_master WHERE name NOT LIKE 'sqlite_%'") { it.text(0) to it.text(1) }
            .associate { (name, sql) -> name to normalise(name, sql) }

    // A column added by an update stands at the end; its place does not matter, its definition does.
    private fun normalise(
        name: String,
        sql: String,
    ): String {
        val oneLine =
            sql
                .replace(Regex("--[^\\n]*"), "")
                .replace("\"", "")
                .replace(Regex("\\s+"), " ")
                .trim()
        if (name !in setOf("app_meta", "split_share")) return oneLine
        return oneLine
            .substringAfter("(")
            .substringBeforeLast(")")
            .split(",")
            .map { it.trim() }
            .sorted()
            .toString()
    }
}

/** What even version 1 could hold. */
private fun JdbcSqliteDriver.seedOldest() {
    exec(
        """
        INSERT INTO app_meta(id, home_currency_code, failed_attempt_count, biometric_enrolled, display_name, theme_mode)
        VALUES (1, 'USD', 0, 0, 'Maya', 'dark')
        """,
    )
    exec("INSERT INTO category(id, name) VALUES ('food', 'Food')")
    exec("INSERT INTO plan_item (id, plan_id, title) VALUES ('i1', 'p1', 'Venue')")
    exec(
        """
        INSERT INTO plan(id, name, name_key, plan_type, currency_code, limit_cents, created_at)
        VALUES ('p1', 'Wedding', 'wedding', 0, 'USD', 200000, 5)
        """,
    )
    record("r1", tag = "'PLAN', 'p1'")
}

private fun JdbcSqliteDriver.seedEverything() {
    record("r2", tag = "'PLAN_ONLY', 'p1'")
    record("r3", tag = "'SHARED_COST', 'c1'")
    record("r4", tag = "'DEBT', 'd1'")
    record("r5", tag = "'DEBT', 'no longer there'")
    record("r6", tag = "NULL, NULL", category = "gone-category")
    exec("UPDATE finance_record SET tax_cents = 100 WHERE id = 'r6'")
    exec("INSERT INTO category(id, name, is_custom, sort_order) VALUES ('c-pets', 'Pets', 1, 9)")
    exec("INSERT INTO friend(id, name, name_key, phone) VALUES ('f1', 'Aiko Tanaka', 'aiko tanaka', '1')")
    execute(null, "INSERT INTO friend_photo VALUES ('f1', ?)", 1) { bindBytes(0, byteArrayOf(1, 2)) }
    exec(
        "INSERT INTO debt_record(id, person_name, amount_cents, currency_code, direction, is_settled, recorded_at) VALUES ('d1', 'aiko  Tanaka', 700, 'USD', 0, 0, 8)",
    )
    exec(
        "INSERT INTO debt_record(id, person_name, amount_cents, currency_code, direction, is_settled, recorded_at) VALUES ('d2', 'ben', 900, 'THB', 1, 1, 4)",
    )
    exec(
        "INSERT INTO settlement(id, person_key, amount_cents, currency_code, direction, recorded_at) VALUES ('s1', 'aiko tanaka', 300, 'USD', 0, 9)",
    )
    exec(
        """
        INSERT INTO shared_cost(id, title, total_cents, currency_code, recorded_at, participants_json, custom_shares_json,
            payer_participant_id, settled_participant_ids_json, event_id)
        VALUES ('c1', 'Dinner', 10000, 'USD', 10,
            '[{"id":"a","name":"You"},{"id":"b","name":"Aiko Tanaka"},{"id":"c","name":"Ben"},{"id":"d","name":"Ben"}]',
            '{"type":"custom","shares":{"a":{"cents":1000,"code":"USD"},"b":{"cents":2000,"code":"USD"},"c":{"cents":3000,"code":"USD"},"d":{"cents":4000,"code":"USD"}}}',
            'b', '["c"]', 'p1')
        """,
    )
    exec("INSERT INTO person_alias(key_a, key_b, is_same_person) VALUES ('ben', 'benny', 1), ('aiko tanaka', 'ben', 0)")
    exec("INSERT INTO plan_person VALUES ('p1', 'me', 1), ('p1', 'aiko', 0)")
    exec("INSERT INTO plan_fund_entry VALUES ('e1', 'p1', 'aiko', 5000, 's1', 11)")
    exec("INSERT INTO plan_fund_payment VALUES ('r1', 'p1', 12)")
    exec("INSERT INTO trip_category_plan VALUES ('p1', 'food', 4000)")
    exec("INSERT INTO plan_rate VALUES ('p1', 'THB', 30000)")
    exec(
        """
        INSERT INTO repeat_rule(id, source_record_id, amount_cents, currency_code, category_id, frequency, anchor_day,
            next_due_epoch_day, updated_at)
        VALUES ('rule', 'r1', 1200, 'USD', 'food', 1, 3, 20500, 13)
        """,
    )
}

private fun JdbcSqliteDriver.record(
    id: String,
    tag: String,
    category: String = "food",
) = exec(
    """
    INSERT INTO finance_record(id, amount_cents, currency_code, category_id, type, recorded_at, updated_at,
        tag_type, tag_id, integrity_algo, integrity_hash)
    VALUES ('$id', 1200, 'USD', '$category', 0, 1767225600000, 77, $tag, 'SHA-256', 'x')
    """,
)
