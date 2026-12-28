package com.arduia.expense.storage.migration

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver

internal fun SqlDriver.exec(
    sql: String,
    vararg values: Any?,
) {
    execute(null, sql.trimIndent(), values.size) {
        values.forEachIndexed { index, value ->
            when (value) {
                is Long? -> bindLong(index, value)
                is String -> bindString(index, value)
                is ByteArray -> bindBytes(index, value)
                else -> error("Unsupported value")
            }
        }
    }.value
}

internal fun <T> SqlDriver.rows(
    sql: String,
    read: (SqlCursor) -> T,
): List<T> =
    executeQuery(
        identifier = null,
        sql = sql.trimIndent(),
        mapper = { cursor ->
            QueryResult.Value(
                buildList {
                    while (cursor.next().value) add(read(cursor))
                },
            )
        },
        parameters = 0,
    ).value

internal fun SqlCursor.text(index: Int): String = checkNotNull(getString(index))

internal fun SqlCursor.number(index: Int): Long = checkNotNull(getLong(index))
