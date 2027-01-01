package com.arduia.expense.storage.repository

import com.arduia.expense.domain.LedgerItem
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.UnnamedPerson
import com.arduia.expense.storage.db.Friend_row
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.toDomain
import com.arduia.expense.storage.mapping.toSharedCost

/**
 * Everybody without a name used to become a friend, and every "Person 2" was the same one. Each becomes a person of
 * their own split again (REQ-SHC-3 R17). Repeatable, because another phone's older copy can bring them back; what it
 * writes is the same on every phone. Call it inside a transaction.
 */
internal fun ProExpenseDatabase.tidySplitPeople() {
    val unnamed =
        personQueries
            .selectAllFriends()
            .executeAsList()
            .filter { it.hasNothingButANumber() }
    if (unnamed.isEmpty()) return
    var books = Books(splits(), loans(), settlements(), PersonAlias.canonicalMap(answers()))
    unnamed.forEach { friend ->
        val ids = personQueries.selectIdsByKey(friend.name_key).executeAsList()
        val isAnswer = friend.name_key in books.aliases || friend.name_key in books.aliases.values
        if (isAnswer || personQueries.isInLoanOrPlan(ids).executeAsOne()) return@forEach
        // Worked out before anything is written: no amount may change, and then nothing is done at all.
        val tidied = books.without(friend.name_key)
        if (tidied == null || tidied.totals() != books.totals()) return@forEach
        separate(ids, friend, tidied)
        books = tidied
    }
}

private fun ProExpenseDatabase.separate(
    ids: List<String>,
    friend: Friend_row,
    tidied: Books,
) {
    tidied.newlyPaid.forEach { splitQueries.setSharePaid(1L, it) }
    tidied.splits
        .flatMap { it.participants.drop(1) }
        .filter { it.personId in ids }
        .forEach {
            val own = RowIds.personOfShare(it.id.value)
            personQueries.upsertPerson(own, it.name, friend.name_key)
            splitQueries.setSharePerson(own, it.id.value)
        }
    ids.forEach {
        personQueries.forgetFriend(it)
        personQueries.setMergedInto(null, it)
    }
    ids.forEach(personQueries::deleteUnusedPerson)
}

private fun Friend_row.hasNothingButANumber(): Boolean =
    UnnamedPerson.matches(name) && avatar_index == null && !has_photo && listOf(phone, email, note).all { it == null }

private data class Books(
    val splits: List<SharedCost>,
    val loans: List<Loan>,
    val settlements: List<Settlement>,
    val aliases: Map<String, String>,
    val newlyPaid: Set<String> = emptySet(),
) {
    private val ledger = PersonLedger.build(splits, loans, settlements, aliases)

    fun totals() =
        ledger
            .people()
            .map { it.currency }
            .distinct()
            .associateWith(ledger::totals)

    /** Null when a payment covers part of a share: nobody could say later which bill it was for. */
    fun without(key: String): Books? {
        val items = ledger.balancesFor(key).flatMap { it.items }
        if (items.any { it.isOpen && it.openAmount != it.money }) return null
        val owed = PersonLedger.build(splits, loans, emptyList(), aliases).balancesFor(key).flatMap { it.openItems }
        val stillOpen = items.filter { it.isOpen }.mapNotNullTo(mutableSetOf(), LedgerItem::shareId)
        val paid = owed.mapNotNullTo(mutableSetOf(), LedgerItem::shareId) - stillOpen
        return copy(splits = splits.map { it.without(key, paid) }, newlyPaid = paid)
    }
}

private fun SharedCost.without(
    key: String,
    paid: Set<String>,
): SharedCost =
    copy(
        participants = participants.map { if (PersonKey.of(it.name) == key) it.copy(isFriend = false) else it },
        settledParticipantIds =
            settledParticipantIds + participants.map { it.id }.filter { it.value in paid },
    )

private fun ProExpenseDatabase.splits(): List<SharedCost> =
    splitQueries
        .selectEverySplit()
        .executeAsList()
        .groupBy { it.id }
        .values
        .mapNotNull { runCatching { it.toSharedCost() }.getOrNull() }

private fun ProExpenseDatabase.loans(): List<Loan> =
    loanQueries.selectAllLoans().executeAsList().mapNotNull { runCatching { it.toDomain() }.getOrNull() }

private fun ProExpenseDatabase.settlements(): List<Settlement> =
    settlementQueries.selectAllSettlements().executeAsList().mapNotNull { runCatching { it.toDomain() }.getOrNull() }
