package com.arduia.expense.feature.importexport.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.preview.previewAmounts
import com.arduia.expense.feature.importexport.ui.preview.previewNew
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val KIND_NAMES =
    listOf(
        R.string.data_kind_expenses,
        R.string.data_kind_repeating_bills,
        R.string.data_kind_plans,
        R.string.data_kind_loans,
        R.string.backup_kind_shared_costs,
        R.string.backup_kind_friends,
        R.string.backup_kind_categories,
    )

/** One row for each kind, always all of them and in the same order, so that two lists can be compared. */
private fun rowsOf(
    amounts: List<Int>,
    isAdded: Boolean,
): List<@Composable () -> Unit> =
    KIND_NAMES.zip(amounts) { name, amount ->
        { InfoRow(stringResource(name), isCompact = true, trailing = { AmountFigure(amount, isAdded) }) }
    }

/** All that is recorded on this phone, and the settings, which are always in a backup too. */
@Composable
internal fun BackupAmounts(amounts: DataAmounts) {
    val kinds =
        listOf(
            amounts[DataKind.EXPENSES],
            amounts[DataKind.REPEATING_BILLS],
            amounts[DataKind.PLANS],
            amounts[DataKind.LOANS],
            amounts[DataKind.SHARED_COSTS],
            amounts.friends,
            amounts.categories,
        )
    RowsCard(
        rowsOf(kinds, isAdded = false) + {
            InfoRow(
                title = stringResource(R.string.backup_settings),
                isCompact = true,
                trailing = { RowFigure(stringResource(R.string.backup_included)) },
            )
        },
    )
}

/** What a restore adds, or has added. */
@Composable
internal fun AddedAmounts(contents: BackupContents) {
    val kinds =
        listOf(
            contents.expenses,
            contents.repeatingBills,
            contents.plans,
            contents.loans,
            contents.sharedCosts,
            contents.friends,
            contents.categories,
        )
    RowsCard(rowsOf(kinds, isAdded = true))
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun KindAmountsPreview() {
    ProExpenseTheme {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BackupAmounts(previewAmounts)
            AddedAmounts(previewNew)
        }
    }
}
