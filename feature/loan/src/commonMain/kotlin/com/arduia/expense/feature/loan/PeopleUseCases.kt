package com.arduia.expense.feature.loan

import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendLink
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonBalance
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.SettleCheck
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SimilarName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlin.random.Random

/** The ledger plus the name pairs still waiting for a "same person?" answer (REQ-PRD-1 R11, R19). */
data class PeopleData(
    val ledger: PersonLedger,
    val pendingPairs: List<Pair<String, String>>,
    val answeredPairKeys: Set<String> = emptySet(),
    val friends: List<Friend> = emptyList(),
    /** The accounts behind the friends, also those of ended connections. */
    val links: List<FriendLink> = emptyList(),
    val splits: List<SharedCost> = emptyList(),
) {
    fun link(friendId: String?): FriendLink? = links.firstOrNull { it.friendId == friendId }

    fun friend(personKey: String): Friend? = friends.firstOrNull { it.key == personKey }

    /** True while somebody of this name is a friend or has records. */
    fun knows(personKey: String?): Boolean {
        if (personKey == null) return false
        return friend(personKey) != null || ledger.balancesFor(personKey).isNotEmpty()
    }

    /** True once a saved name has reached both the friends and, for someone with records, the ledger. */
    fun shows(
        personKey: String,
        withRecords: Boolean,
    ): Boolean = friend(personKey) != null && (!withRecords || ledger.balancesFor(personKey).isNotEmpty())

    /** Someone a loan names who has no saved friend yet; people of a split get the add icon instead. */
    fun unsavedFriend(personKey: String): Friend? {
        val name = ledger.balancesFor(personKey).firstOrNull { it.isFriend }?.displayName
        if (name == null || friend(personKey) != null) return null
        // After a "same person" answer the shown spelling can belong to the other name.
        val isTheirs = PersonKey.of(name, personKey) == personKey
        return Friend(id = "", name = if (isTheirs) name else personKey, separateKey = personKey)
    }
}

/**
 * Emits only once splits, loans, settlements and answers have all loaded, so a screen never shows
 * "no people" for data that simply has not arrived yet (state matrix: loading before empty).
 */
class ObservePeopleUseCase(
    private val splits: Flow<List<SharedCost>>,
    private val loans: Flow<List<Loan>>,
    private val settlements: Flow<List<Settlement>>,
    private val aliases: Flow<List<PersonAlias>>,
    private val friends: Flow<List<Friend>>,
    private val links: Flow<List<FriendLink>> = flowOf(emptyList()),
) {
    operator fun invoke(): Flow<PeopleData> =
        combine(splits, loans, settlements, aliases, combine(friends, links, ::Pair)) { s, d, st, al, (fr, li) ->
            val ledger = PersonLedger.build(s, d, st, PersonAlias.canonicalMap(al))
            val keys =
                ledger
                    .people()
                    .filter { it.isFriend }
                    .map { it.personKey }
                    .distinct()
            val answered = al.map { PersonAlias.pairKey(it.keyA, it.keyB) }.toSet()
            val pairs = SimilarName.unansweredPairs(keys, answered).filterNot { (a, b) -> areDifferentPeople(a, b, li) }
            PeopleData(ledger, pairs, answered, fr, li, s)
        }

    /** Two accounts are two people, and a second friend of one name was added as somebody else (REQ-PRD-5 R25). */
    private fun areDifferentPeople(
        keyA: String,
        keyB: String,
        links: List<FriendLink>,
    ): Boolean {
        val accountA = links.firstOrNull { it.personKey == keyA }?.accountId
        val accountB = links.firstOrNull { it.personKey == keyB }?.accountId
        val isSameName = PersonKey.nameIn(keyA) == PersonKey.nameIn(keyB)
        return isSameName || (accountA != null && accountB != null && accountA != accountB)
    }
}

/** What the user and one friend have shared so far, in every currency. */
data class SharedSoFar(
    val splits: Int = 0,
    val loans: Int = 0,
    val openSplits: Int = 0,
    val openLoans: Int = 0,
    val lastSplitAtEpochMillis: Long? = null,
) {
    val isNothing: Boolean get() = splits + loans == 0
    val isSettled: Boolean get() = !isNothing && openSplits + openLoans == 0
}

fun PeopleData.sharedWith(personKey: String): SharedSoFar {
    val (splits, loans) =
        ledger.balancesFor(personKey).flatMap { it.items }.partition { it.source == LedgerSource.SPLIT }
    return SharedSoFar(
        splits = splits.size,
        loans = loans.size,
        openSplits = splits.count { it.isOpen },
        openLoans = loans.count { it.isOpen },
        lastSplitAtEpochMillis = splits.maxOfOrNull { it.atEpochMillis },
    )
}

data class PeopleRow(
    val balance: PersonBalance,
    val openSplits: Int,
    val openLoans: Int,
    val oldestOpenLoanAgeDays: Int?,
    val eventId: EventId?,
    val friend: Friend? = null,
) {
    val name: String get() = friend?.name ?: balance.displayName
    val isOpen: Boolean get() = openSplits + openLoans > 0

    /** Open both ways for the same amount. */
    val isEven: Boolean get() = isOpen && balance.net.amount.valueInCents == 0L
}

object PeopleModel {
    private const val DAY_MILLIS = 86_400_000L

