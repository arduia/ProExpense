package com.arduia.expense.storage

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.migration.SchemaSeven
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

actual class DatabaseDriverFactory(
    private val context: Context,
    private val onUpdate: () -> Unit = {},
) {
    private val file = context.getDatabasePath(DATABASE_NAME)
    private val copies = DatabaseCopies(file)

    /** Opens the database at once, so an update has finished, or failed, when this returns. */
    actual fun createDriver(passphrase: ByteArray): SqlDriver {
        // sqlcipher-android (4.5.0+) ships the native lib but does not auto-load it.
        System.loadLibrary("sqlcipher")
        val version = versionOnDisk(passphrase)
        if (version in 1 until ProExpenseDatabase.Schema.version.toInt()) {
            onUpdate()
            copies.make(version)
        }
        val helper =
            SupportOpenHelperFactory(passphrase).create(
                SupportSQLiteOpenHelper.Configuration
                    .builder(context)
                    .name(DATABASE_NAME)
                    .callback(ProExpenseCallback())
                    .build(),
            )
        try {
            helper.writableDatabase
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            helper.close()
            throw e
        }
        copies.deleteOld()
        return AndroidSqliteDriver(helper)
    }

    actual fun deleteOldCopies() = copies.deleteAll()

    // Also writes what is still in the write-ahead log into the file, so that the copy is complete.
    private fun versionOnDisk(passphrase: ByteArray): Int {
        if (!file.exists()) return 0
        return SQLiteDatabase
            .openDatabase(file.path, passphrase, null, SQLiteDatabase.OPEN_READWRITE, null, null)
            .use { database ->
                database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
                database.version
            }
    }

    private companion object {
        const val DATABASE_NAME = "proexpense.db"
    }
}

/** Foreign keys are switched on only once the database is open: the upgrade sets tables aside and drops them. */
class ProExpenseCallback : AndroidSqliteDriver.Callback(ProExpenseDatabase.Schema, SchemaSeven) {
    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        db.setForeignKeyConstraintsEnabled(true)
    }
}
