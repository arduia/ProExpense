package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.Result
import com.arduia.expense.shared.platformDigestHex
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.db.SelectAmounts
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightClearDataRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    // The app passes its one store, so a settings write running at the same time is not lost.
    private val settings: AppMetaLocalStore = AppMetaLocalStore(database, dispatcher),
    private val deleteOldCopies: () -> Unit = {},
) : ClearDataRepository {
    override fun observeAmounts(): Flow<DataAmounts> =
        database.clearDataQueries
            .selectAmounts()
            .asFlow()
            .mapToOne(dispatcher)
            .map { it.toAmounts() }
            .distinctUntilChanged()

    /** Every entry moves the sync clock, also one that is received. The profile does not, and not every setting. */
    override fun observeVersion(): Flow<String> =
        combine(
            database.syncQueries
                .selectClock()
                .asFlow()
                .mapToOne(dispatcher),
            settings.observe(),
            database.profilePictureQueries
                .selectPicture()
                .asFlow()
                .mapToOneOrNull(dispatcher),
        ) { clock, settings, picture ->
            val profile = listOf(settings.displayName, picture?.avatar_index, picture?.jpeg?.contentHashCode())
            platformDigestHex("SHA-256", listOf(clock.last, clock.seen, settings.toBackup(), profile).toString())
        }.distinctUntilChanged()

    override suspend fun clear(
        kinds: Set<DataKind>,
        inCloudToo: Boolean,
    ): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction {
                    if (inCloudToo) {
                        kinds.forEach { database.deleteAll(it) }
                    } else {
                        kinds.forEach { database.clear(it) }
                        database.leaveDrive()
                    }
                }
            }
        }

    override suspend fun clearRecords(unchangedSince: Long?): Result<Boolean> =
        withContext(dispatcher) {
            catchingResult {
                var mayClear = false
                settings.updateWith(alongside = { if (mayClear) database.clearToNewPhone() }) { now ->
                    val last = database.syncQueries.selectChangeToken().executeAsOne()
                    mayClear = unchangedSince == null || unchangedSince == last
                    val isOwn = database.categoryQueries.isOwn(now.defaultCategoryId.orEmpty()).executeAsOne()
                    if (mayClear && isOwn) now.copy(defaultCategoryId = null) else now
                }
                mayClear
            }
        }

    override suspend fun clearAll(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                // First, because an error after the entries are gone could not be told apart from one before.
                deleteOldCopies()
                settings.reset(alongside = { database.clearEverything() })
            }
        }
}

private fun SelectAmounts.toAmounts() =
    DataAmounts(
        kinds =
            mapOf(
                DataKind.EXPENSES to expenses.toInt(),
                DataKind.REPEATING_BILLS to repeating_bills.toInt(),
                DataKind.PLANS to plans.toInt(),
                DataKind.LOANS to loans.toInt(),
                DataKind.SHARED_COSTS to (splits + paybacks + received).toInt(),
            ),
        trips = trips.toInt(),
        groups = groups.toInt(),
        paybacks = paybacks.toInt(),
        firstExpenseAt = first_expense_at,
        lastExpenseAt = last_expense_at,
        friends = friends.toInt(),
        categories = categories.toInt(),
    )

private fun ProExpenseDatabase.clear(kind: DataKind) {
    when (kind) {
        DataKind.EXPENSES -> clearExpenses()
        DataKind.REPEATING_BILLS -> repeatRuleQueries.wipeRules()
        DataKind.PLANS -> {
            clearInsidePlans()
            wipeSharing(SharedKinds.PLAN)
            planQueries.forgetPlans()
        }
        DataKind.LOANS -> loanQueries.forgetLoans()
        DataKind.SHARED_COSTS -> {
            splitQueries.wipeShares()
            splitQueries.forgetSplits()
            wipeSharing(SharedKinds.SPLIT)
            receivedCostQueries.wipeReceived()
            clearPayments()
            personQueries.wipeBillPeople()
        }
    }
}

private fun ProExpenseDatabase.wipeSharing(kind: Long) {
    sharedWithFriendsQueries.wipeMembersOfKind(kind)
    sharedWithFriendsQueries.wipeSharedOfKind(kind)
}

