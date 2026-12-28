package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** The phone's side of Drive sync (REQ-SYNC-1): stamped export files and the per-record merge of a Drive copy. */
class SqlDelightSyncDataRepository(
    private val database: ProExpenseDatabase,
    private val financeRecords: FinanceRecordRepository,
    private val loans: LoanRepository,
    private val sharedCosts: SharedCostRepository,
    private val settlements: SettlementRepository,
    private val aliases: PersonAliasRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : SyncDataRepository {
    private val sync get() = database.syncQueries
    private val friendRepository = SqlDelightFriendRepository(database, dispatcher)

    private val planRepository = SqlDelightPlanRepository(database, dispatcher)
    private val planItemRepository = SqlDelightPlanItemRepository(database, dispatcher)
    private val planGroupRepository = SqlDelightPlanGroupRepository(database, dispatcher)

    private suspend fun FriendRepository.getAllNow() = unwrap(getAll())

    override suspend fun exportFiles(): Result<Map<String, String>> =
        withContext(dispatcher) { catchingResult { localTables().mapValues { it.value.render() } + deletionsFile() } }

    override fun observeChangeToken(): Flow<Long> =
        sync
            .selectChangeToken()
            .asFlow()
            .mapToOne(dispatcher)
            .map { it }

    override suspend fun mergeRemote(files: Map<String, String>): Result<MergeReport> =
        withContext(dispatcher) {
            catchingResult {
                val local = localTables()
                val remote =
                    SyncFiles.specs.associate {
                        it.name to SyncTable.parse(files[it.name].orEmpty(), it.idColumns)
                    }
                val outcome =
                    SyncMerger.merge(
                        local = local,
                        remote = remote,
                        localDeletions = localDeletions(),
                        remoteDeletions = SyncDeletion.parse(files[SyncFiles.DELETIONS]),
                    )
                outcome.applyRows.forEach { (file, rows) -> apply(file, remote.getValue(file).header, rows) }
                outcome.deleteLocal.forEach { delete(it) }
                outcome.adoptDeletions.forEach { adopt(it) }
                friendRepository.linkAll()
                planRepository.repair()
                MergeReport(received = outcome.received, toSend = outcome.toSend)
            }
        }

    private suspend fun localTables(): Map<String, SyncTable> {
        val stamps = Stamps(database)
        val expenses = unwrap(financeRecords.getAll())
        val text =
            mapOf(
                SyncFiles.EXPENSES to expensesToCsv(expenses, stamps.expenses),
                SyncFiles.LOANS to PeopleCsv.loansToCsv(unwrap(loans.getAll()), stamps.loans),
                SyncFiles.SHARED_COSTS to PeopleCsv.sharedCostsToCsv(unwrap(sharedCosts.getAll()), stamps.sharedCosts),
                SyncFiles.SETTLEMENTS to PeopleCsv.settlementsToCsv(unwrap(settlements.getAll()), stamps.settlements),
                SyncFiles.ALIASES to PeopleCsv.aliasesToCsv(unwrap(aliases.getAll()), stamps.aliases),
                SyncFiles.FRIENDS to FriendCsv.toCsv(friendRepository.getAllNow(), stamps.friends),
                SyncFiles.PLANS to PlanSyncCsv.toCsv(localPlanBundles(), stamps.plans),
            )
        return SyncFiles.specs.associate { it.name to SyncTable.parse(text.getValue(it.name), it.idColumns) }
    }

    private fun localDeletions(): List<SyncDeletion> =
        with(sync) {
            selectDeletedRecords().executeAsList().map { deletion(SyncFiles.KIND_EXPENSE, it.id, it.deleted_at) } +
                selectDeletedLoans().executeAsList().map { deletion(SyncFiles.KIND_LOAN, it.id, it.deleted_at) } +
                selectDeletedSplits().executeAsList().map {
                    deletion(SyncFiles.KIND_SHARED_COST, it.id, it.deleted_at)
                } +
                selectDeletedPersons().executeAsList().map { deletion(SyncFiles.KIND_FRIEND, it.id, it.deleted_at) } +
                selectDeletedPlans().executeAsList().map { deletion(SyncFiles.KIND_PLAN, it.id, it.deleted_at) } +
                selectDeletedSettlements().executeAsList().map {
                    deletion(SyncFiles.KIND_SETTLEMENT, it.id, it.deleted_at)
                }
        }

    private fun deletion(
        kind: String,
        id: String,
        at: Long?,
    ) = SyncDeletion(kind, id, at ?: 0L)

    private fun deletionsFile() = SyncFiles.DELETIONS to SyncDeletion.render(localDeletions())

    private suspend fun apply(
        file: String,
        header: String,
        rows: List<SyncRow>,
    ) {
        val text = (listOf(header) + rows.map { it.line }).joinToString("\n")
        val stamps = rows.associate { it.id to it.stamp }
        when (file) {
            SyncFiles.EXPENSES -> {
                val namesTax = namesTax(header)
                parseExpensesCsv(text).forEach { putExpense(it, stamps.getValue(it.id.value), namesTax) }
            }
            SyncFiles.LOANS -> PeopleCsv.parseLoans(text).forEach { putLoan(it, stamps.getValue(it.id.value)) }
            SyncFiles.SHARED_COSTS ->
                PeopleCsv.parseSharedCosts(text).items.forEach { putSharedCost(it, stamps.getValue(it.id.value)) }
            SyncFiles.SETTLEMENTS ->
                PeopleCsv.parseSettlements(text).forEach {
                    settlements.record(it)
                    sync.stampSettlement(version(stamps.getValue(it.id)), it.id)
                }
            SyncFiles.FRIENDS -> FriendCsv.parse(text).forEach { putFriend(it, stamps[it.id] ?: 0L) }
            SyncFiles.PLANS -> PlanSyncCsv.parse(text).forEach { putPlan(it, stamps[it.plan.id.value] ?: 0L) }
            SyncFiles.ALIASES ->
                PeopleCsv.parseAliases(text).forEach {
                    aliases.answer(it)
                }
        }
    }

    // Same rule as mergedDescription: a file without the tax columns, or an equal version without a tax, comes
    // from a phone that does not know the tax. Only a newer version can have removed it (REQ-LOG-2 R14).
    private suspend fun putExpense(
        remote: FinanceRecord,
        stamp: Long,
        namesTax: Boolean,
    ) {
        val sameVersion = sync.selectExpenseStamp(remote.id.value).executeAsOneOrNull() == version(stamp)
        val keepsLocal = remote.tax == null && (!namesTax || sameVersion)
        if (keepsLocal) financeRecords.upsertKeepingTax(remote) else financeRecords.upsert(remote)
        sync.stampRecord(version(stamp), remote.id.value)
    }

    private suspend fun localPlanBundles(): List<PlanBundle> =
        unwrap(planRepository.getAll()).map { plan ->
            PlanBundle(
                plan = plan,
                items = planItemRepository.observe(plan.id).first(),
                people = planGroupRepository.observePeople(plan.id).first(),
                fund = planGroupRepository.observeFund(plan.id).first(),
                payments = planGroupRepository.observeFundPayments(plan.id).first(),
                categories = unwrap(planRepository.getTripCategoryPlans(plan.id)),
                rates = unwrap(planRepository.getRates(plan.id)),
            )
        }

    // A bundle without the column says nothing about the text. In the same version an empty one is an older app's echo:
    // clearing the text here would restamp the plan.
    private fun mergedDescription(
        bundle: PlanBundle,
        local: String?,
        sameVersion: Boolean,
    ): String? {
        val remote = bundle.plan.description
        val keepsLocal = !bundle.hasDescription || (remote == null && sameVersion)
        return if (keepsLocal) local else remote
    }

    // The remote bundle replaces the local plan as a whole. Its name is made unique, as names are on one phone.
    private fun putPlan(
        bundle: PlanBundle,
        stamp: Long,
    ) {
        val q = database.planQueries
        val plan = bundle.plan
        val id = plan.id.value
        val at = version(stamp)
        database.transaction {
            val existing = q.selectPlanById(id).executeAsOneOrNull()
            val description = mergedDescription(bundle, existing?.description, sameVersion = existing?.changed_at == at)
            database.writePlan(
                plan.copy(name = uniquePlanName(plan), description = description),
                createdAt = plan.createdAtEpochMillis,
                closedAt = plan.closedAtEpochMillis,
            )
            q.deleteItemsOfPlan(id)
            bundle.items.forEach { database.writePlanItem(it) }
            database.writePlanPeople(plan.id, bundle.people)
            q.deleteFundOfPlan(id)
            bundle.fund.forEach { database.writeFundEntry(it) }
            bundle.payments.forEach { database.recordQueries.setPaidFromFund(it.recordId, id) }
            database.writePlanBudgets(plan.id, bundle.categories)
            bundle.rates?.let { rates ->
                q.deleteRatesOfPlan(id)
                rates.forEach { database.writePlanRate(it) }
            }
            with(sync) {
                stampPlan(at, id)
                stampPlanItems(at, id)
                stampPlanPeople(at, id)
                stampPlanFund(at, id)
                stampPlanBudgets(at, id)
                stampPlanRates(at, id)
            }
        }
    }

    private fun uniquePlanName(plan: Plan): String {
        val taken =
            database.planQueries
                .selectAllPlans()
                .executeAsList()
                .filter { it.id != plan.id.value }
                .map { it.name_key }
        val name = plan.name.trim()
        return generateSequence(2) { it + 1 }
            .map { "$name ($it)" }
            .let { sequenceOf(name) + it }
            .first { it.lowercase() !in taken }
    }

    private fun putFriend(
        row: FriendRow,
        stamp: Long,
    ) {
        database.transaction {
            database.personQueries.upsertFriend(
                id = row.id,
                name = row.name,
                name_key = PersonKey.of(row.name),
                avatar_index = row.avatarIndex?.takeIf { it in 0 until FRIEND_AVATAR_COUNT }?.toLong(),
                phone = row.phone,
                email = row.email,
                note = row.note,
            )
            sync.stampPerson(version(stamp), row.id)
        }
    }

    private fun putLoan(
        loan: Loan,
        stamp: Long,
    ) {
        database.transaction {
            database.writeLoan(loan)
            sync.stampLoan(version(stamp), loan.id.value)
        }
    }

    private fun putSharedCost(
        cost: SharedCost,
        stamp: Long,
    ) {
        database.transaction {
            database.writeSplit(cost)
            sync.stampSplit(version(stamp), cost.id.value)
            sync.stampShares(version(stamp), cost.id.value)
        }
    }

    // Rows from before change times existed carry 0, which here means "not stamped yet"; 1 loses to any real change.
    private fun version(stamp: Long): Long = maxOf(stamp, OLDEST)

    private suspend fun delete(deletion: SyncDeletion) {
        when (deletion.kind) {
            SyncFiles.KIND_EXPENSE -> {
                financeRecords.delete(RecordId(deletion.id))
                // Keep the time it was really deleted: stamping it with now would outrank an Undo made since.
                adopt(deletion)
            }
            SyncFiles.KIND_LOAN -> database.loanQueries.deleteLoan(deletion.id)
            SyncFiles.KIND_SHARED_COST -> database.splitQueries.deleteSplit(deletion.id)
            SyncFiles.KIND_FRIEND -> {
                database.personQueries.deletePhoto(deletion.id)
                database.personQueries.deletePerson(deletion.id)
            }
            SyncFiles.KIND_PLAN -> planRepository.delete(PlanId(deletion.id))
            SyncFiles.KIND_SETTLEMENT -> database.settlementQueries.deleteSettlement(deletion.id)
        }
    }

    // A deletion this phone never had a row for is remembered, so a stale copy cannot bring it back later.
    private fun adopt(deletion: SyncDeletion) {
        val id = deletion.id
        val at = version(deletion.deletedAt)
        database.transaction {
            People(database).me()
            when (deletion.kind) {
                SyncFiles.KIND_EXPENSE -> {
                    database.categoryQueries.expectCategory(ANY_CATEGORY)
                    database.recordQueries.expectRecord(id, ANY_CATEGORY)
                    sync.markRecordDeleted(at, id)
                }
                SyncFiles.KIND_LOAN -> {
                    database.recordQueries.expectLoan(id)
                    sync.markLoanDeleted(at, id)
                }
                SyncFiles.KIND_SHARED_COST -> {
                    database.recordQueries.expectSplit(id)
                    sync.markSplitDeleted(at, id)
                }
                SyncFiles.KIND_FRIEND -> {
                    database.personQueries.expectPerson(id)
                    sync.markPersonDeleted(at, id)
                }
                SyncFiles.KIND_PLAN -> {
                    database.planQueries.expectPlan(id)
                    sync.markPlanDeleted(at, id)
                }
                SyncFiles.KIND_SETTLEMENT -> {
                    database.recordQueries.expectSettlement(id)
                    sync.markSettlementDeleted(at, id)
                }
            }
        }
    }

    private fun <T> unwrap(result: Result<T>): T =
        when (result) {
            is Result.Success -> result.data
            is Result.Error -> throw IllegalStateException(result.message, result.cause)
        }

    private class Stamps(
        database: ProExpenseDatabase,
    ) {
        val expenses =
            database.recordQueries
                .selectAllRecords()
                .executeAsList()
                .associate { it.id to it.changed_at }
        val loans =
            database.loanQueries
                .selectAllLoans()
                .executeAsList()
                .associate { it.id to it.changed_at }
        val sharedCosts =
            database.splitQueries
                .selectEverySplit()
                .executeAsList()
                .associate { it.id to it.changed_at }
        val settlements =
            database.settlementQueries
                .selectAllSettlements()
                .executeAsList()
                .associate { it.id to it.changed_at }
        val friends =
            database.personQueries
                .selectAllFriends()
                .executeAsList()
                .associate { it.id to it.changed_at }
        val plans =
            database.syncQueries
                .selectPlanStamps()
                .executeAsList()
                .associate { it.id to (it.stamp ?: 0L) }
        val aliases = emptyMap<String, Long>()
    }

    private companion object {
        const val OLDEST = 1L
    }
}
