package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostHistoryRow
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedHistoryItems
import com.arduia.expense.ui.design.EmptyStateContent
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderAddButton
import com.arduia.expense.ui.design.ProHeaderIconButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun SharedCostsHistoryScreen(
    items: List<SharedCostHistoryItemUi>,
    onNewSplit: () -> Unit,
    onItemClick: (SharedCostHistoryItemUi) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onArchiveRequested: (SharedCostHistoryItemUi) -> Unit = {},
    onOpenArchived: () -> Unit = {},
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
                .navigationBarsPadding()
                .testTag("split-list"),
        contentPadding = PaddingValues(bottom = dimens.space18),
    ) {
        item(key = "header") { HistoryHeader(onBack, onOpenArchived, onNewSplit) }
        when {
            // Nothing is claimed about the splits until they have arrived.
            isLoading -> Unit
            items.isEmpty() ->
                item(key = "empty") { NoSplitsYet(onNewSplit) }
            else -> {
                item(key = "heading") {
                    Text(
                        text = stringResource(R.string.shared_recent_splits),
                        style = typography.eyebrow,
                        color = colors.onSurfaceVariant,
                        modifier =
                            Modifier
                                .padding(horizontal = dimens.screenPadding)
                                .padding(top = dimens.space18, bottom = dimens.space10),
                    )
                }
                itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                    SwipeToArchiveRow(
                        onArchive = { onArchiveRequested(item) },
                        modifier =
                            Modifier
                                .padding(horizontal = dimens.screenPadding)
                                .padding(top = if (index == 0) 0.dp else dimens.space8),
                    ) { action ->
                        SharedCostHistoryRow(item = item, onClick = { onItemClick(item) }, modifier = action)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryHeader(
    onBack: () -> Unit,
    onOpenArchived: () -> Unit,
    onNewSplit: () -> Unit,
) {
    ProFlatHeader(
        title = stringResource(R.string.shared_costs_heading),
        eyebrow = stringResource(R.string.shared_bill_splitter),
        onBack = onBack,
        systemBack = false,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8),
            ) {
                ProHeaderIconButton(
                    glyph = ProIconGlyph.Archive,
                    onClick = onOpenArchived,
                    contentDescription = stringResource(R.string.shared_archived_cd),
                    framed = false,
                )
                ProHeaderAddButton(text = stringResource(R.string.shared_new_split), onClick = onNewSplit)
            }
        },
    )
}

@Composable
private fun NoSplitsYet(onNewSplit: () -> Unit) {
    val dimens = ProExpenseTheme.dimensions
    EmptyStateContent(
        title = stringResource(R.string.shared_history_empty_title),
        subtitle = stringResource(R.string.shared_history_empty_body),
        actionLabel = stringResource(R.string.shared_history_empty_action),
        onActionClick = onNewSplit,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space32),
    )
}

private const val ARCHIVE_AT = 0.5f

/**
 * Swiping a row to the left past half of it asks whether to archive the split (REQ-SHC-4 R10); the row springs
 * back and stays until that is confirmed. [content] puts its modifier on the row itself: a
 * screen reader finds the action only where it stops.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToArchiveRow(
    onArchive: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val label = stringResource(R.string.shared_archive_confirm)
    // The state keeps the first lambda it is given, and the split can change while its row stays.
    val archive by rememberUpdatedState(onArchive)
    val dismissState =
        rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) archive()
                false
            },
            // The default is so short that a stray drag would ask.
            positionalThreshold = { width -> width * ARCHIVE_AT },
        )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            // Not behind a resting card, where its colour shows along the round corners.
            if (dismissState.dismissDirection == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clip(ProExpenseTheme.shapes.card)
                        .background(colors.primary)
                        .padding(horizontal = dimens.space20),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                ProIcon(
                    glyph = ProIconGlyph.Archive,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    size = dimens.iconInline,
                )
            }
        },
    ) {
        content(
            Modifier.semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(label) {
                            archive()
                            true
                        },
                    )
            },
        )
    }
}

@Preview(
    name = "Shared costs — history",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsHistoryPreview() {
    ProExpenseTheme {
        SharedCostsHistoryScreen(
            items = previewSharedHistoryItems,
            onNewSplit = {},
            onItemClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Shared costs — history (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsHistoryDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        SharedCostsHistoryScreen(
            items = previewSharedHistoryItems,
            onNewSplit = {},
            onItemClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Shared costs — history empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsHistoryEmptyPreview() {
    ProExpenseTheme {
        SharedCostsHistoryScreen(
            items = emptyList(),
            onNewSplit = {},
            onItemClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Shared costs — history loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsHistoryLoadingPreview() {
    ProExpenseTheme {
        SharedCostsHistoryScreen(
            items = emptyList(),
            isLoading = true,
            onNewSplit = {},
            onItemClick = {},
            onBack = {},
        )
    }
}
