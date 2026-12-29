package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.data.Result

/** What an import wrote, by file, and the rows it had to leave out. */
internal class ImportTally {
    private val written = mutableMapOf<String, Int>()
    private var skipped = 0

    /** Expenses that belong to a loan or a shared cost, which wrote them again. */
    val ownExpenses = mutableSetOf<String>()

    fun add(
        kind: String,
        result: Result<*>?,
    ) = add(kind, result is Result.Success)

    fun add(
        kind: String,
        isWritten: Boolean,
    ) {
        if (isWritten) written[kind] = (written[kind] ?: 0) + 1 else skipped++
    }

    fun skip(rows: Int) {
        skipped += rows
    }

    fun all() = ImportSummary(written.values.sum(), skipped)

    /** Only the kinds the preview names, so both numbers are the same. */
    fun entries() = ImportSummary(written.filterKeys { it in ENTRY_KINDS }.values.sum(), skipped)

    companion object {
        /** Built-in categories are written back too, but they are not something the user made. */
        const val BUILT_IN = "built-in categories"
        private val ENTRY_KINDS =
            with(BackupEntries) {
                setOf(EXPENSES, REPEATING_BILLS, PLANS, LOANS, SHARED_COSTS, PAYBACKS, FRIENDS, CATEGORIES)
            }
    }
}
