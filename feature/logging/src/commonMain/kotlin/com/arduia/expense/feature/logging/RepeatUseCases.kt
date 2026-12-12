package com.arduia.expense.feature.logging

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.DueItem
import com.arduia.expense.domain.DueItems
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.domain.RepeatSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Local calendar day of [epochMillis] as an epoch day. */
fun localEpochDay(
    epochMillis: Long,
    timeZone: TimeZone,
): Long =
    Instant
        .fromEpochMilliseconds(epochMillis)
        .toLocalDateTime(timeZone)
        .date
        .toEpochDays()
        .toLong()

/**
 * The time a logged due bill is dated: its due day at the current time of day, so a bill logged on
 * its date reads "now" and a late one keeps its own date (REQ-PRD-1 R4: Log uses the due date).
 */
fun dueDateTimeMillis(
    dueEpochDay: Long,
    nowEpochMillis: Long,
    timeZone: TimeZone,
): Long {
    val now = Instant.fromEpochMilliseconds(nowEpochMillis).toLocalDateTime(timeZone)
    val date = LocalDate.fromEpochDays(dueEpochDay.toInt())
    return LocalDateTime(date, now.time).toInstant(timeZone).toEpochMilliseconds()
}

/** Sets an expense's Repeats to Monthly or Yearly, or Off when [frequency] is null (R4). */
class SetRepeatUseCase(
    private val repository: RepeatRuleRepository,
    private val newId: () -> String,
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    suspend operator fun invoke(
        record: FinanceRecord,
        frequency: RepeatFrequency?,
    ): Result<RepeatRule?> {
        if (record.type != RecordType.EXPENSE) return Result.Error("Only expenses can repeat")
        val existing =
            when (val found = repository.getForRecord(record.id)) {
                is Result.Success -> found.data
                is Result.Error -> return found
            }
        if (frequency == null) {
            return existing?.let { rule -> repository.stop(rule.id).map { null } } ?: Result.Success(null)
        }
        if (existing?.frequency == frequency) return Result.Success(existing)
        val date =
            Instant
                .fromEpochMilliseconds(record.recordedAtEpochMillis)
                .toLocalDateTime(timeZone())
                .date
        val anchorMonth = if (frequency == RepeatFrequency.YEARLY) date.monthNumber else null
        val rule =
            RepeatRule(
                id = existing?.id ?: RepeatRuleId(newId()),
                sourceRecordId = record.id,
                money = record.money,
                categoryId = record.categoryId,
                note = record.note,
                frequency = frequency,
                anchorDay = date.dayOfMonth,
                anchorMonth = anchorMonth,
                nextDueEpochDay =
                    RepeatSchedule.nextAfter(frequency, date.dayOfMonth, anchorMonth, date.toEpochDays().toLong()),
            )
        return repository.upsert(rule).map { rule }
    }
}

/** The Home Due card's items: active rules due by today, oldest first (R5). */
class ObserveDueItemsUseCase(
    private val repository: RepeatRuleRepository,
    private val todayEpochDay: () -> Long,
) {
    operator fun invoke(): Flow<List<DueItem>> = repository.observeActive().map { DueItems.from(it, todayEpochDay()) }
}

/** Skip this time: moves the rule past [item]'s date and returns the date it had, for Undo (R4). */
class SkipDueUseCase(
    private val repository: RepeatRuleRepository,
) {
    suspend operator fun invoke(item: DueItem): Result<Long> {
        val rule = item.rule
        val next = RepeatSchedule.nextAfter(rule.frequency, rule.anchorDay, rule.anchorMonth, item.dueEpochDay)
        return repository.setNextDue(rule.id, next).map { item.dueEpochDay }
    }
}

/** Undo of Skip this time: puts the skipped date back (R4, 4 s window held by the UI). */
class UndoSkipUseCase(
    private val repository: RepeatRuleRepository,
) {
    suspend operator fun invoke(
        ruleId: RepeatRuleId,
        previousNextDueEpochDay: Long,
    ): Result<Unit> = repository.setNextDue(ruleId, previousNextDueEpochDay)
}

/**
 * After a due bill is saved: advances the rule from the logged due date, not from today, so a bill
 * two months late shows its next missed date (TD Q2). A second call for the same date does nothing.
 */
class MarkDueLoggedUseCase(
    private val repository: RepeatRuleRepository,
) {
    suspend operator fun invoke(
        ruleId: RepeatRuleId,
        dueEpochDay: Long,
    ): Result<Unit> {
        val rule =
            when (val found = repository.getById(ruleId)) {
                is Result.Success -> found.data ?: return Result.Success(Unit)
                is Result.Error -> return found
            }
        if (!rule.isActive || rule.nextDueEpochDay != dueEpochDay) return Result.Success(Unit)
        val next = RepeatSchedule.nextAfter(rule.frequency, rule.anchorDay, rule.anchorMonth, dueEpochDay)
        return repository.setNextDue(ruleId, next)
    }
}

class StopRepeatUseCase(
    private val repository: RepeatRuleRepository,
) {
    suspend operator fun invoke(ruleId: RepeatRuleId): Result<Unit> = repository.stop(ruleId)
}

/** Deletes an entry and stops any repeat set on it, so no bill is left without an entry (D9). */
class DeleteRecordUseCase(
    private val financeRecordRepository: FinanceRecordRepository,
    private val repeatRuleRepository: RepeatRuleRepository,
) {
    suspend operator fun invoke(recordId: RecordId): Result<Unit> =
        when (val deleted = financeRecordRepository.delete(recordId)) {
            is Result.Success -> repeatRuleRepository.stopForRecord(recordId)
            is Result.Error -> deleted
        }
}

private inline fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> =
    when (this) {
        is Result.Success -> Result.Success(transform(data))
        is Result.Error -> this
    }

/** [dueDateTimeMillis] in the phone's own time zone, for callers without kotlinx-datetime. */
fun dueDateTimeMillisInSystemZone(
    dueEpochDay: Long,
    nowEpochMillis: Long,
): Long = dueDateTimeMillis(dueEpochDay, nowEpochMillis, TimeZone.currentSystemDefault())
