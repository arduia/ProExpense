package com.arduia.expense.storage

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.arduia.expense.storage.migration.StorageSchema
import com.arduia.expense.storage.repository.AppMetaSnapshot
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

actual class DatabaseDriverFactory(
    private val context: Context,
) {
    private val file = context.getDatabasePath(DATABASE_NAME)
    private val copies = DatabaseCopies(file)

    /** Opens the database at once, so an update has finished, or failed, when this returns. */
    actual fun createDriver(passphrase: ByteArray): SqlDriver = createDriver(passphrase) {}

    /** [onUpdate] gets the settings as they are before an update, or null when they cannot be read. */
    fun createDriver(
        passphrase: ByteArray,
        onUpdate: (AppMetaSnapshot?) -> Unit,
    ): SqlDriver {
        // sqlcipher-android (4.5.0+) ships the native lib but does not auto-load it.
        System.loadLibrary("sqlcipher")
        val (version, settings) = onDisk(passphrase)
        if (version in 1 until StorageSchema.version.toInt()) {
            onUpdate(settings)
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
    private fun onDisk(passphrase: ByteArray): Pair<Int, AppMetaSnapshot?> {
        if (!file.exists()) return 0 to null
        return SQLiteDatabase
            .openDatabase(file.path, passphrase, null, SQLiteDatabase.OPEN_READWRITE, null, null)
            .use { database ->
                database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
                val settings =
                    try {
                        database.rawQuery("SELECT * FROM app_meta WHERE id = 1").use { it.toSettings() }
                    } catch (_: SQLiteException) {
                        null
                    }
                database.version to settings
            }
    }

    private companion object {
        const val DATABASE_NAME = "proexpense.db"
    }
}

/** Foreign keys are switched on only once the database is open: the upgrade sets tables aside and drops them. */
class ProExpenseCallback : AndroidSqliteDriver.Callback(StorageSchema) {
    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        db.setForeignKeyConstraintsEnabled(true)
    }
}

/** Reads the settings of an older app version, which may have fewer columns than this one. */
fun Cursor.toSettings(): AppMetaSnapshot {
    val none = AppMetaSnapshot.DEFAULT
    if (!moveToFirst()) return none

    fun <T> read(
        column: String,
        get: (Int) -> T,
    ): T? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let(get)

    fun text(column: String) = read(column, ::getString)

    fun number(column: String) = read(column, ::getLong)

    fun flag(column: String) = number(column) == 1L
    return AppMetaSnapshot(
        monthlyBudgetCents = number("monthly_budget_cents"),
        homeCurrencyCode = text("home_currency_code") ?: none.homeCurrencyCode,
        failedAttemptCount = number("failed_attempt_count") ?: none.failedAttemptCount,
        lockoutUntil = number("lockout_until"),
        securityAnswerHash = text("security_answer_hash"),
        securityQuestionId = text("security_question_id"),
        biometricEnrolled = flag("biometric_enrolled"),
        biometricWrappedKey = read("biometric_wrapped_key", ::getBlob),
        displayName = text("display_name") ?: none.displayName,
        onboardingCompleted = flag("onboarding_completed"),
        pinHash = text("pin_hash"),
        languageTag = text("language_tag") ?: none.languageTag,
        defaultCategoryId = text("default_category_id"),
        themeMode = text("theme_mode") ?: none.themeMode,
        stayUnlockedInBackground = flag("stay_unlocked_in_background"),
        syncConnected = flag("sync_connected"),
        syncAccountEmail = text("sync_account_email"),
        syncLastSyncedAt = number("sync_last_synced_at"),
        weekStartsOn = text("week_starts_on") ?: none.weekStartsOn,
        monthStartsOn = number("month_starts_on") ?: none.monthStartsOn,
        taxEnabled = flag("tax_enabled"),
        taxBasisPoints = number("tax_basis_points"),
        taxCategoryIds = text("tax_category_ids") ?: none.taxCategoryIds,
    )
}
