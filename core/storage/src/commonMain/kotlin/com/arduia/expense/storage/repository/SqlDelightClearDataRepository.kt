package com.arduia.expense.storage.repository

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.Result
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.RecordLinkTag
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqlDelightClearDataRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    // The app passes its one store, so a settings write running at the same time is not lost.
    private val settings: AppMetaStore = AppMetaLocalStore(database.appMetaQueries, dispatcher),
) : ClearDataRepository {
    override suspend fun clearExpenses(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.financeRecordQueries.deleteAllRecords()
                database.repeatRuleQueries.deleteAllRules()
                database.recentSearchQueries.deleteAllSearches()
                Unit
            }
        }

    override suspend fun clearEvents(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.clearPlanTables()
                database.financeRecordQueries.clearTagsByType(RecordLinkTag.PLAN)
                database.financeRecordQueries.clearTagsByType(RecordLinkTag.PLAN_ONLY)
                Unit
            }
        }

    override suspend fun clearLoans(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.debtQueries.deleteAllDebts()
                database.peopleTombstoneQueries.deleteAllPeopleTombstones()
                database.financeRecordQueries.clearTagsByType(RecordLinkTag.LOAN)
                Unit
            }
        }

    override suspend fun clearSharedCosts(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.sharedCostQueries.deleteAllSharedCosts()
                database.settlementQueries.deleteAllSettlements()
                database.personAliasQueries.deleteAllAliases()
                database.peopleTombstoneQueries.deleteAllPeopleTombstones()
                database.financeRecordQueries.clearTagsByType(RecordLinkTag.SHARED_COST)
                Unit
            }
        }

    override suspend fun clearAll(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.financeRecordQueries.deleteAllRecords()
                database.clearPlanTables()
                database.debtQueries.deleteAllDebts()
                database.sharedCostQueries.deleteAllSharedCosts()
                database.settlementQueries.deleteAllSettlements()
                database.personAliasQueries.deleteAllAliases()
                database.friendQueries.deleteAllFriends()
                database.peopleTombstoneQueries.deleteAllPeopleTombstones()
                database.repeatRuleQueries.deleteAllRules()
                database.recentSearchQueries.deleteAllSearches()
                database.profilePictureQueries.deletePicture()
                settings.update {
                    it.copy(
                        weekStartsOn = AppMetaSnapshot.DEFAULT.weekStartsOn,
                        monthStartsOn = AppMetaSnapshot.DEFAULT.monthStartsOn,
                    )
                }
                Unit
            }
        }
}

private fun ProExpenseDatabase.clearPlanTables() {
    planQueries.deleteAllPlans()
    planQueries.deleteAllPlanItems()
    planQueries.deleteAllPlanPeople()
    planQueries.deleteAllFundEntries()
    planQueries.deleteAllFundPayments()
    planQueries.deleteAllTripCategoryPlans()
    planQueries.deleteAllPlanRates()
}
