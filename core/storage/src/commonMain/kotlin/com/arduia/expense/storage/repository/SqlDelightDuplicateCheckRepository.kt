package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import com.arduia.expense.data.DuplicateCheckRepository
import com.arduia.expense.data.DuplicateEntry
import com.arduia.expense.data.DuplicatePair
import com.arduia.expense.data.RemovedDuplicate
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.toDomain
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class SqlDelightDuplicateCheckRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : DuplicateCheckRepository {
    private val records get() = database.recordQueries
    private val items get() = database.planQueries
    private val rules get() = database.repeatRuleQueries

    override fun observePairs(): Flow<List<DuplicatePair>> =
        records
            .selectLookalikes()
            .asFlow()
            .map { pairs() }
            .distinctUntilChanged()
            .flowOn(dispatcher)

    override suspend fun keepBoth(pair: DuplicatePair): Result<Unit> =
        inTransaction {
            val ids = listOf(pair.earlier, pair.later).map { it.record.id.value }.sorted()
            records.upsertAnswer(RowIds.duplicateAnswer(ids[0], ids[1]), ids[0], ids[1])
        }

    override suspend fun keepOne(pair: DuplicatePair): Result<RemovedDuplicate> =
        inTransaction {
            val current = checkNotNull(pairs().firstOrNull { it.id == pair.id }) { "Not a pair any more" }
            val kept = current.earlier.record
            val removed = current.later.record
            val toPlan = removed.link as? RecordLink.ToPlan
            val answer =
                RemovedDuplicate(
                    pair = current,
                    wasPaidFromFund = records.isPaidFromFund(removed.id.value).executeAsOne() == 1L,
                    planItemIds = items.selectItemsBoughtWith(removed.id.value).executeAsList(),
                    repeatRuleIds = rules.selectActiveIdsForRecord(removed.id.value).executeAsList(),
                    // Two repeats on one entry would add it twice every month.
                    hasMovedRepeat = rules.selectActiveIdsForRecord(kept.id.value).executeAsList().isEmpty(),
                    hasMovedPlan = toPlan != null && kept.link == RecordLink.None,
                )
            if (toPlan != null && answer.hasMovedPlan) {
                val planOnly = if (toPlan.personal) 0L else 1L
                val fromFund = if (answer.wasPaidFromFund) 1L else 0L
                records.joinPlan(toPlan.planId.value, planOnly, fromFund, kept.id.value)
            }
            // An item can only point at an expense of its own plan (REQ-PLN-5 R15).
            if (answer.hasMovedPlan || (toPlan != null && toPlan.planId == (kept.link as? RecordLink.ToPlan)?.planId)) {
                answer.planItemIds.forEach { items.moveItemLink(kept.id.value, it) }
            }
            if (answer.hasMovedRepeat) {
                answer.repeatRuleIds.forEach { rules.moveRule(kept.id.value, it, removed.id.value) }
            }
            records.deleteRecord(removed.id.value)
            items.releaseItemLinks(removed.id.value)
            rules.stopForRecord(removed.id.value)
            answer
        }

    override suspend fun undo(removed: RemovedDuplicate): Result<Unit> =
        inTransaction {
            val kept = removed.pair.earlier.record
            val back = removed.pair.later.record
            val toPlan = back.link as? RecordLink.ToPlan
            if (toPlan != null && removed.hasMovedPlan) records.leavePlan(kept.id.value, toPlan.planId.value)
            database.writeRecord(back)
            if (toPlan != null && removed.wasPaidFromFund) records.setPaidFromFund(back.id.value, toPlan.planId.value)
            removed.planItemIds.forEach { items.moveItemLink(back.id.value, it) }
            removed.repeatRuleIds.forEach {
                rules.moveRule(back.id.value, it, kept.id.value)
                rules.startRule(it)
            }
        }

    private fun pairs(): List<DuplicatePair> {
        val me =
            database.syncQueries
                .selectClock()
                .executeAsOne()
                .phone_id
        val timeZone = zone()
        return records.selectLookalikes().executeAsList().mapNotNull { row ->
            val earlier = recordOf(row.earlier_id) ?: return@mapNotNull null
            val later = recordOf(row.later_id) ?: return@mapNotNull null
            DuplicatePair(
                earlier = DuplicateEntry(earlier, row.earlier_phone.asName(), row.earlier_maker == me),
                later = DuplicateEntry(later, row.later_phone.asName(), row.later_maker == me),
            ).takeIf { earlier.dayIn(timeZone) == later.dayIn(timeZone) }
        }
    }

    /** The entry a bill or a loan made stands for that bill or loan, so it is never one of two (R17). */
    private fun recordOf(id: String): FinanceRecord? =
        records
            .selectRecordById(id)
            .executeAsOneOrNull()
            ?.let { row -> runCatching { row.toDomain() }.getOrNull() }
            ?.takeUnless { it.link is RecordLink.ToLoan || it.link is RecordLink.ToSharedCost }

    private fun String?.asName() = this?.takeIf { it.isNotBlank() }

    private fun FinanceRecord.dayIn(zone: TimeZone) =
        Instant
            .fromEpochMilliseconds(recordedAtEpochMillis)
            .toLocalDateTime(zone)
            .date

    private suspend fun <T : Any> inTransaction(block: () -> T): Result<T> =
        withContext(dispatcher) { catchingResult { database.transactionWithResult { block() } } }
}
