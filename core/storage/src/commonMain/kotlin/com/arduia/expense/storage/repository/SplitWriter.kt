package com.arduia.expense.storage.repository

import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.db.Split_row
import com.arduia.expense.storage.mapping.customShares
import com.arduia.expense.storage.mapping.toSharedCost

/** Writes a split with one row per person; the first participant is the user. Call it inside a transaction. */
internal fun ProExpenseDatabase.writeSplit(cost: SharedCost) {
    val splitId = cost.id.value
    val paid = PaidShares(splitQueries.selectSplitById(splitId).executeAsList(), cost)
    val people = People(this)
    val planId = cost.eventId?.value?.takeIf { it.isNotBlank() }
    planId?.let(planQueries::expectPlan)
    splitQueries.upsertSplit(
        id = splitId,
        plan_id = planId,
        title = cost.title,
        total_cents = cost.total.amount.valueInCents,
        currency_code = cost.total.currency.code,
        is_equal = if (cost.splitStrategy is SplitStrategy.EqualSplit) 1L else 0L,
        is_archived = if (cost.isArchived) 1L else 0L,
        record_as_transaction = if (cost.recordAsTransaction) 1L else 0L,
        recorded_at = cost.recordedAtEpochMillis,
    )
    val shares = cost.splitStrategy.customShares()
    val before = splitQueries.selectShares(splitId).executeAsList().associate { it.id to it.person_id }
    val knownIds = cost.participants.mapNotNullTo(mutableSetOf()) { it.id.value.takeIf(before::containsKey) }
    val ids = ShareIds(splitId, knownIds)
    val kept =
        cost.participants.mapIndexed { position, participant ->
            val current = participant.id.value
            val personId = if (position == 0) people.me() else people.inSplit(participant, before[current])
            val id = ids.of(current, personId)
            splitQueries.upsertShare(
                id = id,
                split_id = splitId,
                person_id = personId,
                position = position.toLong(),
                share_cents = shares[participant.id]?.amount?.valueInCents,
                is_payer = if (participant.id == cost.payerId) 1L else 0L,
                is_paid = if (participant.id in cost.settledParticipantIds) 1L else 0L,
                paid_cents = paid.of(participant.id),
            )
            id
        }
    (before.keys - kept.toSet()).forEach(splitQueries::deleteShare)
    before.values.forEach(personQueries::deleteUnusedPerson)
}

internal fun ProExpenseDatabase.removeSplit(splitId: String) {
    val people = splitQueries.selectShares(splitId).executeAsList().map { it.person_id }
    splitQueries.deleteSharesOfSplit(splitId)
    splitQueries.deleteSplit(splitId)
    people.forEach(personQueries::deleteUnusedPerson)
}

/** Keeps what somebody paid when their share is changed afterwards, so that only the rest is open (REQ-PRD-6 R12). */
private class PaidShares(
    stored: List<Split_row>,
    private val cost: SharedCost,
) {
    private val before = stored.takeIf { it.isNotEmpty() }?.toSharedCost()
    private val shares = cost.shares()

    fun of(id: ParticipantId): Long? {
        val paid = if (id in cost.settledParticipantIds) cost.paidCents[id] ?: paidBefore(id) else null
        return paid?.takeIf { it != shares[id]?.amount?.valueInCents }
    }

    private fun paidBefore(id: ParticipantId): Long? =
        before
            ?.takeIf { id in it.settledParticipantIds && it.total.currency == cost.total.currency }
            ?.let { old -> old.paidCents[id] ?: old.shares()[id]?.amount?.valueInCents }
}

/** A share keeps its ID when its person changes: another phone's edit then still meets the same row. */
private class ShareIds(
    private val splitId: String,
    private val stored: Set<String>,
) {
    private val taken = mutableSetOf<String>()

    fun of(
        current: String,
        personId: String,
    ): String {
        val id =
            if (current in stored && current !in taken) {
                current
            } else {
                generateSequence(0) { it + 1 }
                    .map { RowIds.splitShare(splitId, personId, it) }
                    .first { it !in taken && it !in stored }
            }
        taken += id
        return id
    }
}
