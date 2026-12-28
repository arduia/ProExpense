package com.arduia.expense.storage.migration

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.KeptRows
import com.arduia.expense.storage.repository.takeInSettings

/** The database with everything an update has to do beside the `.sqm` files, the same on both platforms. */
internal object StorageSchema : SqlSchema<QueryResult.Value<Unit>> {
    private val schema = ProExpenseDatabase.Schema
    override val version = schema.version

    override fun create(driver: SqlDriver) = schema.create(driver)

    override fun migrate(
        driver: SqlDriver,
        oldVersion: Long,
        newVersion: Long,
        vararg callbacks: AfterVersion,
    ): QueryResult.Value<Unit> {
        schema.migrate(driver, oldVersion, newVersion, SchemaSeven, *callbacks).value
        KeptRows(driver).unpack()
        ProExpenseDatabase(driver).takeInSettings()
        return QueryResult.Unit
    }
}
