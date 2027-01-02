package com.arduia.expense.feature.loan.ui.preview

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.arduia.expense.ui.design.PlatformDateFormatter

const val LOAN_PERSON_MAX = 30
const val LOAN_NOTE_MAX = 200

enum class LoanSide {
    Lent,
    Owe,
}

data class LoanRecordUi(
    val id: String,
    val name: String,
    val dateLabel: String,
    val amountLabel: String,
    val subtitle: String? = null,
    val settled: Boolean = false,
    val amountCents: Long = 0,
    val dueEpochMillis: Long? = null,
    /** When this record was created — distinct from [dueEpochMillis], which is an optional
     * reference-only due date. Used for Detail's "Date Recorded" label, not [dateLabel] (which is
     * actually the due-date/"No due date" summary shown in the list row). */
    val recordedAtEpochMillis: Long = 0L,
    val recordAsTransaction: Boolean = false,
    /** The name with the key of the friend it belongs to. */
    val person: String = name,
) {
    val initial: String =
        name
            .trim()
            .firstOrNull()
            ?.uppercaseChar()
            ?.toString() ?: "?"
}

data class LoanListUiState(
    val side: LoanSide,
    val netLabel: String,
    val activeCount: Int,
    val active: List<LoanRecordUi>,
    val settled: List<LoanRecordUi>,
    val isLoading: Boolean = false,
) {
    /** Loaded or not, there is no record on this side. */
    val hasNone: Boolean get() = active.isEmpty() && settled.isEmpty()
}

data class LoanLinkedExpenseUi(
    val id: String,
    val categoryId: String,
    val title: String,
    val amountLabel: String,
)

data class LoanDetailUiState(
    val id: String,
    val side: LoanSide,
    val name: String,
    val amountLabel: String,
    val dateRecordedLabel: String,
    val dueLabel: String,
    val statusLabel: String,
    val settled: Boolean,
    val note: String? = null,
    val linkedExpense: LoanLinkedExpenseUi? = null,
) {
    val initial: String =
        name
            .trim()
            .firstOrNull()
            ?.uppercaseChar()
            ?.toString() ?: "?"
}

data class LoanAddFormState(
    val side: LoanSide = LoanSide.Lent,
    val person: String = "",
    val amountRaw: String = "",
    // A new record is recorded today, not a hardcoded placeholder month.
    val dateLabel: String = PlatformDateFormatter.shortDateLabel(System.currentTimeMillis()),
    val dueLabel: String? = null,
    val editingId: String? = null,
    val dueEpochMillis: Long? = null,
    val note: String = "",
    val recordAsTransaction: Boolean = false,
) {
    val canSave: Boolean
        get() = person.isNotBlank() && (amountRaw.toDoubleOrNull() ?: 0.0) > 0.0
}

/** Keeps what was typed when the phone is turned or the app is put away. */
val LoanAddFormStateSaver: Saver<LoanAddFormState, Any> =
    listSaver(
        save = {
            listOf(
                it.side.name,
                it.person,
                it.amountRaw,
                it.dateLabel,
                it.dueLabel,
                it.editingId,
                it.dueEpochMillis,
                it.note,
                it.recordAsTransaction,
            )
        },
        restore = { saved ->
            LoanAddFormState(
                side = LoanSide.valueOf(saved[0] as String),
                person = saved[1] as String,
                amountRaw = saved[2] as String,
                dateLabel = saved[3] as String,
                dueLabel = saved[4] as String?,
                editingId = saved[5] as String?,
                dueEpochMillis = saved[6] as Long?,
                note = saved[7] as String,
                recordAsTransaction = saved[8] as Boolean,
            )
        },
    )

val previewLoanLent =
    LoanListUiState(
        side = LoanSide.Lent,
        netLabel = "$135",
        activeCount = 3,
        active =
            listOf(
                LoanRecordUi("john", "John", "May 12", "$50", subtitle = "dinner at Nobu"),
                LoanRecordUi("maya", "Maya", "May 08", "$25", subtitle = "due May 30"),
                LoanRecordUi("sarah", "Sarah", "Apr 28", "$60"),
            ),
        settled =
            listOf(
                LoanRecordUi("aiko", "Aiko", "Apr 14", "$20", settled = true),
            ),
    )

val previewLoanLoading =
    LoanListUiState(
        side = LoanSide.Lent,
        netLabel = "$0",
        activeCount = 0,
        active = emptyList(),
        settled = emptyList(),
        isLoading = true,
    )

val previewLoanOwe =
    LoanListUiState(
        side = LoanSide.Owe,
        netLabel = "$45",
        activeCount = 2,
        active =
            listOf(
                LoanRecordUi("david", "David", "May 14", "$30", subtitle = "taxi share"),
                LoanRecordUi("lin", "Lin", "May 02", "$15"),
            ),
        settled = emptyList(),
    )

val previewLoanNone =
    LoanListUiState(
        side = LoanSide.Lent,
        netLabel = "$0",
        activeCount = 0,
        active = emptyList(),
        settled = emptyList(),
    )

val previewLoanSettled =
    LoanListUiState(
        side = LoanSide.Lent,
        netLabel = "$0",
        activeCount = 0,
        active = emptyList(),
        settled =
            listOf(
                LoanRecordUi("aiko", "Aiko", "Apr 14", "$20", settled = true),
                LoanRecordUi("liam", "Liam", "Apr 02", "$15", settled = true),
            ),
    )

val previewLoanLentDetail =
    LoanDetailUiState(
        id = "john",
        side = LoanSide.Lent,
        name = "John",
        amountLabel = "$50",
        dateRecordedLabel = "May 12, 2026",
        dueLabel = "May 30, 2026",
        statusLabel = "Active",
        settled = false,
        note = "Dinner at Nobu — covered his share.",
        linkedExpense =
            LoanLinkedExpenseUi(
                id = "exp-1",
                categoryId = "food",
                title = "Dinner · seafood",
                amountLabel = "$64",
            ),
    )

val previewLoanOweDetail =
    LoanDetailUiState(
        id = "david",
        side = LoanSide.Owe,
        name = "David",
        amountLabel = "$30",
        dateRecordedLabel = "May 14, 2026",
        dueLabel = "No due date",
        statusLabel = "Active",
        settled = false,
        note = "Taxi share back from the airport.",
    )

val previewLoanAddLent =
    LoanAddFormState(
        side = LoanSide.Lent,
        person = "John",
        amountRaw = "50",
        dateLabel = "May 12",
        dueLabel = null,
    )

val previewLoanEditOwe =
    LoanAddFormState(
        side = LoanSide.Owe,
        person = "David",
        amountRaw = "30",
        dateLabel = "May 14",
        dueLabel = "May 30",
        editingId = "david",
        note = "Taxi share back from the airport.",
    )
