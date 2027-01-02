package com.arduia.expense.feature.loan

import com.arduia.expense.domain.LedgerItem
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.UnnamedPerson
import com.arduia.expense.domain.billShare

/** One open share of somebody who is only on that bill (REQ-SHC-3 R13, R14). */
data class FromSplitRow(
    val shareId: String,
    val name: String,
    val split: SharedCost,
    val money: Money,
    val isOwedToYou: Boolean,
    /** What is marked paid: the user's own share when this person paid the bill. */
    val paidShareId: String,
    /** Just added here: stays in place with the friend icon until the screen is left. */
    val isFriend: Boolean = false,
) {
    val splitId: String get() = split.id.value

    /** What the add icon asks about. */
    fun toRequest(opening: Int): AddFriendRequest =
        AddFriendRequest(
            opening = opening,
            name = name,
            bill = split.billShare(split.participants.first { it.id.value == shareId }),
            friendKeysOnBill = split.friendKeys(),
            otherKeysOnBill =
                split.participants
                    .drop(1)
                    .filter { it.id.value != shareId }
                    .map { PersonKey.of(it.name) }
                    .toSet(),
        )
}

/** One bill of the From splits page with its open shares. */
data class FromSplitBill(
    val split: SharedCost,
    val rows: List<FromSplitRow>,
)

fun SharedCost.friendKeys(): Set<String> =
    participants
        .drop(1)
        .filter { it.isFriend }
        .map { PersonKey.of(it.name) }
        .toSet()

object FromSplits {
    /** Newest bill first, people in the order of the bill. [justAdded] are shares whose person became a friend here. */
    fun rows(
        data: PeopleData,
        justAdded: Set<String> = emptySet(),
    ): List<FromSplitRow> {
        val itemOf =
            data.ledger
                .people()
                .filter { !it.isFriend }
                .flatMap { b -> b.openItems.map { b.personKey to it } }
                .toMap()
        val stillHere = newFriendsHere(data, justAdded)
        return data.splits
            .sortedWith(compareByDescending<SharedCost> { it.recordedAtEpochMillis }.thenBy { it.id.value })
            .flatMap { split ->
                split.participants.drop(1).mapNotNull { person ->
                    val item = itemOf[PersonLedger.billPersonKey(person.id.value)]
                    when {
                        item != null -> split.rowOf(person, item)
                        person.id.value in justAdded && PersonKey.of(person.name) in stillHere ->
                            split.addedRowOf(person)
                        else -> null
                    }
                }
            }
    }

    /**
     * Friends who have nothing but the bills they were just added from: they stay in the group until the screen is
     * left, so the list above leaves them out. Somebody who joined a friend already listed is in that row at once.
     */
    fun newFriendsHere(
        data: PeopleData,
        justAdded: Set<String>,
    ): Set<String> {
        if (justAdded.isEmpty()) return emptySet()
        val addedOn =
            data.splits
                .flatMap { split ->
                    split.participants.filter { it.isFriend && it.id.value in justAdded }.map { split to it }
                }.groupBy({ (_, person) -> PersonKey.of(person.name) }, { (split, _) -> split.id.value })
        return addedOn
            .filter { (key, splitIds) ->
                val items = data.ledger.balancesFor(key).flatMap { it.items }
                items.any { it.isOpen } && items.all { it.source == LedgerSource.SPLIT && it.sourceId in splitIds }
            }.keys
    }

    fun matching(
        rows: List<FromSplitRow>,
        filter: FriendFilter,
        query: String = "",
    ): List<FromSplitRow> {
        val q = query.trim().lowercase()
        return rows.filter { row ->
            val fits =
                when (filter) {
                    FriendFilter.ALL -> true
                    FriendFilter.OWES_YOU -> row.isOwedToYou
                    FriendFilter.YOU_OWE -> !row.isOwedToYou
                    FriendFilter.SETTLED -> false
                }
            fits && (q.isEmpty() || q in row.name.lowercase())
        }
    }

    /** The number of somebody without a name, else the first letter. */
    fun initialOf(name: String): String {
        val trimmed = name.trim()
        return if (UnnamedPerson.matches(trimmed)) trimmed.substringAfterLast(' ') else trimmed.take(1).uppercase()
    }

    fun byBill(rows: List<FromSplitRow>): List<FromSplitBill> =
        rows.groupBy { it.splitId }.values.map { FromSplitBill(it.first().split, it) }

    private fun SharedCost.rowOf(
        person: Participant,
        item: LedgerItem,
    ) = FromSplitRow(
        shareId = person.id.value,
        name = person.name.trim(),
        split = this,
        money = item.openAmount,
        isOwedToYou = item.direction == LoanDirection.OWED_TO_ME,
        paidShareId = item.shareId ?: person.id.value,
    )

    private fun SharedCost.addedRowOf(person: Participant): FromSplitRow? {
        val share = billShare(person)
        if (!share.isOpen) return null
        return FromSplitRow(
            shareId = person.id.value,
            name = person.name.trim(),
            split = this,
            money = share.money,
            isOwedToYou = share.isOwedToYou,
            paidShareId = if (share.isOwedToYou) person.id.value else participants.first().id.value,
            isFriend = true,
        )
    }
}
