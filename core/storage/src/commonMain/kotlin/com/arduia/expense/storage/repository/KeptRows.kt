package com.arduia.expense.storage.repository

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.migration.exec
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text

/**
 * After an update: rows and fields of a newer app that were kept unread, and that this version has a table or a
 * column for, move there (REQ-SYNC-3 R32). Their change time stays, so nothing is sent again.
 */
internal class KeptRows(
    private val driver: SqlDriver,
) {
    private val tables = SyncTables(driver).all
    private val sync = ProExpenseDatabase(driver).syncQueries

    fun unpack() {
        val writer =
            SyncRowWriter(driver, ProExpenseDatabase(driver), tables, sync.selectClock().executeAsOne().phone_id)
        tables.forEach { (table, columns) ->
            val names = columns.mapTo(mutableSetOf()) { it.name }
            driver
                .syncRows(table, columns, "extra IS NOT NULL AND deleted_at IS NULL")
                .filter { row -> DriveRow.parseFields(row.text(EXTRA)).keys.any { it in names } }
                .forEach { row ->
                    // Set aside, so that writing it back is neither older nor an edit of the user.
                    driver.exec("UPDATE $table SET changed_at = $SET_ASIDE WHERE id = ?", row.id)
                    writer.write(row.unpacked())
                }
        }
        driver
            .rows("SELECT body FROM sync_unknown ORDER BY table_name, id") { DriveRow.parse(it.text(0)) }
            .filter { it.table in tables }
            .forEach { row ->
                writer.write(row)
                driver.exec("DELETE FROM sync_unknown WHERE table_name = ? AND id = ?", row.table, row.id)
            }
    }

    private fun DriveRow.unpacked() =
        DriveRow(
            table,
            DriveRow.parseFields(text(EXTRA)) + fields.filterKeys { it != EXTRA },
        )

    private companion object {
        const val EXTRA = "extra"
        const val SET_ASIDE = -3L
    }
}
