package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendRepository
import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.PersonKey

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.data.SyncDataRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** The phone's side of Drive sync (REQ-SYNC-1): stamped export files and the per-record merge of a Drive copy. */
class SqlDelightSyncDataRepository(
    private val database: ProExpenseDatabase,
    private val financeRecords: FinanceRecordRepository,
    private val debts: DebtRepository,
    private val sharedCosts: SharedCostRepository,
    private val settlements: SettlementRepository,
    private val aliases: PersonAliasRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : SyncDataRepository {
    private val sync get() = database.syncQueries
    private val friendRepository = SqlDelightFriendRepository(database, dispatcher)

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
                MergeReport(received = outcome.received, toSend = outcome.toSend)
            }
        }

    private suspend fun localTables(): Map<String, SyncTable> {
        val stamps = Stamps(sync)
        val expenses = unwrap(financeRecords.getAll())
        val text =
            mapOf(
                SyncFiles.EXPENSES to expensesToCsv(expenses, stamps.expenses),
                SyncFiles.DEBTS to PeopleCsv.debtsToCsv(unwrap(debts.getAll()), stamps.debts),
                SyncFiles.SHARED_COSTS to PeopleCsv.sharedCostsToCsv(unwrap(sharedCosts.getAll()), stamps.sharedCosts),
                SyncFiles.SETTLEMENTS to PeopleCsv.settlementsToCsv(unwrap(settlements.getAll()), stamps.settlements),
                SyncFiles.ALIASES to PeopleCsv.aliasesToCsv(unwrap(aliases.getAll()), stamps.aliases),
                SyncFiles.FRIENDS to FriendCsv.toCsv(friendRepository.getAllNow(), stamps.friends),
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
            SyncFiles.EXPENSES ->
                parseExpensesCsv(text).forEach {
                    financeRecords.upsert(it)
                    sync.setExpenseStamp(stamps.getValue(it.id.value), it.id.value)
                }
            SyncFiles.DEBTS -> PeopleCsv.parseDebts(text).forEach { putDebt(it, stamps.getValue(it.id.value)) }
            SyncFiles.SHARED_COSTS ->
                PeopleCsv.parseSharedCosts(text).items.forEach { putSharedCost(it, stamps.getValue(it.id.value)) }
            SyncFiles.SETTLEMENTS ->
                PeopleCsv.parseSettlements(text).forEach {
                    settlements.record(it)
                    sync.setSettlementStamp(stamps.getValue(it.id), it.id)
                }
            SyncFiles.FRIENDS -> FriendCsv.parse(text).forEach { putFriend(it, stamps[it.id] ?: 0L) }
            SyncFiles.ALIASES ->
                PeopleCsv.parseAliases(text).forEach {
                    aliases.answer(it)
                    val stamp = stamps[PeopleCsv.aliasId(it.keyA, it.keyB)] ?: 0L
                    sync.setAliasStamp(stamp, it.keyA, it.keyB)
                }
        }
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

    private fun putDebt(
        debt: com.arduia.expense.domain.Debt,
        stamp: Long,
    ) {
        database.debtQueries.insertDebt(
            id = debt.id.value,
            person_name = debt.personName,
            amount_cents = debt.money.amount.valueInCents,
            currency_code = debt.money.currency.code,
            direction = debt.direction.toCode(),
            due_epoch_millis = debt.dueEpochMillis,
            is_settled = if (debt.isSettled) 1L else 0L,
            note = debt.note,
            recorded_at = debt.recordedAtEpochMillis,
            record_as_transaction = if (debt.recordAsTransaction) 1L else 0L,
        )
        sync.setDebtStamp(stamp, debt.id.value)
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
            SyncFiles.KIND_EXPENSE -> financeRecords.delete(RecordId(deletion.id))
            SyncFiles.KIND_DEBT -> database.debtQueries.deleteDebt(deletion.id)
            SyncFiles.KIND_SHARED_COST -> database.sharedCostQueries.deleteSharedCost(deletion.id)
            SyncFiles.KIND_FRIEND -> database.friendQueries.deleteFriend(deletion.id)
        }
    }

    // A deletion this phone never had a row for is remembered, so a stale copy cannot bring it back later.
    private fun adopt(deletion: SyncDeletion) {
        when (deletion.kind) {
            SyncFiles.KIND_EXPENSE ->
                database.financeRecordTombstoneQueries.applyRemoteTombstone(deletion.id, NO_MONTH, deletion.deletedAt)
            SyncFiles.KIND_DEBT, SyncFiles.KIND_SHARED_COST, SyncFiles.KIND_FRIEND ->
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
        val debts = q.selectDebtStamps().executeAsList().associate { it.id to it.updated_at }
        val sharedCosts = q.selectSharedCostStamps().executeAsList().associate { it.id to it.updated_at }
        val settlements = q.selectSettlementStamps().executeAsList().associate { it.id to it.updated_at }
        val friends = q.selectFriendStamps().executeAsList().associate { it.id to it.updated_at }
        val aliases =
            q.selectAliasStamps().executeAsList().associate { PeopleCsv.aliasId(it.key_a, it.key_b) to it.updated_at }
    }

    private companion object {
        const val NO_MONTH = "0000-00"
    }
}
