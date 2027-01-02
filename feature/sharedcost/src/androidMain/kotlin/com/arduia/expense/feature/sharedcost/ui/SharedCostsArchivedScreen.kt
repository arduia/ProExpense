package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostHistoryRow
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.previewArchivedHistoryItems
import com.arduia.expense.ui.design.EmptyStateContent
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Archived splits (REQ-SHC-2 R5, R9): read-only list; rows only open the split, nothing swipes. */
@Composable
fun SharedCostsArchivedScreen(
    items: List<SharedCostHistoryItemUi>,
    onItemClick: (SharedCostHistoryItemUi) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    LazyColumn(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = dimens.space18),
    ) {
        item(key = "header") {
            ProFlatHeader(
                title = stringResource(R.string.shared_archived_heading),
                eyebrow = stringResource(R.string.shared_bill_splitter),
                onBack = onBack,
                systemBack = false,
                backContentDescription = stringResource(R.string.shared_costs_heading),
            )
        }
        when {
            // Nothing is claimed about the splits until they have arrived.
            isLoading -> Unit
            items.isEmpty() ->
                item(key = "empty") {
                    EmptyStateContent(
                        title = stringResource(R.string.shared_archived_empty_title),
                        subtitle = stringResource(R.string.shared_archived_empty_body),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = dimens.screenPadding)
                                .padding(top = dimens.space32),
                    )
                }
            else -> {
                item(key = "note") {
                    Text(
                        text = stringResource(R.string.shared_archived_note),
                        style = typography.caption,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = dimens.screenPadding, vertical = dimens.space10),
                    )
                }
                itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                    SharedCostHistoryRow(
                        item = item,
                        onClick = { onItemClick(item) },
                        modifier =
                            Modifier
                                .padding(horizontal = dimens.screenPadding)
                                .padding(top = if (index == 0) 0.dp else dimens.space8),
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Shared costs — archived",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsArchivedPreview() {
    ProExpenseTheme {
        SharedCostsArchivedScreen(items = previewArchivedHistoryItems, onItemClick = {}, onBack = {})
    }
}

@Preview(
    name = "Shared costs — archived (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsArchivedDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        SharedCostsArchivedScreen(items = previewArchivedHistoryItems, onItemClick = {}, onBack = {})
    }
}

@Preview(
    name = "Shared costs — archived empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsArchivedEmptyPreview() {
    ProExpenseTheme {
        SharedCostsArchivedScreen(items = emptyList(), onItemClick = {}, onBack = {})
    }
}

@Preview(
    name = "Shared costs — archived loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsArchivedLoadingPreview() {
    ProExpenseTheme {
        SharedCostsArchivedScreen(items = emptyList(), isLoading = true, onItemClick = {}, onBack = {})
    }
}
