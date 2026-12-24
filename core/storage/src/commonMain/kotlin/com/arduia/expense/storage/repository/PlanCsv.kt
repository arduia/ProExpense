package com.arduia.expense.storage.repository

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType

/** PC11 — CSV files of a grouped export for plans; every field quoted. Unknown extra columns are ignored on read. */
internal object PlanCsv {
    private const val DESCRIPTION = "description"

    class Parsed<T>(
        val items: List<T>,
        val skipped: Int,
    )

    private fun quote(value: Any?): String = "\"" + (value ?: "").toString().replace("\"", "\"\"") + "\""

    private fun csv(
        header: String,
        rows: List<List<Any?>>,
    ): String = (listOf(header) + rows.map { r -> r.joinToString(",") { quote(it) } }).joinToString("\n")

    private fun <T> parse(
        content: String,
        columns: Int,
        build: (List<String>) -> T,
    ): Parsed<T> {
        var skipped = 0
        val items =
            splitCsvRecords(content).drop(1).filter { it.isNotBlank() }.mapNotNull { line ->
                val f = parseCsvLine(line)
                runCatching { if (f.size < columns) null else build(f) }.getOrNull().also { if (it == null) skipped++ }
            }
        return Parsed(items, skipped)
    }

    fun plansToCsv(plans: List<Plan>): String =
        csv(
            "id,name,type,start_date,end_date,currency_code,limit_cents,trip_currency_code," +
                "status,archived,created_at,closed_at,$DESCRIPTION",
            plans.map {
                listOf(
                    it.id.value,
                    it.name,
                    it.type.name,
                    it.startDate,
                    it.endDate,
                    it.currency.code,
                    it.limitCents,
                    it.tripCurrency?.code,
                    it.status.name,
                    it.archived,
                    it.createdAtEpochMillis,
                    it.closedAtEpochMillis,
                    it.description,
                )
            },
        )

    fun parsePlans(content: String): Parsed<Plan> =
        parse(content, 12) { f ->
            Plan(
                id = PlanId(f[0]),
                name = f[1],
                type = PlanType.valueOf(f[2]),
                startDate = f[3].ifEmpty { null },
                endDate = f[4].ifEmpty { null },
                currency = CurrencyCode(f[5]),
                limitCents = f[6].toLongOrNull(),
                tripCurrency = f[7].ifEmpty { null }?.let { CurrencyCode(it) },
                status = PlanStatus.valueOf(f[8]),
                archived = f[9].toBoolean(),
                createdAtEpochMillis = f[10].toLongOrNull() ?: 0L,
                closedAtEpochMillis = f[11].toLongOrNull(),
                description = Plan.normaliseDescription(f.getOrNull(12)),
            )
        }

    /** False for a file from an app without descriptions: it says nothing about them, not "none" (REQ-PLN-6 R9). */
    fun hasDescription(content: String): Boolean {
        val header = splitCsvRecords(content).firstOrNull() ?: return false
        return DESCRIPTION in parseCsvLine(header)
    }

    fun itemsToCsv(items: List<PlanItem>): String =
        csv(
            "id,plan_id,title,priority,expected_cents,bought,linked_record_id,position,category_id",
            items.map {
                listOf(
                    it.id,
                    it.planId.value,
                    it.title,
                    it.priority.name,
                    it.expectedCents,
                    it.bought,
                    it.linkedRecordId,
                    it.position,
                    it.categoryId,
                )
            },
        )

    fun parseItems(content: String): Parsed<PlanItem> =
        parse(content, 8) { f ->
            PlanItem(
                f[0],
                PlanId(f[1]),
                f[2],
                ItemPriority.valueOf(f[3]),
                f[4].toLongOrNull(),
                f[5].toBoolean(),
                f[6].ifEmpty { null },
                f[7].toInt(),
                // Files written before items had a category end one column earlier.
                f.getOrNull(8)?.ifEmpty { null },
            )
        }

    fun peopleToCsv(people: List<PlanPerson>): String =
        csv("plan_id,person_key,holds_fund", people.map { listOf(it.planId.value, it.personKey, it.holdsFund) })

    fun parsePeople(content: String): Parsed<PlanPerson> {
        val columns = 3
        return parse(content, columns) { f -> PlanPerson(PlanId(f[0]), f[1], f[2].toBoolean()) }
    }

    fun fundToCsv(entries: List<FundEntry>): String =
        csv(
            "id,plan_id,person_key,cents,settlement_id,created_at",
            entries.map {
                listOf(
                    it.id,
                    it.planId.value,
                    it.personKey,
                    it.cents,
                    it.settlementId,
                    it.createdAtEpochMillis,
                )
            },
        )

    fun parseFund(content: String): Parsed<FundEntry> =
        parse(content, 6) { f ->
            FundEntry(
                f[0],
                PlanId(f[1]),
                f[2],
                f[3].toLong(),
                f[4].ifEmpty { null },
                f[5].toLongOrNull() ?: 0L,
            )
        }

    fun fundPaymentsToCsv(rows: List<FundPayment>): String =
        csv("record_id,plan_id,created_at", rows.map { listOf(it.recordId, it.planId.value, it.createdAtEpochMillis) })

    fun parseFundPayments(content: String): Parsed<FundPayment> =
        parse(content, 3) { f -> FundPayment(f[0], PlanId(f[1]), f[2].toLongOrNull() ?: 0L) }

    fun categoriesToCsv(rows: Map<String, Map<String, Long>>): String =
        csv("plan_id,category_id,planned_cents", rows.flatMap { (p, m) -> m.map { (c, v) -> listOf(p, c, v) } })

    fun parseCategories(content: String): Parsed<Triple<String, String, Long>> =
        parse(content, 3) { f -> Triple(f[0], f[1], f[2].toLong()) }

    fun ratesToCsv(rows: List<PlanRate>): String =
        csv("plan_id,currency_code,rate_micros", rows.map { listOf(it.planId.value, it.currency.code, it.rateMicros) })

    fun parseRates(content: String): Parsed<PlanRate> =
        parse(content, 3) { f ->
            val micros = f[2].toLong()
            require(micros > 0)
            PlanRate(PlanId(f[0]), CurrencyCode(f[1]), micros)
        }
}
