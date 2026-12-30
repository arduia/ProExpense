package com.arduia.expense.ui.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.feature.logging.LoggedExpenseHandoff
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.resolveCategoryLabel
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * "Expense saved · $12.40 · Food": the amount as entered, in its own currency (REQ-UI-5 R4). The first entry
 * of a notebook says so, with a small green mark (REQ-HOME-6 R6).
 */
internal fun savedToast(
    context: Context,
    saved: LoggedExpenseHandoff,
    categoryNames: Map<String, String>,
    isFirst: Boolean = false,
): ProToastData =
    ProToastData(
        kind = ProToastKind.Done,
        text =
            context.getString(
                when (saved.type) {
                    RecordType.INCOME -> if (isFirst) R.string.first_income_saved else R.string.toast_income_saved_home
                    else -> if (isFirst) R.string.first_expense_saved else R.string.toast_expense_saved_home
                },
            ),
        amount = enteredAmount(saved.rawAmount, saved.currencyCode),
        detail = resolveCategoryLabel(saved.categoryId, categoryNames),
        celebrates = isFirst,
    )

/** "12.4" is shown as "$12.40", like the entry's own row; a whole amount has no fraction. */
private fun enteredAmount(
    rawAmount: String,
    currencyCode: String,
): String {
    val whole = rawAmount.substringBefore('.')
    val fraction = rawAmount.substringAfter('.', "")
    val shown =
        if (fraction.all { it == '0' }) {
            whole
        } else {
            "$whole.${fraction.padEnd(CurrencyCatalog.fractionDigitsFor(currencyCode), '0')}"
        }
    return currencySymbol(currencyCode) + AmountInput.formatDisplay(shown)
}

/** A failure is always a Problem, never a check (REQ-UI-5 R3). */
internal fun HomeOutcome.toToast(context: Context): ProToastData {
    val (kind, text) =
        when (this) {
            HomeOutcome.DELETED -> ProToastKind.Removed to R.string.home_entry_deleted
            HomeOutcome.DELETE_FAILED -> ProToastKind.Problem to R.string.home_delete_failed
            HomeOutcome.UNDO_FAILED -> ProToastKind.Problem to R.string.home_undo_failed
            HomeOutcome.SKIP_FAILED -> ProToastKind.Problem to R.string.home_skip_failed
            HomeOutcome.LOG_FAILED -> ProToastKind.Problem to R.string.home_due_log_failed
        }
    return ProToastData(kind, context.getString(text))
}

/** The skipped bill, with Undo while it can still come back (REQ-PRD-1 R4). */
@Composable
internal fun HomeSkippedToast(
    skipped: HomeSkippedDue?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val currentOnUndo by rememberUpdatedState(onUndo)
    val text = skipped?.let { stringResource(R.string.home_due_skipped, it.title, dueDayLabel(it.skippedEpochDay)) }
    val undo = stringResource(R.string.home_undo)
    val toast =
        remember(skipped) {
            text?.let { ProToastData(ProToastKind.Done, it, action = ProToastAction(undo) { currentOnUndo() }) }
        }
    ProToastHost(toast = toast, onDismiss = onDismiss)
}

/** Names the deleted entry and offers Undo for as long as it can still come back (REQ-HIS-2 R10). */
@Composable
fun HomeDeletedToast(
    deleted: HomeDeletedEntry?,
    onUndo: () -> Unit,
    onDismiss: (HomeDeletedEntry) -> Unit,
) {
    val currentOnUndo by rememberUpdatedState(onUndo)
    val text = deleted?.let { stringResource(R.string.home_entry_deleted_named, it.title) }
    val undo = stringResource(R.string.home_undo)
    val toast =
        remember(deleted) {
            text?.let { ProToastData(ProToastKind.Removed, it, action = ProToastAction(undo) { currentOnUndo() }) }
        }
    ProToastHost(toast = toast, onDismiss = { deleted?.let(onDismiss) })
}

@Preview(
    name = "Entry deleted — Undo",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun HomeDeletedToastPreview() {
    val fare = Money.zero(CurrencyCode("USD"))
    val record =
        FinanceRecord(RecordId("bus"), fare, fare, CategoryId("transport"), RecordType.EXPENSE, "Bus to office", 0L)
    ProExpenseTheme {
        HomeDeletedToast(deleted = HomeDeletedEntry(record, "Bus to office"), onUndo = {}, onDismiss = {})
    }
}

@Preview(
    name = "Bill skipped — Undo",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun HomeSkippedToastPreview() {
    ProExpenseTheme {
        HomeSkippedToast(skipped = HomeSkippedDue(RepeatRuleId("rent"), "Rent", 0L), onUndo = {}, onDismiss = {})
    }
}
