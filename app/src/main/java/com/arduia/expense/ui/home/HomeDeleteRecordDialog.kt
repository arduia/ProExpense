package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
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
