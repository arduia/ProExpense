package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.storage.mapping.parseIdArrayJson
import com.arduia.expense.storage.mapping.parsePaidJson
import com.arduia.expense.storage.mapping.parseParticipantsJson
import com.arduia.expense.storage.mapping.parseStrategyJson
import com.arduia.expense.storage.mapping.toIdArrayJson
import com.arduia.expense.storage.mapping.toPaidJson
import com.arduia.expense.storage.mapping.toParticipantsJson
import com.arduia.expense.storage.mapping.toStrategyJson

/** CSV for the people data of a grouped export (REQ-PRD-1 R23); every field quoted like the other files. */
internal object PeopleCsv {
    class Parsed<T>(
        val items: List<T>,
        val skipped: Int,
    )

    private const val LOAN_BASE_COLUMNS = 7
    private const val LOAN_FULL_COLUMNS = 10
    private const val SPLIT_FULL_COLUMNS = 13
    private const val SETTLEMENT_COLUMNS = 7
    const val UPDATED_AT = "updated_at"

    /** Written only when a friend shares their name with another one. */
    const val PERSON_KEY = "person_key"

    private fun quote(value: Any?): String = "\"" + value.toString().replace("\"", "\"\"") + "\""

    private fun csv(
        header: String,
        rows: List<List<Any?>>,
        stamps: Map<String, Long>? = null,
    ): String {
        if (stamps == null) {
            return (listOf(header) + rows.map { row -> row.joinToString(",") { quote(it ?: "") } }).joinToString("\n")
        }
        val stamped = rows.map { row -> row + (stamps[idOf(row)] ?: 0L) }
        return (listOf("$header,$UPDATED_AT") + stamped.map { row -> row.joinToString(",") { quote(it ?: "") } })
            .joinToString("\n")
    }

    private fun idOf(row: List<Any?>): String = row[0].toString()

    private fun body(content: String): List<List<String>> =
        splitCsvRecords(content).drop(1).filter { it.isNotBlank() }.map { parseCsvLine(it) }

    fun loansToCsv(
        loans: List<Loan>,
        stamps: Map<String, Long>? = null,
    ): String {
        val withKeys = stamps == null && loans.any { it.separateKey != null }
        val header =
            "id,person_name,amount_cents,currency_code,direction,due_at,settled,note,recorded_at,record_as_transaction"
        return csv(
            if (withKeys) "$header,$PERSON_KEY" else header,
            loans.map { if (withKeys) loanRow(it) + it.personKey else loanRow(it) },
            stamps,
        )
    }

    private fun loanRow(loan: Loan): List<Any?> =
        listOf(
            loan.id.value,
            loan.personName,
            loan.money.amount.valueInCents,
            loan.money.currency.code,
            loan.direction.name,
            loan.dueEpochMillis,
            loan.isSettled,
            loan.note,
            loan.recordedAtEpochMillis,
            loan.recordAsTransaction,
        )

    fun parseLoans(content: String): List<Loan> {
        val keyAt = columnOf(PERSON_KEY, content)
        return body(content).mapNotNull { f ->
            runCatching {
                if (f.size < LOAN_BASE_COLUMNS) return@runCatching null
                val full = f.size >= LOAN_FULL_COLUMNS
                Loan(
                    id = LoanId(f[0]),
                    personName = f[1],
                    money = Money(Amount(f[2].toLong()), CurrencyCode(f[3])),
                    direction = LoanDirection.valueOf(f[4]),
                    dueEpochMillis = f[5].toLongOrNull(),
                    isSettled = f[6].toBoolean(),
                    note = if (full) f[7].ifEmpty { null } else null,
                    recordedAtEpochMillis = if (full) f[8].toLongOrNull() ?: 0L else 0L,
                    recordAsTransaction = full && f[9].toBoolean(),
                    separateKey = f.getOrNull(keyAt)?.takeIf(PersonKey::isSeparate),
                )
            }.getOrNull()
        }
    }

    fun columnOf(
        name: String,
        content: String,
    ): Int = splitCsvRecords(content).firstOrNull()?.let { parseCsvLine(it).indexOf(name) } ?: -1

