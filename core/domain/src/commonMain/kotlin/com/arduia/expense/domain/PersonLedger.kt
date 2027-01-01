package com.arduia.expense.domain

enum class LedgerSource { SPLIT, LOAN }

data class LedgerItem(
    val source: LedgerSource,
    val sourceId: String,
    val title: String,
    val direction: LoanDirection,
    val money: Money,
    val openAmount: Money,
    val atEpochMillis: Long,
    val eventId: EventId?,
    val dueAtEpochMillis: Long? = null,
    /** The share that is paid when this item is: the debtor's, so the user's own when somebody else paid the bill. */
    val shareId: String? = null,
) {
    val isOpen: Boolean get() = openAmount.amount.valueInCents > 0
}

data class PersonBalance(
    val personKey: String,
    val displayName: String,
    val currency: CurrencyCode,
    val items: List<LedgerItem>,
    /** False for somebody who is only on one split; [personKey] is then that share's, not a name (REQ-SHC-3 R7). */
    val isFriend: Boolean = true,
) {
    val openItems: List<LedgerItem> get() = items.filter { it.isOpen }.sortedBy { it.atEpochMillis }
    val settledItems: List<LedgerItem> get() = items.filter { !it.isOpen }.sortedByDescending { it.atEpochMillis }

    /** Positive amount; [isOwedToYou] says which way it points. */
    val net: Money
    val isOwedToYou: Boolean
    val owedToYou: Money
    val youOwe: Money

    init {
        val toMe = items.filter { it.direction == LoanDirection.OWED_TO_ME }.sumOf { it.openAmount.amount.valueInCents }
        val fromMe = items.filter { it.direction == LoanDirection.I_OWE }.sumOf { it.openAmount.amount.valueInCents }
        owedToYou = Money(Amount(toMe), currency)
        youOwe = Money(Amount(fromMe), currency)
        isOwedToYou = toMe >= fromMe
        net = Money(Amount(kotlin.math.abs(toMe - fromMe)), currency)
    }
}

data class LedgerTotals(
    val owedToYou: Money,
    val youOwe: Money,
)

sealed interface SettleCheck {
    data object Ok : SettleCheck

    data object NotPositive : SettleCheck

    data object TooMuch : SettleCheck

    data object InFuture : SettleCheck
}

private class Raw(
    val key: String,
    val name: String,
    val item: LedgerItem,
    val closed: Boolean,
    val isFriend: Boolean = true,
)

/**
 * One view of every split and loan per person (REQ-PRD-1 R11–R13, R20). Pure: callers pass the
 * stored splits, loans, settlements and "same person" answers; nothing here touches storage.
 * Splits/loans of one person in different currencies stay separate balances. Somebody in a split who is not a
 * friend is a person of their own per split: payments and answers, which go by name, never reach them (REQ-SHC-3 R7).
 */