    /**
     * Every friend (REQ-PRD-4 R1-R3): open balances by oldest item, one per open currency; then settled
     * friends and friends without splits or loans, once each, by name.
     */
    fun friends(
        ledger: PersonLedger,
        friends: List<Friend>,
        nowEpochMillis: Long,
        emptyCurrency: CurrencyCode,
    ): List<PeopleRow> {
        val friendOf = friends.associateBy { it.key }
        val balancesOf = ledger.people().filter { it.isFriend }.groupBy { it.personKey }
        val (open, settled) =
            balancesOf.values
                .flatMap { mine ->
                    mine.filter { it.openItems.isNotEmpty() }.ifEmpty { listOf(mine.maxBy(::latestItemAt)) }
                }.map { it.toRow(friendOf[it.personKey], nowEpochMillis) }
                .partition { it.isOpen }
        val withoutRecords =
            friends
                .filter { it.key !in balancesOf }
                .map { PersonBalance(it.key, it.name, emptyCurrency, emptyList()).toRow(it, nowEpochMillis) }
        val byName = compareBy<PeopleRow> { it.name.lowercase() }
        return open.sortedWith(
            compareBy<PeopleRow> {
                it.balance.openItems
                    .first()
                    .atEpochMillis
            }.then(byName),
        ) + settled.sortedWith(byName) + withoutRecords.sortedWith(byName)
    }

    /** R5: an even balance is owed both ways; a friend without records is under All only. */
    fun matching(
        rows: List<PeopleRow>,
        filter: FriendFilter,
    ): List<PeopleRow> =
        when (filter) {
            FriendFilter.ALL -> rows
            FriendFilter.OWES_YOU -> rows.filter { it.isOpen && (it.balance.isOwedToYou || it.isEven) }
            FriendFilter.YOU_OWE -> rows.filter { it.isOpen && (!it.balance.isOwedToYou || it.isEven) }
            FriendFilter.SETTLED -> rows.filter { !it.isOpen && it.balance.items.isNotEmpty() }
        }

    fun filterByName(
        rows: List<PeopleRow>,
        query: String,
    ): List<PeopleRow> {
        val q = query.trim().lowercase()
        return if (q.isEmpty()) rows else rows.filter { q in it.name.lowercase() }
    }

    private fun latestItemAt(balance: PersonBalance): Long = balance.items.maxOf { it.atEpochMillis }

    private fun PersonBalance.toRow(
        friend: Friend?,
        nowEpochMillis: Long,
    ): PeopleRow {
        val open = openItems
        val oldestLoan = open.firstOrNull { it.source == LedgerSource.LOAN }
        return PeopleRow(
            balance = this,
            openSplits = open.count { it.source == LedgerSource.SPLIT },
            openLoans = open.count { it.source == LedgerSource.LOAN },
            oldestOpenLoanAgeDays =
                oldestLoan?.let { ((nowEpochMillis - it.atEpochMillis) / DAY_MILLIS).toInt().coerceAtLeast(0) },
            eventId = open.lastOrNull { it.eventId != null }?.eventId,
            friend = friend,
        )
    }
}

sealed interface SettleOutcome {
    data object Recorded : SettleOutcome

    data class Invalid(
        val reason: SettleCheck,
    ) : SettleOutcome

    data object Failed : SettleOutcome
}

/** Records a payment with one person; refuses zero, over-limit and above the open total (R13). */
class RecordSettlementUseCase(
    private val repository: SettlementRepository,
    private val nowEpochMillis: () -> Long,
) {
    suspend operator fun invoke(
        balance: PersonBalance,
        rawAmount: String,
        atEpochMillis: Long = nowEpochMillis(),
        note: String? = null,
    ): SettleOutcome {
        if (atEpochMillis > nowEpochMillis()) return SettleOutcome.Invalid(SettleCheck.InFuture)
        val amount = Amount.parseOrNull(rawAmount)
        val cents = amount?.valueInCents ?: return SettleOutcome.Invalid(SettleCheck.NotPositive)
        val check = PersonLedger.checkSettle(balance, cents)
        if (check != SettleCheck.Ok) return SettleOutcome.Invalid(check)
        val settlement =
            Settlement(
                id = "${balance.personKey}-${nowEpochMillis()}-${Random.nextInt(0, ID_RANDOM_BOUND)}",
                personKey = balance.personKey,
                money = Money(Amount(cents), balance.currency),
                direction =
                    if (balance.isOwedToYou) SettlementDirection.THEY_PAID_ME else SettlementDirection.I_PAID_THEM,
                recordedAtEpochMillis = atEpochMillis,
                note = note?.ifBlank { null },
            )
        return if (repository.record(settlement) is Result.Success) SettleOutcome.Recorded else SettleOutcome.Failed
    }

    private companion object {
        const val ID_RANDOM_BOUND = 1_000_000
    }
}

class AnswerSamePersonUseCase(
    private val repository: PersonAliasRepository,
) {
    suspend operator fun invoke(
        keyA: String,
        keyB: String,
        same: Boolean,
    ): Boolean = repository.answer(PersonAlias(keyA, keyB, same)) is Result.Success
}

/** What a shared summary of one person's open items says (R16/R17); the platform formats the words. */
data class PersonSummaryContent(
    val personName: String,
    val net: Money,
    val isOwedToYou: Boolean,
    val lines: List<SummaryLine>,
)

data class SummaryLine(
    val title: String,
    val money: Money,
    val isOwedToYou: Boolean,
    val atEpochMillis: Long,
)

object PersonSummary {
    /** Open items only, oldest first, with the person's net — settled history is not shared. */
    fun of(balance: PersonBalance): PersonSummaryContent =
        PersonSummaryContent(
            personName = balance.displayName,
            net = balance.net,
            isOwedToYou = balance.isOwedToYou,
            lines =
                balance.openItems.map {
                    SummaryLine(
                        it.title,
                        it.openAmount,
                        it.direction == com.arduia.expense.domain.LoanDirection.OWED_TO_ME,
                        it.atEpochMillis,
                    )
                },
        )
}
