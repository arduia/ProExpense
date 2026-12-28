package com.arduia.expense.storage.repository

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.data.BASE_SEGMENT
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.migration.exec
import com.arduia.expense.storage.migration.text
import kotlinx.serialization.json.JsonObject
import kotlin.io.encoding.Base64

/** Writes rows from Drive (REQ-SYNC-3 R3, R5, R15). Call it inside a transaction. */
internal class SyncRowWriter(
    private val driver: SqlDriver,
    private val database: ProExpenseDatabase,
    private val tables: Map<String, List<SyncColumn>>,
    private val phoneId: String,
) {
    val touched = mutableSetOf<String>()
    private val present = mutableSetOf<Pair<String, String>>()
    private val sync get() = database.syncQueries

    /** True when the row replaced what this phone had. */
    fun write(row: DriveRow): Boolean {
        require(row.changedAt > 0) { "A row that was never sent" }
        sync.raiseSeen(row.changedAt)
        val columns = tables[row.table]
        return if (columns == null) keepUnopened(row) else writeKnown(row, columns)
    }

    private fun keepUnopened(row: DriveRow): Boolean {
        sync.keepUnknown(row.table, row.id, row.changedAt, row.changedBy, row.text("sync_month"), row.render())
        return false
    }

    private fun writeKnown(
        row: DriveRow,
        columns: List<SyncColumn>,
    ): Boolean {
        val old = versionOf(row.table, row.id)
        if (old != null && !row.isNewerThan(old)) return false
        columns.forEach { column -> column.parent?.let { expect(it, row.text(column.name)) } }
        val known = columns.filter { it.name != "extra" }
        val values = known.map { it.valueIn(row) } + row.fieldsBeside(known)
        val names = known.map { it.name } + "extra"
        driver.exec(
            "INSERT INTO ${row.table}(${names.joinToString()}) VALUES (${names.joinToString { "?" }}) " +
                "ON CONFLICT(id) DO UPDATE SET " +
                names.filter { it != "id" }.joinToString { "$it = excluded.$it" },
            *values.toTypedArray(),
        )
        touched += row.table
        // The own file still holds what was deleted elsewhere (R5).
        if (row.isDeleted && old != null && old.changedBy == phoneId) {
            sync.markSegmentUnsent(phoneId, old.month ?: BASE_SEGMENT)
        }
        return true
    }

    private fun SyncColumn.valueIn(row: DriveRow): Any? {
        val sent: Any? =
            when {
                isNumber -> row.number(name)
                isBytes -> row.text(name)?.let(Base64::decode)
                else -> row.text(name)
            }
        val value = sent ?: default
        require(value != null || !isRequired) { "${row.table} without $name" }
        return value
    }

    private fun DriveRow.fieldsBeside(known: List<SyncColumn>): String? {
        val names = known.mapTo(mutableSetOf()) { it.name }
        return fields
            .filterKeys { it !in names && it != "extra" }
            .takeIf { it.isNotEmpty() }
            ?.let { JsonObject(it).toString() }
    }

    /** A row another one points at before it is here: hidden, never sent, replaced by any real version. */
    private fun expect(
        table: String,
        id: String?,
    ) {
        if (id == null || !present.add(table to id) || versionOf(table, id) != null) return
        if (table == "person" && id == ME_ID) {
            People(database).me()
            return
        }
        val required = tables.getValue(table).filter { it.parent != null && it.isRequired }
        val parents = required.map { anyRowOf(checkNotNull(it.parent)) }
        val names = listOf("id") + required.map { it.name } + "changed_at"
        driver.exec(
            "INSERT INTO $table(${names.joinToString()}) VALUES (${names.joinToString { "?" }})",
            id,
            *parents.toTypedArray(),
            PLACEHOLDER,
        )
        touched += table
    }

    private fun anyRowOf(table: String): String {
        if (table == "person") return People(database).me()
        val any =
            driver
                .executeQuery(
                    null,
                    "SELECT min(id) FROM $table",
                    { QueryResult.Value(if (it.next().value) it.getString(0) else null) },
                    0,
                ).value
        return any ?: ANY_ID.also { expect(table, it) }
    }

    private class Version(
        val changedAt: Long,
        val changedBy: String,
        val month: String?,
    )

    private fun DriveRow.isNewerThan(old: Version) =
        changedAt > old.changedAt ||
            (changedAt == old.changedAt && changedBy > old.changedBy)

    private fun versionOf(
        table: String,
        id: String,
    ): Version? =
        driver
            .executeQuery(
                identifier = null,
                sql = "SELECT changed_at, changed_by, sync_month FROM $table WHERE id = ?",
                mapper = {
                    val found = it.next().value
                    QueryResult.Value(if (found) Version(it.getLong(0) ?: 0, it.text(1), it.getString(2)) else null)
                },
                parameters = 1,
            ) { bindString(0, id) }
            .value

    private companion object {
        const val PLACEHOLDER = -1L
        const val ANY_ID = "food"
    }
}