class PersonLedger private constructor(
    private val balances: List<PersonBalance>,
) {
    fun people(): List<PersonBalance> = balances

    fun balance(
        personKey: String,
        currency: CurrencyCode,
    ): PersonBalance? = balances.firstOrNull { it.personKey == personKey && it.currency == currency }

    fun balancesFor(personKey: String): List<PersonBalance> = balances.filter { it.personKey == personKey }

    /** What a person's page opens on: the asked currency, else one that is still open, else any. */
    fun mainBalance(
        personKey: String,
        currencyCode: String?,
    ): PersonBalance? {
        val mine = balancesFor(personKey)
        return mine.firstOrNull { it.currency.code == currencyCode }
            ?: mine.firstOrNull { it.openItems.isNotEmpty() }
            ?: mine.firstOrNull()
    }

    /** Settled items in currencies with nothing open, newest first, so no history is out of reach (REQ-PRD-4 R14). */
    fun otherSettled(
        personKey: String,
        shown: CurrencyCode,
    ): List<LedgerItem> =
        balancesFor(personKey)
            .filter { it.currency != shown && it.openItems.isEmpty() }
            .flatMap { it.settledItems }
            .sortedByDescending { it.atEpochMillis }

    fun totals(currency: CurrencyCode): LedgerTotals {
        val mine = balances.filter { it.currency == currency }
        return LedgerTotals(
            owedToYou = Money(Amount(mine.sumOf { it.owedToYou.amount.valueInCents }), currency),
            youOwe = Money(Amount(mine.sumOf { it.youOwe.amount.valueInCents }), currency),
        )
    }

    /** Open balances per person restricted to one event's splits (R20). */
    fun eventBalances(eventId: EventId): List<PersonBalance> =
        balances
            .mapNotNull { b ->
                val items = b.items.filter { it.eventId == eventId && it.isOpen }
                if (items.isEmpty()) null else b.copy(items = items)
            }.sortedBy { it.displayName.lowercase() }

    companion object {
        fun build(
            splits: List<SharedCost>,
            loans: List<Loan>,
            settlements: List<Settlement>,
            aliases: Map<String, String> = emptyMap(),
        ): PersonLedger {
            fun canon(name: String): String = PersonKey.of(name).let { aliases[it] ?: it }

            val raws = mutableListOf<Raw>()
            splits.forEach { raws += splitItems(it, ::canon) }
            loans.forEach { d ->
                val item =
                    LedgerItem(
                        LedgerSource.LOAN,
                        d.id.value,
                        d.note?.takeIf { it.isNotBlank() } ?: "Loan",
                        d.direction,
                        d.money,
                        d.money,
                        d.recordedAtEpochMillis,
                        null,
                        d.dueEpochMillis,
                    )
                raws += Raw(canon(d.personName), d.personName.trim(), item, d.isSettled)
            }
            val result = mutableListOf<PersonBalance>()
            raws.groupBy { it.key to it.item.money.currency }.forEach { (group, rows) ->
                val (key, currency) = group
                val isFriend = rows.first().isFriend
                val mine =
                    settlements.filter { isFriend && canon(it.personKey) == key && it.money.currency == currency }
                val items = allocate(rows.map { it.item to it.closed }, mine)
                val name = rows.maxByOrNull { it.item.atEpochMillis }!!.name
                result += PersonBalance(key, name, currency, items, isFriend)
            }
            return PersonLedger(result.sortedWith(compareBy({ it.displayName.lowercase() }, { it.currency.code })))
        }

        fun checkSettle(
            balance: PersonBalance,
            cents: Long,
        ): SettleCheck =
            when {
                cents <= 0 || cents > Amount.MAX_VALUE_IN_CENTS -> SettleCheck.NotPositive
                cents > balance.net.amount.valueInCents -> SettleCheck.TooMuch
                else -> SettleCheck.Ok
            }

        private fun allocate(
            rows: List<Pair<LedgerItem, Boolean>>,
            settlements: List<Settlement>,
        ): List<LedgerItem> {
            val zero = { item: LedgerItem -> Money.zero(item.money.currency) }
            val items =
                rows
                    .sortedBy { it.first.atEpochMillis }
                    .map { (item, closed) -> if (closed) item.copy(openAmount = zero(item)) else item }
                    .toMutableList()
            settlements.sortedBy { it.recordedAtEpochMillis }.forEach { s ->
                val owedToMe = s.direction == SettlementDirection.THEY_PAID_ME
                val wanted = if (owedToMe) LoanDirection.OWED_TO_ME else LoanDirection.I_OWE
                var left = s.money.amount.valueInCents
                val targets =
                    items.indices.filter {
                        val t = items[it]
                        t.direction == wanted && t.isOpen && t.atEpochMillis <= s.recordedAtEpochMillis
                    }
                for (i in targets) {
                    if (left == 0L) break
                    val open = items[i].openAmount.amount.valueInCents
                    val take = minOf(left, open)
                    items[i] = items[i].copy(openAmount = Money(Amount(open - take), items[i].money.currency))
                    left -= take
                }
            }
            return items
        }

        /** The [PersonBalance.personKey] of somebody who is not a friend. */
        fun billPersonKey(shareId: String) = "share:$shareId"

        private fun splitItems(
            split: SharedCost,
            canon: (String) -> String,
        ): List<Raw> {
            val user = split.participants.first()
            val payer = split.participants.firstOrNull { it.id == split.payerId } ?: user
            val shares = split.shares()
            val debtors =
                if (payer.id == user.id) split.participants.filter { it.id != user.id } else listOf(user)
            val direction = if (payer.id == user.id) LoanDirection.OWED_TO_ME else LoanDirection.I_OWE
            val other = if (payer.id == user.id) null else payer
            return debtors.mapNotNull { debtor ->
                val share = shares[debtor.id] ?: return@mapNotNull null
                if (share.amount.valueInCents == 0L) return@mapNotNull null
                val who = other ?: debtor
                val item =
                    LedgerItem(
                        LedgerSource.SPLIT,
                        split.id.value,
                        split.title,
                        direction,
                        share,
                        share,
                        split.recordedAtEpochMillis,
                        split.eventId,
                        shareId = debtor.id.value,
                    )
                Raw(
                    if (who.isFriend) canon(who.name) else billPersonKey(who.id.value),
                    who.name.trim(),
                    item,
                    split.isArchived || debtor.id in split.settledParticipantIds,
                    who.isFriend,
                )
            }
        }
    }
}
