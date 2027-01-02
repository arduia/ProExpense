package com.arduia.expense.storage.di

import com.arduia.expense.storage.ProExpenseStorage
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * `core:data` contract bindings shared by every platform — all resolve off the single
 * `ProExpenseStorage` instance. Each platform provides its own module for constructing that
 * instance (driver/key-manager/key-value-store are platform-specific) and `includes` this one —
 * see `storageModule` in androidMain.
 */
val storageBindings =
    module {
        single { get<ProExpenseStorage>().financeRecordRepository }
        single { get<ProExpenseStorage>().categoryRepository }
        single { get<ProExpenseStorage>().planRepository }
        single { get<ProExpenseStorage>().planItemRepository }
        single { get<ProExpenseStorage>().planGroupRepository }
        single { get<ProExpenseStorage>().loanRepository }
        single { get<ProExpenseStorage>().budgetRepository }
        single { get<ProExpenseStorage>().lockoutRepository }
        single { get<ProExpenseStorage>().securityStateReader }
        single { get<ProExpenseStorage>().currencySettingsRepository }
        single { get<ProExpenseStorage>().sharedCostRepository }
        single { get<ProExpenseStorage>().importExportRepository }
        single { get<ProExpenseStorage>().clearDataRepository }
        single { get<ProExpenseStorage>().profileRepository }
        single { get<ProExpenseStorage>().localeRepository }
        single { get<ProExpenseStorage>().defaultCategoryRepository }
        single { get<ProExpenseStorage>().taxSettingsRepository }
        single { get<ProExpenseStorage>().themeRepository }
        single { get<ProExpenseStorage>().calendarStartRepository }
        single { get<ProExpenseStorage>().syncAccountRepository }
        single { get<ProExpenseStorage>().syncDataRepository }
        single { get<ProExpenseStorage>().syncRowRepository }
        single { get<ProExpenseStorage>().duplicateCheckRepository }
        single { get<ProExpenseStorage>().syncStatusRepository }
        single { get<ProExpenseStorage>().connectivityModeRepository }
        single { get<ProExpenseStorage>().repeatRuleRepository }
        single { get<ProExpenseStorage>().settlementRepository }
        single { get<ProExpenseStorage>().personAliasRepository }
        single { get<ProExpenseStorage>().friendRepository }
        single { get<ProExpenseStorage>().splitPeopleRepository }
        single { get<ProExpenseStorage>().recentSearchRepository }
        single { get<ProExpenseStorage>().startOverMark }
        single { get<ProExpenseStorage>().signOutMark }
        single { get<ProExpenseStorage>().lastBackupStore }
        single(named("key values")) { get<ProExpenseStorage>().keyValueData }
    }
