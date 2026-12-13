package com.arduia.expense.domain

enum class LedgerSource { SPLIT, LOAN }

data class LedgerItem(
    val source: LedgerSource,
    val sourceId: String,
    val title: String,
    val direction: DebtDirection,
    val money: Money,
    val openAmount: Money,
    val atEpochMillis: Long,
    val eventId: EventId?,
    val dueAtEpochMillis: Long? = null,
) {
    val isOpen: Boolean get() = openAmount.amount.valueInCents > 0
}

data class PersonBalance(
    val personKey: String,
    val displayName: String,
    val currency: CurrencyCode,
    val items: List<LedgerItem>,
) {
    val openItems: List<LedgerItem> get() = items.filter { it.isOpen }.sortedBy { it.atEpochMillis }
    val settledItems: List<LedgerItem> get() = items.filter { !it.isOpen }.sortedByDescending { it.atEpochMillis }

    /** Positive amount; [isOwedToYou] says which way it points. */
    val net: Money
    val isOwedToYou: Boolean
    val owedToYou: Money
    val youOwe: Money

    init {
        val toMe = items.filter { it.direction == DebtDirection.OWED_TO_ME }.sumOf { it.openAmount.amount.valueInCents }
        val fromMe = items.filter { it.direction == DebtDirection.I_OWE }.sumOf { it.openAmount.amount.valueInCents }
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
)

/**
 * One view of every split and loan per person (REQ-PRD-1 R11–R13, R20). Pure: callers pass the
 * stored splits, loans, settlements and "same person" answers; nothing here touches storage.
 * Splits/loans of one person in different currencies stay separate balances.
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
            debts: List<Debt>,
            settlements: List<Settlement>,
            aliases: Map<String, String> = emptyMap(),
        ): PersonLedger {
            fun canon(name: String): String = PersonKey.of(name).let { aliases[it] ?: it }

            val raws = mutableListOf<Raw>()
            splits.forEach { raws += splitItems(it, ::canon) }
            debts.forEach { d ->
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
                val mine = settlements.filter { canon(it.personKey) == key && it.money.currency == currency }
                val items = allocate(rows.map { it.item to it.closed }, mine)
                val name = rows.maxByOrNull { it.item.atEpochMillis }!!.name
                result += PersonBalance(key, name, currency, items)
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
                val wanted = if (owedToMe) DebtDirection.OWED_TO_ME else DebtDirection.I_OWE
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

        private fun splitItems(
            split: SharedCost,
            canon: (String) -> String,
        ): List<Raw> {
            val user = split.participants.first()
            val payer = split.participants.firstOrNull { it.id == split.payerId } ?: user
            val shares = split.shares()
            val debtors =
                if (payer.id == user.id) split.participants.filter { it.id != user.id } else listOf(user)
            val direction = if (payer.id == user.id) DebtDirection.OWED_TO_ME else DebtDirection.I_OWE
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
                    )
                Raw(
                    canon(who.name),
                    who.name.trim(),
                    item,
                    split.isArchived || debtor.id in split.settledParticipantIds,
                )
            }
        }
    }
}
