package com.arduia.expense.storage

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.CurrencySettingsRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.DuplicateCheckRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.LastBackupStore
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.LockoutRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.PersonalDataStore
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.RecentSearchRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.SecurityStateReader
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.data.SignOutMark
import com.arduia.expense.data.SplitPeopleRepository
import com.arduia.expense.data.StartOverMark
import com.arduia.expense.data.SyncAccountRepository
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncRowRepository
import com.arduia.expense.data.SyncStatusRepository
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.AppMetaBudgetRepository
import com.arduia.expense.storage.repository.AppMetaCalendarStartRepository
import com.arduia.expense.storage.repository.AppMetaCurrencySettingsRepository
import com.arduia.expense.storage.repository.AppMetaDefaultCategoryRepository
import com.arduia.expense.storage.repository.AppMetaLastBackupStore
import com.arduia.expense.storage.repository.AppMetaLocalStore
import com.arduia.expense.storage.repository.AppMetaLocaleRepository
import com.arduia.expense.storage.repository.AppMetaLockoutRepository
import com.arduia.expense.storage.repository.AppMetaProfileRepository
import com.arduia.expense.storage.repository.AppMetaSecurityStateReader
import com.arduia.expense.storage.repository.AppMetaSyncRepository
import com.arduia.expense.storage.repository.AppMetaTaxSettingsRepository
import com.arduia.expense.storage.repository.AppMetaThemeRepository
import com.arduia.expense.storage.repository.KeyValueConnectivityModeRepository
import com.arduia.expense.storage.repository.KeyValuePersonalData
import com.arduia.expense.storage.repository.KeyValueSignOutMark
import com.arduia.expense.storage.repository.KeyValueStartOverMark
import com.arduia.expense.storage.repository.KeyValueSyncStatusRepository
import com.arduia.expense.storage.repository.SqlDelightCategoryRepository
import com.arduia.expense.storage.repository.SqlDelightClearDataRepository
import com.arduia.expense.storage.repository.SqlDelightDuplicateCheckRepository
import com.arduia.expense.storage.repository.SqlDelightFinanceRecordRepository
import com.arduia.expense.storage.repository.SqlDelightFriendRepository
import com.arduia.expense.storage.repository.SqlDelightImportExportRepository
import com.arduia.expense.storage.repository.SqlDelightLoanRepository
import com.arduia.expense.storage.repository.SqlDelightPersonAliasRepository
import com.arduia.expense.storage.repository.SqlDelightPlanGroupRepository
import com.arduia.expense.storage.repository.SqlDelightPlanItemRepository
import com.arduia.expense.storage.repository.SqlDelightPlanRepository
import com.arduia.expense.storage.repository.SqlDelightRecentSearchRepository
import com.arduia.expense.storage.repository.SqlDelightRepeatRuleRepository
import com.arduia.expense.storage.repository.SqlDelightSettlementRepository
import com.arduia.expense.storage.repository.SqlDelightSharedCostRepository
import com.arduia.expense.storage.repository.SqlDelightSplitPeopleRepository
import com.arduia.expense.storage.repository.SqlDelightSyncDataRepository
import com.arduia.expense.storage.repository.SqlDelightSyncRowRepository
import com.arduia.expense.storage.repository.seedCategories
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Encapsulated storage composition: opens the encrypted database and exposes only `core:data`
 * contracts so SQLDelight/SQLCipher types never leak past `core:storage`. The app composition root
 * builds feature repositories on top of these. Portable across Android/iOS — platform-specific
 * pieces (driver, key manager, key-value store) are injected by [create]; each platform exposes its
 * own convenience overload (see `ProExpenseStorage.create(context)` in androidMain).
 */
