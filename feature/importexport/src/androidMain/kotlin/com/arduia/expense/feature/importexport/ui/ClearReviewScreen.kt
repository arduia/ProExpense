package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.CloudChoice
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.AmountFigure
import com.arduia.expense.feature.importexport.ui.components.CloudChoicePart
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.feature.importexport.ui.preview.previewCloudChoice
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What the switch for Google Drive and its one button do. */
class CloudChoiceActions(
    val onChange: (Boolean) -> Unit = {},
    val onOpenSync: () -> Unit = {},
    val onEnterCopyPin: () -> Unit = {},
    val onUpdateApp: () -> Unit = {},
)

/** What goes and what stays, and whether Google Drive is cleared too (REQ-MORE-5 R3, R22). */
@Composable
fun ClearReviewScreen(
    state: ClearDataState,
    isSignedIn: Boolean,
    onContinue: () -> Unit,
    onKeep: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    cloudActions: CloudChoiceActions = CloudChoiceActions(),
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
            PageButton(
                text = stringResource(R.string.clear_continue),
                onClick = onContinue,
                enabled = !state.cloudChoice.isChecking,
            )
            PageButton(stringResource(R.string.clear_keep), onClick = onKeep, variant = ProButtonVariant.Secondary)
        },
    ) {
        PageLabel(stringResource(R.string.clear_removed))
        if (state.isStartOver) EverythingRemoved(amounts, isSignedIn) else ChosenRemoved(amounts, state.kinds)
        if (isSignedIn) CloudChoicePart(state.cloudChoice, state.isStartOver, cloudActions)
        if (!state.isStartOver) {
            OthersStay(amounts, state.kinds)
        } else if (!isSignedIn) {
            PageLabel(stringResource(R.string.clear_stays_all))
            RowsCard(
                listOf {
                    InfoRow(stringResource(R.string.clear_nothing), line = stringResource(R.string.clear_first_time))
                },
            )
        }
    }
}

@Composable
private fun ChosenRemoved(
    amounts: DataAmounts,
    kinds: Set<DataKind>,
) {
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
}

@Composable
private fun ColumnScope.OthersStay(
    amounts: DataAmounts,
    kinds: Set<DataKind>,
) {
    PageLabel(stringResource(R.string.clear_stays_all))
    val others = amounts.listOf(DataKind.entries.toSet() - kinds)
    RowsCard(
        listOfNotNull(
            others?.let { { InfoRow(stringResource(R.string.clear_others), line = it) } },
            { InfoRow(stringResource(R.string.clear_rest), line = stringResource(R.string.clear_rest_line)) },
        ),
    )
}

@Composable
private fun EverythingRemoved(
    amounts: DataAmounts,
    isSignedIn: Boolean,
) {
    val entries = amounts.listOf(DataKind.entries.toSet())
    val people =
        amountsText(R.plurals.amount_friends to amounts.friends, R.plurals.amount_categories to amounts.categories)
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
}

@Composable
private fun AccountRow(isSignedIn: Boolean) {
    InfoRow(
        title = stringResource(if (isSignedIn) R.string.clear_all_account else R.string.clear_all_pin),
        line = stringResource(if (isSignedIn) R.string.clear_all_account_line else R.string.clear_all_pin_line),
    )
}

@Composable
private fun ReviewPreview(
    isStartOver: Boolean,
    isSignedIn: Boolean = true,
    choice: CloudChoice = CloudChoice(),
) {
    ProExpenseTheme {
        ClearReviewScreen(
            state = previewClear(ClearStep.REVIEW, isStartOver).copy(cloudChoice = choice),
            isSignedIn = isSignedIn,
            onContinue = {},
            onKeep = {},
            onBack = {},
        )
    }
}

private class ChoicePreviews : PreviewParameterProvider<Pair<Boolean, CloudChoice>> {
    override val values =
        sequenceOf(
            true to CloudChoice(),
            false to CloudChoice(),
            true to CloudChoice(isOn = true, isChecking = true),
            true to previewCloudChoice,
            false to previewCloudChoice,
            false to CloudChoice(problem = CloudCheck.NotPossible(CloudNeed.RECORDS)),
            true to CloudChoice(problem = CloudCheck.Damaged),
            true to CloudChoice(problem = CloudCheck.Failed),
        ) +
            CloudNeed.entries
                .filter { it != CloudNeed.RECORDS }
                .map { true to CloudChoice(problem = CloudCheck.NotPossible(it)) }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearReviewPreview(
    @PreviewParameter(ChoicePreviews::class) preview: Pair<Boolean, CloudChoice>,
) = ReviewPreview(isStartOver = preview.first, choice = preview.second)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearReviewSignedOutPreview() = ReviewPreview(isStartOver = true, isSignedIn = false)
