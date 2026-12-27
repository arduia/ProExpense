package com.arduia.expense.storage.repository

internal object SyncFiles {
    const val EXPENSES = "expenses.csv"
    const val LOANS = "debts.csv"
    const val SHARED_COSTS = "shared_costs.csv"
    const val SETTLEMENTS = "settlements.csv"
    const val ALIASES = "person_aliases.csv"
    const val FRIENDS = "friends.csv"
    const val PLANS = "plan_bundles.csv"
    const val DELETIONS = "deletions.csv"

    const val KIND_EXPENSE = "EXPENSE"
    const val KIND_LOAN = "DEBT"
    const val KIND_SHARED_COST = "SHARED_COST"
    const val KIND_FRIEND = "FRIEND"
    const val KIND_PLAN = "PLAN"
    const val KIND_SETTLEMENT = "SETTLEMENT"

    class Spec(
        val name: String,
        val idColumns: List<String>,
        val kind: String?,
    )

    val specs =
        listOf(
            // Friends first: whoever is named after them is then a known person.
            Spec(FRIENDS, listOf("id"), KIND_FRIEND),
            Spec(EXPENSES, listOf("id"), KIND_EXPENSE),
            Spec(LOANS, listOf("id"), KIND_LOAN),
            Spec(SHARED_COSTS, listOf("id"), KIND_SHARED_COST),
            Spec(SETTLEMENTS, listOf("id"), KIND_SETTLEMENT),
            Spec(ALIASES, listOf("key_a", "key_b"), null),
            Spec(PLANS, listOf("id"), KIND_PLAN),
        )
}

internal class SyncRow(
    val id: String,
    val stamp: Long,
    val line: String,
)

internal class SyncTable(
    val header: String,
    val rows: Map<String, SyncRow>,
) {
    fun render(): String = (listOf(header) + rows.values.sortedBy { it.id }.map { it.line }).joinToString("\n")

    companion object {
        fun parse(
            content: String,
            idColumns: List<String>,
        ): SyncTable {
            val records = splitCsvRecords(content).filter { it.isNotBlank() }
            if (records.isEmpty()) return SyncTable("", emptyMap())
            val columns = parseCsvLine(records.first())
            val idIdx = idColumns.map { columns.indexOf(it) }
            val stampIdx = columns.indexOf(PeopleCsv.UPDATED_AT)
            val rows = LinkedHashMap<String, SyncRow>()
            records.drop(1).forEach { line ->
                val f = parseCsvLine(line)
                if (idIdx.any { it < 0 || it >= f.size }) return@forEach
                val id = idIdx.joinToString("|") { f[it] }
                val stamp = if (stampIdx in f.indices) f[stampIdx].toLongOrNull() ?: 0L else 0L
                rows[id] = SyncRow(id, stamp, line)
            }
            return SyncTable(records.first(), rows)
        }
    }
}

internal data class SyncDeletion(
    val kind: String,
    val id: String,
    val deletedAt: Long,
) {
    companion object {
        const val HEADER = "kind,id,deleted_at"

        fun render(items: List<SyncDeletion>): String =
            (
                listOf(HEADER) +
                    items.sortedWith(compareBy({ it.kind }, { it.id })).map {
                        listOf(it.kind, it.id, it.deletedAt).joinToString(",") { v -> "\"$v\"" }
                    }
            ).joinToString("\n")

        fun parse(content: String?): List<SyncDeletion> =
            splitCsvRecords(content.orEmpty()).drop(1).filter { it.isNotBlank() }.mapNotNull { line ->
                val f = parseCsvLine(line)
                if (f.size < DELETION_COLUMNS) null else f[2].toLongOrNull()?.let { SyncDeletion(f[0], f[1], it) }
            }
    }
}

internal class MergeOutcome(
    val applyRows: Map<String, List<SyncRow>>,
    val deleteLocal: List<SyncDeletion>,
    val adoptDeletions: List<SyncDeletion>,
    val received: Int,
    val toSend: Int,
)

/** Pure per-record merge (REQ-SYNC-1 R3, R4): newest change wins, Drive wins ties, newer deletion beats edit. */
internal object SyncMerger {
    fun merge(
        local: Map<String, SyncTable>,
        remote: Map<String, SyncTable>,
        localDeletions: List<SyncDeletion>,
        remoteDeletions: List<SyncDeletion>,
    ): MergeOutcome {
        val applyRows = LinkedHashMap<String, List<SyncRow>>()
        val deleteLocal = mutableListOf<SyncDeletion>()
        val adopt = mutableListOf<SyncDeletion>()
        var received = 0
        var toSend = 0
        SyncFiles.specs.forEach { spec ->
            val l = local[spec.name]?.rows.orEmpty()
            val r = remote[spec.name]?.rows.orEmpty()
            val lTomb = localDeletions.filter { it.kind == spec.kind }.associateBy { it.id }
            val rTomb = remoteDeletions.filter { it.kind == spec.kind }.associateBy { it.id }
            val apply = mutableListOf<SyncRow>()
            (l.keys + r.keys).forEach { id ->
                val lr = l[id]
                val rr = r[id]
                val remoteGone = rTomb[id]?.takeIf { lr != null && lr.stamp <= it.deletedAt }
                when {
                    remoteGone != null -> {
                        deleteLocal += remoteGone
                        received++
                    }
                    lr == null && rr != null -> {
                        val gone = lTomb[id]
                        if (gone != null && rr.stamp <= gone.deletedAt) toSend++ else apply.add(rr).also { received++ }
                    }
                    lr != null && rr == null -> toSend++
                    lr != null && rr != null && lr.line != rr.line ->
                        if (rr.stamp >= lr.stamp) apply.add(rr).also { received++ } else toSend++
                }
            }
            if (apply.isNotEmpty()) applyRows[spec.name] = apply
            rTomb.values.forEach { t ->
                val hasRow = id(l, t.id)
                if (!hasRow && lTomb[t.id] == null && id(r, t.id).not()) adopt += t
            }
            toSend += lTomb.keys.count { it !in rTomb }
        }
        return MergeOutcome(applyRows, deleteLocal, adopt, received, toSend)
    }

    private fun id(
        rows: Map<String, SyncRow>,
        id: String,
    ) = rows.containsKey(id)
}

private const val DELETION_COLUMNS = 3