    fun sharedCostsToCsv(
        costs: List<SharedCost>,
        stamps: Map<String, Long>? = null,
    ): String {
        val withPaid = stamps == null && costs.any { it.paidCents.isNotEmpty() }
        val header =
            "id,title,total_cents,currency_code,participant_count,recorded_at,archived,participants_json,shares_json," +
                "record_as_transaction,payer_id,settled_ids_json,event_id"
        return csv(
            if (withPaid) "$header,${BackupEntries.PAID_COLUMN}" else header,
            costs.map { if (withPaid) splitRow(it) + it.paidCents.toPaidJson() else splitRow(it) },
            stamps,
        )
    }

    private fun splitRow(cost: SharedCost): List<Any?> =
        listOf(
            cost.id.value,
            cost.title,
            cost.total.amount.valueInCents,
            cost.total.currency.code,
            cost.participants.size,
            cost.recordedAtEpochMillis,
            if (cost.isArchived) 1 else 0,
            cost.participants.toParticipantsJson(),
            cost.splitStrategy.toStrategyJson(),
            cost.recordAsTransaction,
            cost.payerId?.value,
            cost.settledParticipantIds.toIdArrayJson(),
            cost.eventId?.value,
        )

    // Backups from before people data hold no participants, so such a row cannot be rebuilt and is skipped.
    fun parseSharedCosts(content: String): Parsed<SharedCost> {
        val paidAt = columnOf(BackupEntries.PAID_COLUMN, content)
        var skipped = 0
        val items =
            body(content).mapNotNull { f ->
                val cost =
                    runCatching {
                        if (f.size < SPLIT_FULL_COLUMNS) return@runCatching null
                        val participants = parseParticipantsJson(f[7])
                        SharedCost(
                            id = SharedCostId(f[0]),
                            title = f[1],
                            total = Money(Amount(f[2].toLong()), CurrencyCode(f[3])),
                            participants = participants,
                            splitStrategy = parseStrategyJson(f[8].ifEmpty { null }),
                            recordedAtEpochMillis = f[5].toLong(),
                            isArchived = f[6] == "1",
                            recordAsTransaction = f[9].toBoolean(),
                            payerId = f[10].ifEmpty { null }?.let { ParticipantId(it) },
                            settledParticipantIds = parseIdArrayJson(f[11]).map { ParticipantId(it) }.toSet(),
                            eventId = f[12].ifEmpty { null }?.let { EventId(it) },
                            paidCents = parsePaidJson(f.getOrNull(paidAt).orEmpty()),
                        )
                    }.getOrNull()
                if (cost == null) skipped++
                cost
            }
        return Parsed(items, skipped)
    }

    fun settlementsToCsv(
        settlements: List<Settlement>,
        stamps: Map<String, Long>? = null,
    ): String =
        csv(
            "id,person_key,amount_cents,currency_code,direction,recorded_at,note",
            settlements.map {
                listOf(
                    it.id,
                    it.personKey,
                    it.money.amount.valueInCents,
                    it.money.currency.code,
                    it.direction.name,
                    it.recordedAtEpochMillis,
                    it.note,
                )
            },
            stamps,
        )

    fun parseSettlements(content: String): List<Settlement> =
        body(content).mapNotNull { f ->
            runCatching {
                if (f.size < SETTLEMENT_COLUMNS) return@runCatching null
                Settlement(
                    id = f[0],
                    personKey = f[1],
                    money = Money(Amount(f[2].toLong()), CurrencyCode(f[3])),
                    direction = SettlementDirection.valueOf(f[4]),
                    recordedAtEpochMillis = f[5].toLong(),
                    note = f[6].ifEmpty { null },
                )
            }.getOrNull()
        }

    fun aliasesToCsv(
        aliases: List<PersonAlias>,
        stamps: Map<String, Long>? = null,
    ): String {
        val header = "key_a,key_b,same_person"
        if (stamps == null) return csv(header, aliases.map { listOf(it.keyA, it.keyB, it.isSamePerson) })
        val rows = aliases.map { listOf(it.keyA, it.keyB, it.isSamePerson, stamps[aliasId(it.keyA, it.keyB)] ?: 0L) }
        val lines = rows.map { row -> row.joinToString(",") { quote(it) } }
        return (listOf("$header,$UPDATED_AT") + lines).joinToString("\n")
    }

    fun aliasId(
        keyA: String,
        keyB: String,
    ): String = "$keyA|$keyB"

    fun parseAliases(content: String): List<PersonAlias> =
        body(content).mapNotNull { f ->
            if (f.size < 3) null else PersonAlias(f[0], f[1], f[2].toBoolean())
        }
}
