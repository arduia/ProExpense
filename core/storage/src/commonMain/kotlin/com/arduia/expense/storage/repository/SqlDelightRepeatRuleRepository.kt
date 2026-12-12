package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.RepeatRuleQueries
import com.arduia.expense.storage.mapping.toCode
import com.arduia.expense.storage.mapping.toDomain
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightRepeatRuleRepository(
    private val queries: RepeatRuleQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val nowEpochMillis: () -> Long = {
        kotlinx.datetime.Clock.System
            .now()
            .toEpochMilliseconds()
    },
) : RepeatRuleRepository {
    override fun observeActive(): Flow<List<RepeatRule>> =
        queries
            .selectActive()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.mapNotNull { runCatching { it.toDomain() }.getOrNull() } }

    override suspend fun getAll(): Result<List<RepeatRule>> =
        withContext(dispatcher) {
            catchingResult { queries.selectAll().executeAsList().map { it.toDomain() } }
        }

    override suspend fun getById(id: RepeatRuleId): Result<RepeatRule?> =
        withContext(dispatcher) {
            catchingResult { queries.selectById(id.value).executeAsOneOrNull()?.toDomain() }
        }

    override suspend fun getForRecord(recordId: RecordId): Result<RepeatRule?> =
        withContext(dispatcher) {
            catchingResult { queries.selectActiveForRecord(recordId.value).executeAsOneOrNull()?.toDomain() }
        }

    override suspend fun upsert(rule: RepeatRule): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.upsertRule(
                    id = rule.id.value,
                    source_record_id = rule.sourceRecordId?.value,
                    amount_cents = rule.money.amount.valueInCents,
                    currency_code = rule.money.currency.code,
                    category_id = rule.categoryId.value,
                    note = rule.note,
                    frequency = rule.frequency.toCode(),
                    anchor_day = rule.anchorDay.toLong(),
                    anchor_month = rule.anchorMonth?.toLong(),
                    next_due_epoch_day = rule.nextDueEpochDay,
                    is_active = if (rule.isActive) 1L else 0L,
                    updated_at = nowEpochMillis(),
                )
                Unit
            }
        }

    override suspend fun setNextDue(
        id: RepeatRuleId,
        nextDueEpochDay: Long,
    ): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.setNextDue(nextDueEpochDay, nowEpochMillis(), id.value)
                Unit
            }
        }

    override suspend fun stop(id: RepeatRuleId): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.stopRule(nowEpochMillis(), id.value)
                Unit
            }
        }

    override suspend fun stopForRecord(recordId: RecordId): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.stopForRecord(nowEpochMillis(), recordId.value)
                Unit
            }
        }
}
