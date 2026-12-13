package com.arduia.expense.feature.debt

import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonBalance
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.SettleCheck
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SimilarName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.random.Random

/** The ledger plus the name pairs still waiting for a "same person?" answer (REQ-PRD-1 R11, R19). */
data class PeopleData(
    val ledger: PersonLedger,
    val pendingPairs: List<Pair<String, String>>,
    val answeredPairKeys: Set<String> = emptySet(),
    val friends: List<Friend> = emptyList(),
)

/**
 * Emits only once splits, loans, settlements and answers have all loaded, so a screen never shows
 * "no people" for data that simply has not arrived yet (state matrix: loading before empty).
 */
class ObservePeopleUseCase(
    private val splits: Flow<List<SharedCost>>,
    private val debts: Flow<List<Debt>>,
    private val settlements: Flow<List<Settlement>>,
    private val aliases: Flow<List<PersonAlias>>,
    private val friends: Flow<List<Friend>>,
) {
    operator fun invoke(): Flow<PeopleData> =
        combine(splits, debts, settlements, aliases, friends) { s, d, st, al, fr ->
            val ledger = PersonLedger.build(s, d, st, PersonAlias.canonicalMap(al))
            val keys = ledger.people().map { it.personKey }.distinct()
            val answered = al.map { PersonAlias.pairKey(it.keyA, it.keyB) }.toSet()
            PeopleData(ledger, SimilarName.unansweredPairs(keys, answered), answered, fr)
        }
}

enum class PeopleTab { OPEN, SETTLED }

data class PeopleRow(
    val balance: PersonBalance,
    val openSplits: Int,
    val openLoans: Int,
    val oldestOpenLoanAgeDays: Int?,
    val eventId: EventId?,
    val friend: Friend? = null,
)

object PeopleModel {
    private const val DAY_MILLIS = 86_400_000L

    /**
     * Open: anyone with an open item, oldest open item first. Settled: only closed items remain, plus
     * friends with no splits or loans yet so a new friend is never lost (REQ-PRD-3 R3).
     */
    fun rows(
        ledger: PersonLedger,
        tab: PeopleTab,
        nowEpochMillis: Long,
        friends: List<Friend> = emptyList(),
        emptyCurrency: com.arduia.expense.domain.CurrencyCode =
            com.arduia.expense.domain
                .CurrencyCode("USD"),
    ): List<PeopleRow> {
        val all = ledger.people()
        val byKey = friends.associateBy { it.key }
        val picked =
            when (tab) {
                PeopleTab.OPEN -> all.filter { it.openItems.isNotEmpty() }
                PeopleTab.SETTLED -> all.filter { it.openItems.isEmpty() && it.settledItems.isNotEmpty() }
            }
        val withItems =
            picked
                .map { b ->
                    val open = b.openItems
                    val oldestLoan = open.firstOrNull { it.source == com.arduia.expense.domain.LedgerSource.LOAN }
                    PeopleRow(
                        balance = b,
                        openSplits = open.count { it.source == com.arduia.expense.domain.LedgerSource.SPLIT },
                        openLoans = open.count { it.source == com.arduia.expense.domain.LedgerSource.LOAN },
                        oldestOpenLoanAgeDays =
                            oldestLoan?.let { ((nowEpochMillis - it.atEpochMillis) / DAY_MILLIS).toInt().coerceAtLeast(0) },
                        eventId = open.lastOrNull { it.eventId != null }?.eventId,
                        friend = byKey[b.personKey],
                    )
                }.sortedWith(
                    compareBy(
                        {
                            it.balance.openItems
                                .firstOrNull()
                                ?.atEpochMillis ?: Long.MAX_VALUE
                        },
                        { it.balance.displayName.lowercase() },
                    ),
                )
        if (tab == PeopleTab.OPEN) return withItems
        val withLedger = all.map { it.personKey }.toSet()
        val idle =
            friends
                .filter { it.key !in withLedger }
                .sortedBy { it.key }
                .map { f ->
                    PeopleRow(
                        balance = PersonBalance(f.key, f.name, emptyCurrency, emptyList()),
                        openSplits = 0,
                        openLoans = 0,
                        oldestOpenLoanAgeDays = null,
                        eventId = null,
                        friend = f,
                    )
                }
        return withItems + idle
    }

    fun filterByName(
        rows: List<PeopleRow>,
        query: String,
    ): List<PeopleRow> {
        val q = query.trim().lowercase()
        return if (q.isEmpty()) {
            rows
        } else {
            rows.filter {
                it.balance.displayName
                    .lowercase()
                    .contains(q)
            }
        }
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
                        it.direction == com.arduia.expense.domain.DebtDirection.OWED_TO_ME,
                        it.atEpochMillis,
                    )
                },
        )
}
