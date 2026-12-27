package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.storage.db.ProExpenseDatabase

/** In-memory, unencrypted database for storage-layer tests — exercises real SQL + mappers. */
internal fun inMemoryDatabase(driver: JdbcSqliteDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)): ProExpenseDatabase {
    ProExpenseDatabase.Schema.create(driver)
    return ProExpenseDatabase(driver)
}

/** Takes a new database back to the tables of version 4, before an expense could carry a tax. */
internal fun JdbcSqliteDriver.dropTaxColumns() {
    listOf(
        "finance_record" to "tax_cents",
        "finance_record" to "tax_basis_points",
        "app_meta" to "tax_enabled",
        "app_meta" to "tax_basis_points",
        "app_meta" to "tax_category_ids",
    ).forEach { (table, column) -> execute(null, "ALTER TABLE $table DROP COLUMN $column", 0) }
}
