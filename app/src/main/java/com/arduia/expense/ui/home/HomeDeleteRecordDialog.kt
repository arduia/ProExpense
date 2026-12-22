package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** REQ-PRD-1 R3a: nothing is deleted until Delete is confirmed; a repeating entry says its repeat stops (D9). */
@Composable
fun HomeDeleteRecordDialog(
    target: HomeDeleteTarget?,
    onConfirm: (HomeDeleteTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val body =
        stringResource(if (target?.repeats == true) R.string.home_delete_body_repeat else R.string.home_delete_body)
    ProAlertDialog(
        visible = target != null,
        icon = ProIconGlyph.Trash,
        iconTint = colors.danger,
        iconBackground = colors.dangerTint,
        title = stringResource(R.string.home_delete_title, target?.title.orEmpty()),
        body = buildAnnotatedString { append(body) },
        confirmLabel = stringResource(R.string.delete),
        onConfirm = { target?.let(onConfirm) },
        dismissLabel = stringResource(R.string.cancel),
        onDismiss = onDismiss,
        confirmVariant = ProButtonVariant.Danger,
    )
}

/** Names the deleted entry and offers Undo for as long as it can still come back (REQ-HIS-2 R10). */
@Composable
fun HomeDeletedToast(
    deleted: HomeDeletedEntry?,
    onUndo: () -> Unit,
    onDismiss: (HomeDeletedEntry) -> Unit,
) {
    // A second delete starts its own Undo time.
    key(deleted?.record?.id) {
        ProToastHost(
            message = deleted?.let { stringResource(R.string.home_entry_deleted_named, it.title) },
            onDismiss = { deleted?.let(onDismiss) },
            bottomBarInset = ProExpenseTheme.dimensions.navBarHeight,
            action = ProToastAction(stringResource(R.string.home_undo), onUndo),
            bar = true,
        )
    }
}

@Preview(
    name = "Delete dialog — repeating entry",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun HomeDeleteRecordDialogPreview() {
    ProExpenseTheme {
        HomeDeleteRecordDialog(target = HomeDeleteTarget("rec", "Rent", repeats = true), onConfirm = {}, onDismiss = {})
    }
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
