package com.arduia.expense.storage.repository

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.Result
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqlDelightClearDataRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    // The app passes its one store, so a settings write running at the same time is not lost.
    private val settings: AppMetaStore = AppMetaLocalStore(database, dispatcher),
    private val deleteOldCopies: () -> Unit = {},
) : ClearDataRepository {
    override suspend fun clearExpenses(): Result<Unit> =
        clear {
            clearRecords()
            recentSearchQueries.deleteAllSearches()
        }

    override suspend fun clearEvents(): Result<Unit> =
        clear {
            clearInsidePlans()
            planQueries.forgetPlans()
        }

    override suspend fun clearLoans(): Result<Unit> = clear { loanQueries.forgetLoans() }

    override suspend fun clearSharedCosts(): Result<Unit> =
        clear {
            splitQueries.wipeShares()
            splitQueries.forgetSplits()
            clearPayments()
        }

    override suspend fun clearAll(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction {
                    with(database) {
                        clearRecords()
                        clearInsidePlans()
                        loanQueries.wipeLoans()
                        splitQueries.wipeShares()
                        splitQueries.wipeSplits()
                        planQueries.wipePlans()
                        clearPayments()
                        personQueries.wipePhotos()
                        personQueries.wipePeople()
                        recentSearchQueries.deleteAllSearches()
                        profilePictureQueries.deletePicture()
                        leaveDrive()
                    }
                }
                settings.update {
                    it.copy(
                        weekStartsOn = AppMetaSnapshot.DEFAULT.weekStartsOn,
                        monthStartsOn = AppMetaSnapshot.DEFAULT.monthStartsOn,
                    )
                }
                // The start of the week and month on the other phones stays as it is.
                SharedSettings(database.settingQueries).forgetCalendar()
                deleteOldCopies()
            }
        }

    private suspend fun clear(rows: ProExpenseDatabase.() -> Unit): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction {
                    database.rows()
                    database.leaveDrive()
                }
            }
        }
}

private fun ProExpenseDatabase.clearRecords() {
    recordQueries.wipeAnswers()
    recordQueries.forgetItemRecords()
    recordQueries.wipeRecords()
    repeatRuleQueries.wipeRules()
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
