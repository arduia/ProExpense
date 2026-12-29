package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.arduia.expense.data.LastBackup
import com.arduia.expense.storage.EarlySettings
import com.arduia.expense.storage.db.AppMetaQueries
import com.arduia.expense.storage.db.App_meta
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Domain-friendly view of the single `app_meta` row.
 *
 * `home_currency_code` defaults to USD only as a placeholder before onboarding sets the real home
 * currency; budgets/amounts elsewhere are interpreted in this currency.
 */
data class AppMetaSnapshot(
    val monthlyBudgetCents: Long?,
    val homeCurrencyCode: String,
    val failedAttemptCount: Long,
    val lockoutUntil: Long?,
    val securityAnswerHash: String?,
    val securityQuestionId: String?,
    val biometricEnrolled: Boolean,
    val biometricWrappedKey: ByteArray?,
    val displayName: String,
    val onboardingCompleted: Boolean,
    val pinHash: String?,
    val languageTag: String,
    val defaultCategoryId: String?,
    val themeMode: String,
    // US-AUTH-4 default is "always re-lock on background" — this stays false unless the user
    // opts in via Settings, so existing installs keep today's behavior after the migration.
    val stayUnlockedInBackground: Boolean,
    // Google Drive sync (opt-in, off by default — see docs/user_stories/sync/). OAuth tokens are
    // never stored here; see EncryptedSyncTokenStore (feature:sync androidMain).
    val syncConnected: Boolean,
    val syncAccountEmail: String?,
    val syncLastSyncedAt: Long?,
    val weekStartsOn: String,
    val monthStartsOn: Long,
    // Tax on expenses (REQ-LOG-2), off until the user turns it on.
    val taxEnabled: Boolean = false,
    val taxBasisPoints: Long? = null,
    val taxCategoryIds: String = DEFAULT_TAX_CATEGORY_IDS,
    val lastBackup: LastBackup? = null,
) {
    companion object {
        const val DEFAULT_TAX_CATEGORY_IDS = "shopping"
        val DEFAULT =
            AppMetaSnapshot(
                monthlyBudgetCents = null,
                homeCurrencyCode = "USD",
                failedAttemptCount = 0,
                lockoutUntil = null,
                securityAnswerHash = null,
                securityQuestionId = null,
                biometricEnrolled = false,
                biometricWrappedKey = null,
                displayName = "",
                onboardingCompleted = false,
                pinHash = null,
                languageTag = "en",
                defaultCategoryId = null,
                themeMode = "system",
                stayUnlockedInBackground = false,
                syncConnected = false,
                syncAccountEmail = null,
                syncLastSyncedAt = null,
                weekStartsOn = "region",
                monthStartsOn = 1,
            )
    }
}

/**
 * Single owner of the `app_meta` row. The budget, lockout, and security-state repositories all back
 * onto this one row; routing every read-modify-write through one [Mutex] here prevents the lost-update
 * races that three independent writers on the same row would otherwise cause (design §3.2).
 */
class AppMetaLocalStore(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val early: EarlySettings? = null,
) : AppMetaStore {
    private val mutex = Mutex()
    private val queries get() = database.appMetaQueries

    override suspend fun read(): AppMetaSnapshot =
        early?.read() ?: withContext(dispatcher) {
            mutex.withLock { queries.snapshot() }
        }

    fun observe(): Flow<AppMetaSnapshot> =
        queries
            .selectMeta()
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toSnapshot() ?: AppMetaSnapshot.DEFAULT }

    /** Atomically read-modify-write the row; returns the persisted snapshot. */
    override suspend fun update(transform: (AppMetaSnapshot) -> AppMetaSnapshot): AppMetaSnapshot =
        early?.update(transform) ?: withContext(dispatcher) {
            mutex.withLock {
                queries.transactionWithResult { change(transform) }
            }
        }

    /** [update] and [alongside] commit together, or neither does. */
    suspend fun updateWith(
        alongside: () -> Unit,
        transform: (AppMetaSnapshot) -> AppMetaSnapshot,
    ) {
        withContext(dispatcher) {
            mutex.withLock {
                queries.transaction {
                    change(transform)
                    alongside()
                }
            }
        }
    }

    /** As on the first launch. Not an [update]: that would bring back the budget kept for the default currency. */
    suspend fun reset(alongside: () -> Unit) {
        withContext(dispatcher) {
            mutex.withLock {
                queries.transaction {
                    queries.write(AppMetaSnapshot.DEFAULT)
                    alongside()
                }
            }
        }
    }

    private fun change(transform: (AppMetaSnapshot) -> AppMetaSnapshot): AppMetaSnapshot {
        val old = queries.snapshot()
        val new = SharedSettings(database.settingQueries).changed(old, transform(old))
        queries.write(new)
        return new
    }
}

