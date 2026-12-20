package com.arduia.expense.storage.repository

import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.PairSettlement
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson

/** One plan with everything that belongs to it; the unit Drive sync moves and merges (REQ-SYNC-1, plans). */
internal class PlanBundle(
    val plan: Plan,
    val items: List<PlanItem>,
    val people: List<PlanPerson>,
    val fund: List<FundEntry>,
    val settlements: List<PairSettlement>,
    val categories: Map<String, Long>,
)

/** `plan_bundles.csv`: one row per plan, each part kept as the grouped-export CSV of that part. */
internal object PlanSyncCsv {
    const val HEADER = "id,plan,items,people,fund,settlements,categories,${PeopleCsv.UPDATED_AT}"
    private const val COLUMNS = 7

    private fun quote(value: Any?): String = "\"" + (value ?: "").toString().replace("\"", "\"\"") + "\""

    fun toCsv(
        bundles: List<PlanBundle>,
        stamps: Map<String, Long>,
    ): String {
        val rows =
            bundles.map { b ->
                listOf(
                    b.plan.id.value,
                    PlanCsv.plansToCsv(listOf(b.plan)),
                    PlanCsv.itemsToCsv(b.items),
                    PlanCsv.peopleToCsv(b.people),
                    PlanCsv.fundToCsv(b.fund),
                    PlanCsv.pairSettlementsToCsv(b.settlements),
                    PlanCsv.categoriesToCsv(mapOf(b.plan.id.value to b.categories)),
                    stamps[b.plan.id.value] ?: 0L,
                ).joinToString(",") { quote(it) }
            }
        return (listOf(HEADER) + rows).joinToString("\n")
    }

    fun parse(content: String): List<PlanBundle> =
        splitCsvRecords(content).drop(1).filter { it.isNotBlank() }.mapNotNull { raw ->
            val f = parseCsvLine(raw)
            if (f.size < COLUMNS) return@mapNotNull null
            val plan = PlanCsv.parsePlans(f[1]).items.firstOrNull() ?: return@mapNotNull null
            PlanBundle(
                plan = plan,
                items = PlanCsv.parseItems(f[2]).items,
                people = PlanCsv.parsePeople(f[3]).items,
                fund = PlanCsv.parseFund(f[4]).items,
                settlements = PlanCsv.parsePairSettlements(f[5]).items,
                categories = PlanCsv.parseCategories(f[6]).items.associate { it.second to it.third },
            )
        }
}
