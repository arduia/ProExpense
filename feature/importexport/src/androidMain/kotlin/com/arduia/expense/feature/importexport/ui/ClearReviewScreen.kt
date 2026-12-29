package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.AmountFigure
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What goes and what stays, before anything is asked of the user (REQ-MORE-5 R3). */
@Composable
fun ClearReviewScreen(
    state: ClearDataState,
    isSignedIn: Boolean,
    onContinue: () -> Unit,
    onKeep: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val amounts = state.amounts ?: DataAmounts()
    DataPage(
        modifier = modifier,
        header = {
            ProFlatHeader(
                title =
                    stringResource(
                        if (state.isStartOver) R.string.clear_check_title_all else R.string.clear_check_title,
                    ),
                eyebrow = stringResource(R.string.clear_title),
                onBack = onBack,
            )
        },
        footer = {
            PageButton(stringResource(R.string.clear_continue), onClick = onContinue)
            PageButton(stringResource(R.string.clear_keep), onClick = onKeep, variant = ProButtonVariant.Secondary)
        },
    ) {
        if (state.isStartOver) {
            EverythingLists(amounts, isSignedIn)
        } else {
            ChosenLists(amounts, state.kinds, isSignedIn)
        }
    }
}

@Composable
private fun ColumnScope.ChosenLists(
    amounts: DataAmounts,
    kinds: Set<DataKind>,
    isSignedIn: Boolean,
) {
    PageLabel(stringResource(R.string.clear_removed))
    RowsCard(
        kinds.sorted().map { kind ->
            {
                InfoRow(
                    title = stringResource(kind.title),
                    line = amounts.detailOf(kind),
                    trailing = { AmountFigure(amounts[kind]) },
                )
            }
        },
    )
    PageLabel(stringResource(R.string.clear_stays))
    val others = amounts.listOf(DataKind.entries.toSet() - kinds)
    RowsCard(
        listOfNotNull(
            others?.let { { InfoRow(stringResource(R.string.clear_others), line = it) } },
            { InfoRow(stringResource(R.string.clear_rest), line = stringResource(R.string.clear_rest_line)) },
        ),
    )
    if (isSignedIn) DriveRow(R.string.clear_drive_stays_line)
}

@Composable
private fun ColumnScope.EverythingLists(
    amounts: DataAmounts,
    isSignedIn: Boolean,
) {
    val entries = amounts.listOf(DataKind.entries.toSet())
    val people =
        amountsText(R.plurals.amount_friends to amounts.friends, R.plurals.amount_categories to amounts.categories)
    PageLabel(stringResource(R.string.clear_removed))
    RowsCard(
        listOfNotNull(
            entries?.let { { InfoRow(stringResource(R.string.clear_all_entries), line = it) } },
            people?.let { { InfoRow(stringResource(R.string.clear_all_people), line = it) } },
            {
                InfoRow(
                    title = stringResource(R.string.clear_all_settings),
                    line = stringResource(R.string.clear_all_settings_line),
                )
            },
            { AccountRow(isSignedIn) },
        ),
    )
    if (isSignedIn) DriveRow(R.string.clear_drive_stays_line_all)
    PageLabel(stringResource(R.string.clear_stays_all))
    RowsCard(
        listOf { InfoRow(stringResource(R.string.clear_nothing), line = stringResource(R.string.clear_first_time)) },
    )
}

@Composable
private fun AccountRow(isSignedIn: Boolean) {
    InfoRow(
        title = stringResource(if (isSignedIn) R.string.clear_all_account else R.string.clear_all_pin),
        line = stringResource(if (isSignedIn) R.string.clear_all_account_line else R.string.clear_all_pin_line),
    )
}

@Composable
private fun ColumnScope.DriveRow(line: Int) {
    PageLabel(stringResource(R.string.clear_drive))
    RowsCard(
        listOf {
            InfoRow(
                title = stringResource(R.string.clear_drive_stays),
                line = stringResource(line),
                leading = { ProMarkTile(ProMark.GoogleDrive) },
            )
        },
    )
}

@Composable
private fun ReviewPreview(
    isStartOver: Boolean,
    isSignedIn: Boolean = true,
) {
    ProExpenseTheme {
        ClearReviewScreen(previewClear(ClearStep.REVIEW, isStartOver), isSignedIn, {}, {}, {})
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearReviewSomePreview() = ReviewPreview(isStartOver = false)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearReviewStartOverPreview() = ReviewPreview(isStartOver = true)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearReviewSignedOutPreview() = ReviewPreview(isStartOver = true, isSignedIn = false)