private const val SINGLETON_ROW_ID = 1L

internal fun AppMetaQueries.snapshot(): AppMetaSnapshot {
    val stored = selectMeta().executeAsOneOrNull()
    return stored?.toSnapshot() ?: AppMetaSnapshot.DEFAULT
}

internal fun App_meta.toSnapshot(): AppMetaSnapshot {
    val row = this
    return AppMetaSnapshot(
        monthlyBudgetCents = row.monthly_budget_cents,
        homeCurrencyCode = row.home_currency_code,
        failedAttemptCount = row.failed_attempt_count,
        lockoutUntil = row.lockout_until,
        securityAnswerHash = row.security_answer_hash,
        securityQuestionId = row.security_question_id,
        biometricEnrolled = row.biometric_enrolled != 0L,
        biometricWrappedKey = row.biometric_wrapped_key,
        displayName = row.display_name,
        onboardingCompleted = row.onboarding_completed != 0L,
        pinHash = row.pin_hash,
        languageTag = row.language_tag,
        defaultCategoryId = row.default_category_id,
        themeMode = row.theme_mode,
        stayUnlockedInBackground = row.stay_unlocked_in_background != 0L,
        syncConnected = row.sync_connected != 0L,
        syncAccountEmail = row.sync_account_email,
        syncLastSyncedAt = row.sync_last_synced_at,
        weekStartsOn = row.week_starts_on,
        monthStartsOn = row.month_starts_on,
        taxEnabled = row.tax_enabled != 0L,
        taxBasisPoints = row.tax_basis_points,
        taxCategoryIds = row.tax_category_ids,
        lastBackup =
            lastBackupOf(row.last_backup_at, row.last_backup_records, row.last_backup_place, row.last_backup_version),
    )
}

internal fun AppMetaQueries.write(snapshot: AppMetaSnapshot) {
    insertMeta(
        id = SINGLETON_ROW_ID,
        monthly_budget_cents = snapshot.monthlyBudgetCents,
        home_currency_code = snapshot.homeCurrencyCode,
        failed_attempt_count = snapshot.failedAttemptCount,
        lockout_until = snapshot.lockoutUntil,
        security_answer_hash = snapshot.securityAnswerHash,
        security_question_id = snapshot.securityQuestionId,
        biometric_enrolled = if (snapshot.biometricEnrolled) 1L else 0L,
        biometric_wrapped_key = snapshot.biometricWrappedKey,
        display_name = snapshot.displayName,
        onboarding_completed = if (snapshot.onboardingCompleted) 1L else 0L,
        pin_hash = snapshot.pinHash,
        language_tag = snapshot.languageTag,
        default_category_id = snapshot.defaultCategoryId,
        theme_mode = snapshot.themeMode,
        stay_unlocked_in_background = if (snapshot.stayUnlockedInBackground) 1L else 0L,
        sync_connected = if (snapshot.syncConnected) 1L else 0L,
        sync_account_email = snapshot.syncAccountEmail,
        sync_last_synced_at = snapshot.syncLastSyncedAt,
        week_starts_on = snapshot.weekStartsOn,
        month_starts_on = snapshot.monthStartsOn,
        tax_enabled = if (snapshot.taxEnabled) 1L else 0L,
        tax_basis_points = snapshot.taxBasisPoints,
        tax_category_ids = snapshot.taxCategoryIds,
        last_backup_at = snapshot.lastBackup?.savedAtEpochMillis,
        last_backup_records = snapshot.lastBackup?.records?.toLong(),
        last_backup_place = snapshot.lastBackup?.place?.toCode(),
        last_backup_version = snapshot.lastBackup?.version,
    )
}