class ProExpenseStorage internal constructor(
    val database: ProExpenseDatabase,
    val appMetaStore: AppMetaLocalStore,
    private val dispatcher: CoroutineDispatcher,
    val financeRecordRepository: FinanceRecordRepository,
    val categoryRepository: CategoryRepository,
    val planRepository: PlanRepository,
    val planItemRepository: PlanItemRepository,
    val planGroupRepository: PlanGroupRepository,
    val loanRepository: LoanRepository,
    val budgetRepository: BudgetRepository,
    val lockoutRepository: LockoutRepository,
    val securityStateReader: SecurityStateReader,
    val currencySettingsRepository: CurrencySettingsRepository,
    val sharedCostRepository: SharedCostRepository,
    val importExportRepository: ImportExportRepository,
    val clearDataRepository: ClearDataRepository,
    val profileRepository: ProfileRepository,
    val localeRepository: LocaleRepository,
    val defaultCategoryRepository: DefaultCategoryRepository,
    val taxSettingsRepository: TaxSettingsRepository,
    val themeRepository: ThemeRepository,
    val calendarStartRepository: CalendarStartRepository,
    val syncAccountRepository: SyncAccountRepository,
    val repeatRuleRepository: RepeatRuleRepository,
    val settlementRepository: SettlementRepository,
    val personAliasRepository: PersonAliasRepository,
    val syncDataRepository: SyncDataRepository,
    val syncRowRepository: SyncRowRepository,
    val duplicateCheckRepository: DuplicateCheckRepository,
    val syncStatusRepository: SyncStatusRepository,
    val friendRepository: FriendRepository,
    val splitPeopleRepository: SplitPeopleRepository,
    val connectivityModeRepository: ConnectivityModeRepository,
    val recentSearchRepository: RecentSearchRepository,
    val startOverMark: StartOverMark,
    val signOutMark: SignOutMark,
    val keyValueData: PersonalDataStore,
    val lastBackupStore: LastBackupStore,
) {
    /** Idempotently inserts the built-in categories (INSERT OR IGNORE) — safe to call every launch. */
    suspend fun seedDefaultCategories() =
        withContext(dispatcher) {
            database.transaction { database.seedCategories() }
        }

    companion object {
        /**
         * Portable core: platform pieces (driver, key manager, key-value cache) are injected so
         * this composition step has no Context/Keychain dependency of its own. Platforms add a
         * convenience overload building those pieces from their native primitives — see
         * `ProExpenseStorage.create(context)` (androidMain) / `ProExpenseStorage.create()` (iosMain).
         */
        fun create(
            driverFactory: DatabaseDriverFactory,
            keyManager: DatabaseKeyManager,
            keyValueStore: PlatformKeyValueStore,
            dispatcher: CoroutineDispatcher = Dispatchers.Default,
        ): ProExpenseStorage =
            create(
                driver = driverFactory.createDriver(keyManager.getOrCreateDatabaseKey()),
                keyValueStore = keyValueStore,
                deleteOldCopies = driverFactory::deleteOldCopies,
                dispatcher = dispatcher,
            )

        /** [dispatcher] runs everything that touches [driver]; [earlySettings] answers while that is not possible. */
        fun create(
            driver: SqlDriver,
            keyValueStore: PlatformKeyValueStore,
            deleteOldCopies: () -> Unit = {},
            earlySettings: EarlySettings? = null,
            dispatcher: CoroutineDispatcher = Dispatchers.Default,
        ): ProExpenseStorage {
            val database = ProExpenseDatabase(driver)
            val appMetaStore = AppMetaLocalStore(database, dispatcher, earlySettings)
            val financeRecordRepository =
                SqlDelightFinanceRecordRepository(database, dispatcher)
            val categoryRepository = SqlDelightCategoryRepository(database, dispatcher)
            val loanRepository =
                SqlDelightLoanRepository(
                    database = database,
                    financeRecordRepository = financeRecordRepository,
                    dispatcher = dispatcher,
                )
            val repeatRuleRepository = SqlDelightRepeatRuleRepository(database, dispatcher)
            val settlementRepository = SqlDelightSettlementRepository(database, dispatcher)
            val friendRepository = SqlDelightFriendRepository(database, dispatcher)
            val personAliasRepository = SqlDelightPersonAliasRepository(database, dispatcher)
            val sharedCostRepository =
                SqlDelightSharedCostRepository(
                    database = database,
                    financeRecordRepository = financeRecordRepository,
                    dispatcher = dispatcher,
                )
            val planRepo = SqlDelightPlanRepository(database, dispatcher)
            val planItemRepo =
                SqlDelightPlanItemRepository(database, dispatcher)
            val planGroupRepo = SqlDelightPlanGroupRepository(database, dispatcher)
            val profileRepository =
                AppMetaProfileRepository(
                    store = appMetaStore,
                    keyValueStore = keyValueStore,
                    pictures = database.profilePictureQueries,
                    dispatcher = dispatcher,
                )
            val syncStatusRepository = KeyValueSyncStatusRepository(keyValueStore)
            val connectivityModeRepository = KeyValueConnectivityModeRepository(keyValueStore)
            return ProExpenseStorage(
                database = database,
                appMetaStore = appMetaStore,
                dispatcher = dispatcher,
                financeRecordRepository = financeRecordRepository,
                categoryRepository = categoryRepository,
                planRepository = planRepo,
                planItemRepository = planItemRepo,
                planGroupRepository = planGroupRepo,
                loanRepository = loanRepository,
                budgetRepository = AppMetaBudgetRepository(appMetaStore),
                lockoutRepository = AppMetaLockoutRepository(appMetaStore),
                securityStateReader = AppMetaSecurityStateReader(appMetaStore),
                currencySettingsRepository = AppMetaCurrencySettingsRepository(appMetaStore),
                sharedCostRepository = sharedCostRepository,
                importExportRepository =
                    SqlDelightImportExportRepository(
                        database = database,
                        financeRecordRepository = financeRecordRepository,
                        loanRepository = loanRepository,
                        sharedCostRepository = sharedCostRepository,
                        repeatRuleRepository = repeatRuleRepository,
                        settlementRepository = settlementRepository,
                        personAliasRepository = personAliasRepository,
                        friendRepository = friendRepository,
                        planRepository = planRepo,
                        planItemRepository = planItemRepo,
                        planGroupRepository = planGroupRepo,
                        categoryRepository = categoryRepository,
                        settings = appMetaStore,
                        profile = profileRepository,
                        dispatcher = dispatcher,
                    ),
                clearDataRepository =
                    SqlDelightClearDataRepository(
                        database,
                        dispatcher,
                        appMetaStore,
                        deleteOldCopies = deleteOldCopies,
                    ),
                profileRepository = profileRepository,
                localeRepository = AppMetaLocaleRepository(appMetaStore, keyValueStore),
                defaultCategoryRepository = AppMetaDefaultCategoryRepository(appMetaStore),
                taxSettingsRepository = AppMetaTaxSettingsRepository(appMetaStore),
                themeRepository = AppMetaThemeRepository(appMetaStore),
                calendarStartRepository =
                    AppMetaCalendarStartRepository(appMetaStore, database.appMetaQueries, dispatcher),
                syncAccountRepository = AppMetaSyncRepository(appMetaStore),
                repeatRuleRepository = repeatRuleRepository,
                settlementRepository = settlementRepository,
                personAliasRepository = personAliasRepository,
                syncDataRepository =
                    SqlDelightSyncDataRepository(
                        database = database,
                        financeRecords = financeRecordRepository,
                        loans = loanRepository,
                        sharedCosts = sharedCostRepository,
                        settlements = settlementRepository,
                        aliases = personAliasRepository,
                        dispatcher = dispatcher,
                    ),
                syncRowRepository = SqlDelightSyncRowRepository(driver, database, dispatcher),
                duplicateCheckRepository = SqlDelightDuplicateCheckRepository(database, dispatcher),
                syncStatusRepository = syncStatusRepository,
                friendRepository = friendRepository,
                splitPeopleRepository = SqlDelightSplitPeopleRepository(database, dispatcher),
                connectivityModeRepository = connectivityModeRepository,
                recentSearchRepository = SqlDelightRecentSearchRepository(database.recentSearchQueries, dispatcher),
                startOverMark = KeyValueStartOverMark(keyValueStore),
                signOutMark = KeyValueSignOutMark(keyValueStore),
                keyValueData = KeyValuePersonalData(keyValueStore, syncStatusRepository, connectivityModeRepository),
                lastBackupStore = AppMetaLastBackupStore(appMetaStore),
            )
        }
    }
}