private fun ProExpenseDatabase.deleteSharing(kind: Long) {
    sharedWithFriendsQueries.deleteMembersOfKind(kind)
    sharedWithFriendsQueries.deleteSharedOfKind(kind)
}

private fun ProExpenseDatabase.clearExpenses() {
    recordQueries.wipeAnswers()
    recordQueries.forgetItemRecords()
    recordQueries.wipeRecords()
    recentSearchQueries.deleteAllSearches()
}

private fun ProExpenseDatabase.clearInsidePlans() {
    planQueries.wipePlanItems()
    planQueries.wipePlanPeople()
    planQueries.wipeFundEntries()
    planQueries.wipePlanBudgets()
    planQueries.wipePlanRates()
}

private fun ProExpenseDatabase.clearPayments() {
    planQueries.clearFundSettlements()
    settlementQueries.wipeSettlements()
    personQueries.wipeDistinct()
    personQueries.forgetAnswers()
}

/** The same entries as [clear], as deletions that sync sends on. */
private fun ProExpenseDatabase.deleteAll(kind: DataKind) {
    when (kind) {
        DataKind.EXPENSES -> {
            recordQueries.deleteAllAnswers()
            recordQueries.forgetItemRecords()
            recordQueries.deleteAllRecords()
            recentSearchQueries.deleteAllSearches()
        }
        DataKind.REPEATING_BILLS -> repeatRuleQueries.deleteAllRules()
        DataKind.PLANS -> deletePlans()
        DataKind.LOANS -> loanQueries.deleteAllLoans()
        DataKind.SHARED_COSTS -> {
            splitQueries.deleteAllShares()
            splitQueries.deleteAllSplits()
            deleteSharing(SharedKinds.SPLIT)
            receivedCostQueries.deleteAllReceived()
            planQueries.clearFundSettlements()
            settlementQueries.deleteAllSettlements()
            personQueries.deleteAllDistinct()
            personQueries.releaseAnswers()
            personQueries.deleteBillPeople()
        }
    }
}

private fun ProExpenseDatabase.deletePlans() {
    deleteSharing(SharedKinds.PLAN)
    planQueries.deleteAllPlanItems()
    planQueries.deleteAllPlanPeople()
    planQueries.deleteAllFundEntries()
    planQueries.deleteAllPlanBudgets()
    planQueries.deleteAllPlanRates()
    planQueries.deleteAllPlans()
}

/** Rows that point at others go before them. */
private fun ProExpenseDatabase.clearEntries() {
    clearExpenses()
    repeatRuleQueries.wipeRules()
    clearInsidePlans()
    loanQueries.wipeLoans()
    splitQueries.wipeShares()
    splitQueries.wipeSplits()
    sharedWithFriendsQueries.wipeMembers()
    sharedWithFriendsQueries.wipeShared()
    receivedCostQueries.wipeReceived()
    planQueries.wipePlans()
    clearPayments()
    personQueries.wipePhotos()
    friendAccountQueries.wipeLinks()
    personQueries.wipePeople()
    categoryQueries.wipeCategories()
}

/** The settings stay on the phone, but what is synced of them belongs to the profile in Drive. */
private fun ProExpenseDatabase.clearToNewPhone() {
    clearEntries()
    settingQueries.wipeSettings()
    leaveDrive()
    syncQueries.wipePhones()
    seedCategories()
}

private fun ProExpenseDatabase.clearEverything() {
    clearEntries()
    profilePictureQueries.deletePicture()
    accountQueries.wipeKeys()
    accountQueries.wipeAccount()
    settingQueries.wipeSettings()
    syncQueries.wipeFiles()
    syncQueries.wipeUnknown()
    syncQueries.wipePhones()
    syncQueries.newIdentity()
    seedCategories()
}

// Clearing is for this phone only. It goes on as a new phone, so what it wrote to Drive before is not
// rewritten without the cleared rows, and everything is read again if sync is turned on later.
private fun ProExpenseDatabase.leaveDrive() {
    val oldId = syncQueries.selectClock().executeAsOne().phone_id
    syncQueries.newIdentity()
    syncQueries.disownRows()
    syncQueries.wipeFiles()
    syncQueries.wipeUnknown()
    syncQueries.takeOver(oldId)
    syncQueries.takeOverEarlier(oldId)
    syncQueries.wipeOtherPhones()
}
