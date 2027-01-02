package com.arduia.expense.storage

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import com.arduia.expense.storage.repository.inMemoryDatabase
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-SYNC-3 R3, R4 — rules every synced table must keep, also one added later.
class SyncedTablesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { inMemoryDatabase(it) }

    private val synced =
        driver.rows(
            "SELECT m.name FROM sqlite_master m WHERE m.type = 'table' AND m.name <> 'sync_unknown' " +
                "AND EXISTS (SELECT 1 FROM pragma_table_info(m.name) c WHERE c.name = 'changed_at') ORDER BY m.name",
        ) { it.text(0) }

    @Test
    fun everySyncedTableHasTheFiveSyncColumnsAndBothStamps() {
        assertEquals(20, synced.size)
        synced.forEach { table ->
            val columns = driver.rows("SELECT name FROM pragma_table_info('$table')") { it.text(0) }
            assertTrue(columns.containsAll(listOf("id", "changed_at", "changed_by", "deleted_at", "sync_month", "extra")), table)
            val triggers = driver.rows("SELECT sql FROM sqlite_master WHERE type = 'trigger' AND tbl_name = '$table'") { it.text(0) }
            assertTrue(triggers.any { "AFTER INSERT" in it } && triggers.any { "AFTER UPDATE" in it }, table)
        }
    }

    // R41: a table or setting that is added later has to be put on one of the two sides, so none is forgotten.
    @Test
    fun whatDoesNotSyncIsNamedHere() {
        val tables = driver.rows("SELECT name FROM sqlite_master WHERE type = 'table'") { it.text(0) }
        assertEquals(
            setOf("account", "account_key", "app_meta", "profile_picture", "recent_search", "sync_clock", "sync_file", "sync_unknown"),
            tables.toSet() - synced.toSet(),
        )
        val settings = driver.rows("SELECT name FROM pragma_table_info('app_meta')") { it.text(0) }
        val shared =
            setOf(
                "home_currency_code",
                "monthly_budget_cents",
                "default_category_id",
                "week_starts_on",
                "month_starts_on",
                "tax_enabled",
                "tax_basis_points",
                "tax_category_ids",
            )
        val ofThisPhone =
            setOf(
                "id",
                "failed_attempt_count",
                "lockout_until",
                "security_answer_hash",
                "security_question_id",
                "biometric_enrolled",
                "biometric_wrapped_key",
                "display_name",
                "onboarding_completed",
                "pin_hash",
                "language_tag",
                "theme_mode",
                "stay_unlocked_in_background",
                "sync_connected",
                "sync_account_email",
                "sync_last_synced_at",
                "last_backup_at",
                "last_backup_records",
                "last_backup_place",
                "last_backup_version",
            )
        assertEquals(shared + ofThisPhone, settings.toSet())
    }

    // It deletes the old row first: links would break, and unknown fields and the deletion mark would be lost.
    @Test
    fun noQueryReplacesASyncedRow() {
        val queries = File("src/commonMain/sqldelight/com/arduia/expense/storage/db").listFiles().orEmpty()
        assertTrue(queries.isNotEmpty())
        val replaced =
            queries.flatMap { file ->
                Regex("OR\\s+REPLACE\\s+INTO\\s+(\\w+)", RegexOption.IGNORE_CASE).findAll(file.readText()).map { it.groupValues[1] }
            }
        assertEquals(emptyList(), replaced.filter { it in synced })
    }
}
