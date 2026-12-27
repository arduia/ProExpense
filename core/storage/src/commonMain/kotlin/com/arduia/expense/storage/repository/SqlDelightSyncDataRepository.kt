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
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.RecordId
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.toCode
import com.arduia.expense.storage.mapping.toIdArrayJson
import com.arduia.expense.storage.mapping.toParticipantsJson
import com.arduia.expense.storage.mapping.toStrategyJson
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

    private val planRepository = SqlDelightPlanRepository(database.planQueries, dispatcher)
    private val planItemRepository =
        SqlDelightPlanItemRepository(database.planQueries, database.financeRecordQueries, dispatcher)
    private val planGroupRepository = SqlDelightPlanGroupRepository(database.planQueries, dispatcher)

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
        val stamps = Stamps(sync)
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
        sync
            .selectExpenseTombstones()
            .executeAsList()
            .map { SyncDeletion(SyncFiles.KIND_EXPENSE, it.id, it.deleted_at) } +
            database.peopleTombstoneQueries
                .selectPeopleTombstones()
                .executeAsList()
                .map { SyncDeletion(it.kind, it.id, it.deleted_at) }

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
                    sync.setSettlementStamp(stamps.getValue(it.id), it.id)
                }
            SyncFiles.FRIENDS -> FriendCsv.parse(text).forEach { putFriend(it, stamps[it.id] ?: 0L) }
            SyncFiles.PLANS -> PlanSyncCsv.parse(text).forEach { putPlan(it, stamps[it.plan.id.value] ?: 0L) }
            SyncFiles.ALIASES ->
                PeopleCsv.parseAliases(text).forEach {
                    aliases.answer(it)
                    val stamp = stamps[PeopleCsv.aliasId(it.keyA, it.keyB)] ?: 0L
                    sync.setAliasStamp(stamp, it.keyA, it.keyB)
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
        val sameVersion = sync.selectExpenseStamp(remote.id.value).executeAsOneOrNull() == stamp
        val keepsLocal = remote.tax == null && (!namesTax || sameVersion)
        if (keepsLocal) financeRecords.upsertKeepingTax(remote) else financeRecords.upsert(remote)
        sync.setExpenseStamp(stamp, remote.id.value)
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

    // The remote bundle replaces the local plan as a whole; a name another local plan already uses is
    // made unique, because plan names are unique per phone.
    private fun putPlan(
        bundle: PlanBundle,
        stamp: Long,
    ) {
        val q = database.planQueries
        val plan = bundle.plan
        val id = plan.id.value
        val name = uniquePlanName(plan)
        q.transaction {
            val existing = q.selectPlanById(id).executeAsOneOrNull()
            val sameVersion = existing?.updated_at == stamp
            val description = mergedDescription(bundle, existing?.description, sameVersion)
            if (existing == null) {
                q.insertPlan(
                    id,
                    name,
                    name.lowercase(),
                    plan.type.code(),
                    plan.startDate,
                    plan.endDate,
                    plan.currency.code,
                    plan.limitCents,
                    plan.tripCurrency?.code,
                    plan.statusCode(),
                    if (plan.archived) 1L else 0L,
                    plan.createdAtEpochMillis,
                    plan.closedAtEpochMillis,
                    description,
                )
            } else {
                q.updatePlan(
                    name,
                    name.lowercase(),
                    plan.type.code(),
                    plan.startDate,
                    plan.endDate,
                    plan.currency.code,
                    plan.limitCents,
                    plan.tripCurrency?.code,
                    plan.statusCode(),
                    if (plan.archived) 1L else 0L,
                    plan.closedAtEpochMillis,
                    description,
                    id,
                )
            }
            q.deleteItemsOfPlan(id)
            bundle.items.forEach {
                q.insertPlanItem(
                    it.id,
                    id,
                    it.title,
                    if (it.priority ==
                        ItemPriority.NICE_TO_HAVE
                    ) {
                        1L
                    } else {
                        0L
                    },
                    it.expectedCents,
                    if (it.bought) 1L else 0L,
                    it.linkedRecordId,
                    it.position.toLong(),
                    it.categoryId,
                )
            }
            q.deletePeopleOfPlan(id)
            bundle.people.forEach { q.insertPlanPerson(id, it.personKey, if (it.holdsFund) 1L else 0L) }
            q.deleteFundOfPlan(id)
            bundle.fund.forEach {
                q.insertFundEntry(
                    it.id,
                    id,
                    it.personKey,
                    it.cents,
                    it.settlementId,
                    it.createdAtEpochMillis,
                )
            }
            q.deleteFundPaymentsOfPlan(id)
            bundle.payments.forEach { q.insertFundPayment(it.recordId, id, it.createdAtEpochMillis) }
            q.deleteTripCategoryPlansOfPlan(id)
            bundle.categories.forEach { (cat, cents) -> q.upsertTripCategoryPlan(id, cat, cents) }
            bundle.rates?.let { rates ->
                q.deleteRatesOfPlan(id)
                rates.forEach { q.upsertPlanRate(id, it.currency.code, it.rateMicros) }
            }
        }
        sync.setPlanStamp(stamp, id)
    }

    private fun Plan.statusCode(): Long = if (status == PlanStatus.CLOSED) 1L else 0L

    private fun uniquePlanName(plan: Plan): String {
        val q = database.planQueries
        var name = plan.name.trim()
        var n = 2
        while (q.selectAllPlans().executeAsList().any { it.id != plan.id.value && it.name_key == name.lowercase() }) {
            name = "${plan.name.trim()} ($n)"
            n++
        }
        return name
    }

    private fun putFriend(
        row: FriendRow,
        stamp: Long,
    ) {
        val q = database.friendQueries
        val key = PersonKey.of(row.name)
        val sameName = q.selectFriendByKey(key).executeAsOneOrNull()
        if (sameName != null && sameName.id != row.id) {
            val photo = q.selectPhoto(sameName.id).executeAsOneOrNull()
            q.deletePhoto(sameName.id)
            q.rekeyFriend(row.id, sameName.id)
            if (photo != null) q.upsertPhoto(row.id, photo)
        }
        val avatar = row.avatarIndex?.takeIf { it in 0 until FRIEND_AVATAR_COUNT }?.toLong()
        if (q.selectFriendById(row.id).executeAsOneOrNull() == null) {
            q.insertFriend(row.id, row.name, key, avatar, 0L, row.phone, row.email, row.note)
        } else {
            q.updateFriendFromSync(row.name, key, avatar, row.phone, row.email, row.note, row.id)
        }
        sync.setFriendStamp(stamp, row.id)
    }

    private fun putLoan(
        loan: com.arduia.expense.domain.Loan,
        stamp: Long,
    ) {
        database.debtQueries.insertDebt(
            id = loan.id.value,
            person_name = loan.personName,
            amount_cents = loan.money.amount.valueInCents,
            currency_code = loan.money.currency.code,
            direction = loan.direction.toCode(),
            due_epoch_millis = loan.dueEpochMillis,
            is_settled = if (loan.isSettled) 1L else 0L,
            note = loan.note,
            recorded_at = loan.recordedAtEpochMillis,
            record_as_transaction = if (loan.recordAsTransaction) 1L else 0L,
        )
        sync.setDebtStamp(stamp, loan.id.value)
    }

    private fun putSharedCost(
        cost: com.arduia.expense.domain.SharedCost,
        stamp: Long,
    ) {
        database.sharedCostQueries.insertSharedCost(
            id = cost.id.value,
            title = cost.title,
            total_cents = cost.total.amount.valueInCents,
            currency_code = cost.total.currency.code,
            recorded_at = cost.recordedAtEpochMillis,
            participants_json = cost.participants.toParticipantsJson(),
            custom_shares_json = cost.splitStrategy.toStrategyJson(),
            is_archived = if (cost.isArchived) 1L else 0L,
            record_as_transaction = if (cost.recordAsTransaction) 1L else 0L,
            payer_participant_id = cost.payerId?.value,
            settled_participant_ids_json = cost.settledParticipantIds.toIdArrayJson(),
            event_id = cost.eventId?.value,
        )
        sync.setSharedCostStamp(stamp, cost.id.value)
    }

    private suspend fun delete(deletion: SyncDeletion) {
        when (deletion.kind) {
            SyncFiles.KIND_EXPENSE -> {
                financeRecords.delete(RecordId(deletion.id))
                // Keep the time it was really deleted: stamping it with now would outrank an Undo made since.
                adopt(deletion)
            }
            SyncFiles.KIND_LOAN -> database.debtQueries.deleteDebt(deletion.id)
            SyncFiles.KIND_SHARED_COST -> database.sharedCostQueries.deleteSharedCost(deletion.id)
            SyncFiles.KIND_FRIEND -> database.friendQueries.deleteFriend(deletion.id)
            SyncFiles.KIND_PLAN -> planRepository.delete(PlanId(deletion.id))
            SyncFiles.KIND_SETTLEMENT -> database.settlementQueries.deleteSettlement(deletion.id)
        }
    }

    // A deletion this phone never had a row for is remembered, so a stale copy cannot bring it back later.
    private fun adopt(deletion: SyncDeletion) {
        when (deletion.kind) {
            SyncFiles.KIND_EXPENSE ->
                database.financeRecordTombstoneQueries.applyRemoteTombstone(deletion.id, NO_MONTH, deletion.deletedAt)
            SyncFiles.KIND_LOAN, SyncFiles.KIND_SHARED_COST, SyncFiles.KIND_FRIEND,
            SyncFiles.KIND_PLAN, SyncFiles.KIND_SETTLEMENT,
            ->
                database.peopleTombstoneQueries.upsertPeopleTombstone(deletion.kind, deletion.id, deletion.deletedAt)
        }
    }

    private fun <T> unwrap(result: Result<T>): T =
        when (result) {
            is Result.Success -> result.data
            is Result.Error -> throw IllegalStateException(result.message, result.cause)
        }

    private class Stamps(
        q: com.arduia.expense.storage.db.SyncQueries,
    ) {
        val expenses = q.selectExpenseStamps().executeAsList().associate { it.id to it.updated_at }
        val loans = q.selectDebtStamps().executeAsList().associate { it.id to it.updated_at }
        val sharedCosts = q.selectSharedCostStamps().executeAsList().associate { it.id to it.updated_at }
        val settlements = q.selectSettlementStamps().executeAsList().associate { it.id to it.updated_at }
        val friends = q.selectFriendStamps().executeAsList().associate { it.id to it.updated_at }
        val plans = q.selectPlanStamps().executeAsList().associate { it.id to it.updated_at }
        val aliases =
            q.selectAliasStamps().executeAsList().associate { PeopleCsv.aliasId(it.key_a, it.key_b) to it.updated_at }
    }

    private companion object {
        const val NO_MONTH = "0000-00"
    }
}
