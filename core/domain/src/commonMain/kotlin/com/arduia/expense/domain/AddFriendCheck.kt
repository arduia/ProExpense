package com.arduia.expense.domain

/** One person's part of one split: what "Which bills are this Mira's?" lists. */
data class BillShare(
    /** Null for a split that is not saved yet. */
    val shareId: String?,
    val title: String,
    val money: Money,
    val isOwedToYou: Boolean,
    val atEpochMillis: Long,
    /** False once it is paid, or when this person and the user owe each other nothing for it. */
    val isOpen: Boolean = true,
)

/** What has to be asked before somebody in a split is saved as a friend (REQ-SHC-3 R3, R4, R8–R10). */
sealed interface AddFriendStep {
    data object SaveNow : AddFriendStep

    /** The name is on [others] too, and nobody of that name is a friend. */
    data class AskBills(
        val others: List<BillShare>,
    ) : AddFriendStep

    data class AskSameFriend(
        val friend: Friend,
    ) : AddFriendStep

    data object AskName : AddFriendStep

    data class AlreadyOnBill(
        val friend: Friend,
    ) : AddFriendStep
}

object AddFriendCheck {
    fun check(
        name: String,
        shareId: String?,
        // The friends who are in the same split, by PersonKey.
        friendKeysOnBill: Set<String>,
        friends: List<Friend>,
        splits: List<SharedCost>,
    ): AddFriendStep {
        val key = PersonKey.of(name)
        val friend = friends.firstOrNull { it.key == key }
        val otherSplits = splits.filter { split -> split.participants.none { it.id.value == shareId } }
        val others = if (friend == null) billsNamed(name, otherSplits) else emptyList()
        return when {
            key.isEmpty() || UnnamedPerson.matches(name) -> AddFriendStep.AskName
            friend != null && key in friendKeysOnBill -> AddFriendStep.AlreadyOnBill(friend)
            friend != null -> AddFriendStep.AskSameFriend(friend)
            others.isNotEmpty() -> AddFriendStep.AskBills(others)
            else -> AddFriendStep.SaveNow
        }
    }

    /** Everybody called [name] in a split who is not a friend, newest split first; one person per split. */
    fun billsNamed(
        name: String,
        splits: List<SharedCost>,
    ): List<BillShare> {
        val key = PersonKey.of(name)
        if (key.isEmpty() || UnnamedPerson.matches(name)) return emptyList()
        return splits
            .sortedByDescending { it.recordedAtEpochMillis }
            .mapNotNull { split ->
                val people = split.participants.drop(1).filter { PersonKey.of(it.name) == key }
                people.takeIf { same -> same.none { it.isFriend } }?.firstOrNull()?.let(split::billShare)
            }
    }
}

/** What is between the user and [person]: their part, or the user's when that person paid. */
fun SharedCost.billShare(person: Participant): BillShare {
    val me = participants.first().id
    val isPayer = person.id == payerId
    val debtor = if (isPayer) me else person.id
    val isBetweenUs = isPayer || payerId == null || payerId == me
    val money = shares()[debtor]?.takeIf { isBetweenUs } ?: Money.zero(total.currency)
    return BillShare(
        shareId = person.id.value,
        title = title,
        money = money,
        isOwedToYou = !isPayer,
        atEpochMillis = recordedAtEpochMillis,
        isOpen = money.amount.valueInCents > 0 && !isArchived && debtor !in settledParticipantIds,
    )
}
