package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.migration.SchemaSeven
import com.arduia.expense.storage.migration.StorageSchema

/** In-memory, unencrypted database for storage-layer tests — exercises real SQL, mappers and foreign keys. */
internal fun inMemoryDatabase(driver: JdbcSqliteDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)): ProExpenseDatabase {
    ProExpenseDatabase.Schema.create(driver)
    driver.execute(null, "PRAGMA foreign_keys = ON", 0)
    return ProExpenseDatabase(driver)
}

/** A database as version [version] of the app left it, without its rows. `schema-6.sql` is version 6 as released. */
internal fun oldDatabase(version: Int): JdbcSqliteDriver {
    if (version > 6) return oldDatabase(6).also { ProExpenseDatabase.Schema.migrate(it, 6, version.toLong(), SchemaSeven).value }
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    val sql = checkNotNull(JdbcSqliteDriver::class.java.classLoader?.getResource("schema-6.sql")).readText()
    sql.split(Regex(";\\s*\\n(?=CREATE )")).forEach { driver.execute(null, it, 0) }
    val undo =
        mapOf(
            5 to
                listOf(
                    "ALTER TABLE finance_record DROP COLUMN tax_cents",
                    "ALTER TABLE finance_record DROP COLUMN tax_basis_points",
                    "ALTER TABLE app_meta DROP COLUMN tax_enabled",
                    "ALTER TABLE app_meta DROP COLUMN tax_basis_points",
                    "ALTER TABLE app_meta DROP COLUMN tax_category_ids",
                ),
            4 to
                listOf(
                    "ALTER TABLE app_meta DROP COLUMN week_starts_on",
                    "ALTER TABLE app_meta DROP COLUMN month_starts_on",
                ),
            3 to
                listOf(
                    "DROP TRIGGER plan_stamp_update",
                    "ALTER TABLE plan DROP COLUMN description",
                    "CREATE TRIGGER plan_stamp_update AFTER UPDATE OF name ON plan BEGIN SELECT 1; END",
                ),
            2 to listOf("DROP TABLE profile_picture"),
            1 to listOf("DROP TABLE recent_search"),
        )
    for (target in 5 downTo version) undo.getValue(target).forEach { driver.execute(null, it, 0) }
    return driver
}

/** What the app does at its first start after an update. */
internal fun JdbcSqliteDriver.update(from: Int): ProExpenseDatabase {
    StorageSchema.migrate(this, from.toLong(), StorageSchema.version).value
    execute(null, "PRAGMA foreign_keys = ON", 0)
    return ProExpenseDatabase(this)
}
