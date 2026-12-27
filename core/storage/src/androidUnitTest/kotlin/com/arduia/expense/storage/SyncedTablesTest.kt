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
        assertEquals(17, synced.size)
        synced.forEach { table ->
            val columns = driver.rows("SELECT name FROM pragma_table_info('$table')") { it.text(0) }
            assertTrue(columns.containsAll(listOf("id", "changed_at", "changed_by", "deleted_at", "sync_month", "extra")), table)
            val triggers = driver.rows("SELECT sql FROM sqlite_master WHERE type = 'trigger' AND tbl_name = '$table'") { it.text(0) }
            assertTrue(triggers.any { "AFTER INSERT" in it } && triggers.any { "AFTER UPDATE" in it }, table)
        }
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
