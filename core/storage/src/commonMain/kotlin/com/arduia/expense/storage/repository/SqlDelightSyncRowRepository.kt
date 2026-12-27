package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.data.BASE_SEGMENT
import com.arduia.expense.data.Result
import com.arduia.expense.data.SegmentRows
import com.arduia.expense.data.SyncFile
import com.arduia.expense.data.SyncRowRepository
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.migration.exec
import com.arduia.expense.storage.migration.number
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SqlDelightSyncRowRepository(
    private val driver: SqlDriver,
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : SyncRowRepository {
    private val sync get() = database.syncQueries
    private val tables by lazy { SyncTables(driver).all }

    override suspend fun phoneId(): String = inBackground { ownId() }

    override suspend fun driveToken(): String? = inBackground { sync.selectClock().executeAsOne().drive_token }

    override suspend fun setDriveToken(token: String?) = inBackground { sync.setDriveToken(token).ignore() }

    override fun observeChanges(): Flow<Long> = sync.selectChangeToken().asFlow().mapToOne(dispatcher)

    override suspend fun files(): List<SyncFile> = inBackground { allFiles() }

    override suspend fun saveFile(file: SyncFile) = inBackground { store(file) }

    override suspend fun forgetFile(fileId: String) = inBackground { sync.forgetFile(fileId).ignore() }

    override suspend fun forgetFiles() =
        inBackground {
            database.transaction {
                sync.wipeFiles()
                sync.setDriveToken(null)
            }
        }

    override suspend fun merge(
        file: SyncFile,
        rows: List<String>,
    ): Result<Int> =
        withContext(dispatcher) {
            catchingResult {
                var changed = 0
                val touched =
                    database.transactionWithResult {
                        val writer = SyncRowWriter(driver, database, tables, ownId())
                        rows.forEach { line ->
                            val row = DriveRow.parse(line)
                            if (writer.write(row) && row.isEntry()) changed++
                        }
                        store(file)
                        writer.touched
                    }
                driver.notifyListeners(*touched.toTypedArray())
                changed
            }
        }

    override suspend fun settle() =
        inBackground {
            database.transaction {
                val me = ownId()
                tables.keys.forEach { table ->
                    val unowned = "changed_by = '' AND changed_at > 0"
                    driver
                        .rows("SELECT DISTINCT $SEGMENT FROM $table WHERE $unowned") { it.text(0) }
                        .forEach { sync.markSegmentUnsent(me, it) }
                    driver.exec(
                        "UPDATE sync_clock SET seen = max(seen, coalesce((SELECT max(changed_at) FROM $table), 0))",
                    )
                    // Not a change of the row, so its time stays and another phone's edit still wins.
                    driver.exec("UPDATE $table SET changed_by = ? WHERE $unowned", me)
                }
                People(database).joinSameNames()
            }
        }

    override suspend fun segmentsToSend(): List<String> =
        inBackground {
            val me = ownId()
            val sent = allFiles().filter { it.owner == me }.associate { it.segment to it.sentThrough }
            val newest = mutableMapOf<String, Long>()
            ownedTables(me).forEach { (table, owned) ->
                driver
                    .rows(
                        "SELECT $SEGMENT, max(CASE WHEN changed_by = '$me' THEN changed_at ELSE 0 END) " +
                            "FROM $table WHERE $owned GROUP BY 1",
                    ) { it.text(0) to it.number(1) }
                    .forEach { (segment, at) -> newest[segment] = maxOf(at, newest[segment] ?: 0L) }
            }
            val changed = newest.filter { (segment, at) -> at > (sent[segment] ?: -1L) }.keys
            (changed + sent.filterValues { it == 0L }.keys).sortedWith(newestFirst)
        }

    override suspend fun read(segment: String): SegmentRows =
        inBackground {
            database.transactionWithResult {
                val me = ownId()
                val sent = allFiles().firstOrNull { it.owner == me && it.segment == segment }?.sentThrough ?: 0L
                val known = tables.flatMap { (table, columns) -> readTable(table, columns, segment, me) }
                val unopened =
                    driver.rows("SELECT body FROM sync_unknown WHERE ${ownedBy(me)} AND $SEGMENT = '$segment' ORDER BY 1") {
                        DriveRow.parse(it.text(0))
                    }
                val own = known.filter { it.changedBy == me }
                SegmentRows(
                    rows = (known + unopened).map { it.render() },
                    through = own.maxOfOrNull { it.changedAt } ?: 1L,
                    changes = own.count { it.changedAt > sent && it.isEntry() },
                )
            }
        }

    override suspend fun takeOver(owner: String) =
        inBackground {
            database.transaction {
                sync.takeOverPhone(heir = ownId(), owner = owner)
                allFiles().filter { it.owner == owner }.forEach { sync.markSegmentUnsent(ownId(), it.segment) }
            }
        }

    private fun readTable(
        table: String,
        columns: List<SyncColumn>,
        segment: String,
        me: String,
    ): List<DriveRow> =
        driver.rows(
            "SELECT ${columns.joinToString { it.name }} FROM $table WHERE ${ownedBy(me)} AND $SEGMENT = '$segment' ORDER BY id",
        ) { cursor ->
            val values =
                columns.mapIndexed { index, column ->
                    column to if (column.isNumber) cursor.getLong(index) else cursor.getString(index)
                }
            val isDeleted = values.any { (column, value) -> column.name == "deleted_at" && value != null }
            val fields =
                values
                    // Of a deleted row only that it is gone is sent (R5).
                    .filter { (column, value) ->
                        value != null &&
                            value != column.default &&
                            column.name != "extra" &&
                            (!isDeleted || column.name in OF_DELETED || column.isRequired && column.parent != null)
                    }.associate { (column, value) -> column.name to jsonOf(value) }
            val extra = values.first { it.first.name == "extra" }.second as String?
            DriveRow(table, if (isDeleted) fields else DriveRow.parseFields(extra) + fields)
        }

    private fun ownedTables(me: String) = (tables.keys + "sync_unknown").map { it to ownedBy(me) }

    private fun ownedBy(me: String) =
        "changed_at > 0 AND changed_by IN (SELECT '$me' UNION ALL SELECT id FROM sync_phone " +
            "WHERE taken_over_by = '$me' AND deleted_at IS NULL)"

    private fun DriveRow.isEntry() = table in ENTRIES && changedAt > SEEDED && id != ME_ID

    private fun ownId() = sync.selectClock().executeAsOne().phone_id

    private fun allFiles(): List<SyncFile> =
        sync
            .selectFiles { id, owner, segment, part, checksum, sentThrough, isDamaged ->
                SyncFile(id, owner, segment, part.toInt(), checksum, sentThrough, isDamaged == 1L)
            }.executeAsList()

    private fun store(file: SyncFile) {
        sync.upsertFile(
            file.id,
            file.owner,
            file.segment,
            file.part.toLong(),
            file.checksum,
            file.sentThrough,
            if (file.isDamaged) 1L else 0L,
        )
    }

    private suspend fun <T> inBackground(block: () -> T): T = withContext(dispatcher) { block() }

    private fun Any?.ignore() = Unit

    private companion object {
        const val SEGMENT = "coalesce(sync_month, '$BASE_SEGMENT')"
        const val SEEDED = 1L
        val OF_DELETED = setOf("id", "changed_at", "changed_by", "deleted_at", "sync_month")

        /** What a person would call one entry; shares, budgets and the like belong to one of these. */
        val ENTRIES =
            setOf("record", "loan", "split", "settlement", "plan", "plan_item", "person", "category", "repeat_rule")
        val newestFirst = compareByDescending<String> { it == BASE_SEGMENT }.thenByDescending { it }
    }
}
