package com.arduia.expense.storage

import android.content.Context
import android.database.MatrixCursor
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.AppMetaLocalStore
import com.arduia.expense.storage.repository.AppMetaSnapshot
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

// REQ-SYNC-3 R21, R35, C27, C49 — the update through Android's own database classes, without the encryption.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DatabaseUpdateOnAndroidTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file = context.getDatabasePath(NAME)
    private var driver: AndroidSqliteDriver? = null

    @After
    fun close() {
        driver?.close()
    }

    private fun old(change: SQLiteDatabase.() -> Unit) {
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            File("../core/storage/src/androidUnitTest/resources/schema-6.sql")
                .readText()
                .split(Regex(";\\s*\\n(?=CREATE )"))
                .forEach(db::execSQL)
            db.execSQL("INSERT INTO category(id, name) VALUES ('food', 'Food')")
            db.execSQL(
                "INSERT INTO finance_record(id, amount_cents, currency_code, category_id, type, recorded_at, " +
                    "updated_at, integrity_algo, integrity_hash) " +
                    "VALUES ('r1', 1200, 'USD', 'food', 0, 1767225600000, 5, 'x', 'x')",
            )
            db.change()
            db.version = 6
        }
    }

    private fun open(): ProExpenseDatabase =
        ProExpenseDatabase(
            AndroidSqliteDriver(ProExpenseDatabase.Schema, context, NAME, callback = ProExpenseCallback())
                .also { driver = it },
        )

    @Test
    fun theOldDatabaseIsUpdatedAndItsLinksAreGuarded() {
        old { }
        val database = open()
        assertEquals(
            listOf("r1"),
            database.recordQueries
                .selectAllRecords()
                .executeAsList()
                .map { it.id },
        )
        assertThrows(Exception::class.java) {
            driver!!.execute(null, "INSERT INTO record(id, category_id) VALUES ('r2', 'nowhere')", 0)
        }
    }

    @Test
    fun anUpdateThatFailsLeavesTheOldDatabaseAsItWas() {
        old { execSQL("CREATE TABLE loan (id TEXT)") }
        assertThrows(Exception::class.java) { open().recordQueries.selectAllRecords().executeAsList() }
        driver?.close()

        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            assertEquals(6, db.version)
            db.rawQuery("SELECT id, amount_cents FROM finance_record", null).use {
                it.moveToFirst()
                assertEquals("r1" to 1200, it.getString(0) to it.getInt(1))
            }
        }
    }

    // The app locks with these while the update runs, so a PIN that is overlooked would leave it open.
    @Test
    fun theSettingsOfAnOldDatabaseAreReadBeforeItsUpdate_andAreTheSameAfterIt() {
        old {
            execSQL(
                "INSERT INTO app_meta(id, home_currency_code, failed_attempt_count, lockout_until, " +
                    "biometric_enrolled, display_name, onboarding_completed, pin_hash, theme_mode, " +
                    "monthly_budget_cents) " +
                    "VALUES (1, 'THB', 3, 77, 1, 'Siti', 1, 'v2:hash', 'dark', 50000)",
            )
        }
        val before =
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery("SELECT * FROM app_meta WHERE id = 1", null).use { it.toSettings() }
            }
        assertEquals("v2:hash", before.pinHash)
        assertEquals(3L to 77L, before.failedAttemptCount to before.lockoutUntil)
        val after = runBlocking { AppMetaLocalStore(open().appMetaQueries).read() }
        assertEquals(before, after)
    }

    @Test
    fun columnsAnOldVersionDidNotHaveGetTheirDefaults() {
        val row = MatrixCursor(arrayOf("home_currency_code", "pin_hash")).apply { addRow(arrayOf("USD", "v2:hash")) }
        assertEquals(AppMetaSnapshot.DEFAULT.copy(pinHash = "v2:hash"), row.toSettings())
        assertEquals(AppMetaSnapshot.DEFAULT, MatrixCursor(arrayOf("pin_hash")).toSettings())
    }

    private companion object {
        const val NAME = "old.db"
    }
}
