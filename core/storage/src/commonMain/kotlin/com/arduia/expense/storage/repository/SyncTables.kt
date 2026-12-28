package com.arduia.expense.storage.repository

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlin.io.encoding.Base64

internal class SyncColumn(
    val name: String,
    val isNumber: Boolean,
    val isBytes: Boolean,
    val isRequired: Boolean,
    /** What a row without this field means; it must be the same on every phone. */
    val default: Any?,
    val parent: String?,
)

/** The synced tables as the database describes them, so a table or column added later syncs without new code. */
internal class SyncTables(
    private val driver: SqlDriver,
) {
    val all: Map<String, List<SyncColumn>> by lazy {
        driver
            .rows(
                """
                SELECT name FROM sqlite_master WHERE type = 'table' AND name <> 'sync_unknown'
                AND EXISTS (SELECT 1 FROM pragma_table_info(sqlite_master.name) WHERE name = 'changed_at') ORDER BY name
                """,
            ) { it.text(0) }
            .associateWith(::columns)
    }

    @Suppress("MagicNumber")
    private fun columns(table: String): List<SyncColumn> {
        val parents =
            driver
                .rows("SELECT \"from\", \"table\" FROM pragma_foreign_key_list('$table')") { it.text(0) to it.text(1) }
                .toMap()
        return driver
            .rows("SELECT name, type, \"notnull\", dflt_value FROM pragma_table_info('$table')") {
                val type = it.text(1)
                val isNumber = type == "INTEGER"
                val default = it.getString(3)
                val isRequired = it.getLong(2) == 1L
                SyncColumn(
                    name = it.text(0),
                    isNumber = isNumber,
                    isBytes = type == "BLOB",
                    isRequired = isRequired,
                    default = if (isNumber) default?.toLong() else default?.trim('\''),
                    parent = parents[it.text(0)],
                )
            }
    }
}

/** The rows as they are stored; fields that hold their default are left out, `extra` is still one text. */
internal fun SqlDriver.syncRows(
    table: String,
    columns: List<SyncColumn>,
    where: String,
): List<DriveRow> =
    rows("SELECT ${columns.joinToString { it.name }} FROM $table WHERE $where ORDER BY id") { cursor ->
        val fields =
            columns
                .mapIndexed { index, column ->
                    column to
                        when {
                            column.isNumber -> cursor.getLong(index)
                            column.isBytes -> cursor.getBytes(index)?.let(Base64::encode)
                            else -> cursor.getString(index)
                        }
                }.filter { (column, value) -> value != null && value != column.default }
                .associate { (column, value) -> column.name to jsonOf(value) }
        DriveRow(table, fields)
    }
