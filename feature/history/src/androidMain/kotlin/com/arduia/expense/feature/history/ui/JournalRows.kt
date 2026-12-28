package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalDayUi
import com.arduia.expense.feature.history.ui.preview.previewJournalMixedDays
import com.arduia.expense.ui.design.DayHeader
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProLoadingBar
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProSwipeAction
import com.arduia.expense.ui.design.ProSwipeActionTone
import com.arduia.expense.ui.design.ProSwipeActionsRow
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.TransactionRow
import com.arduia.expense.ui.design.proBoundedRipple
import com.arduia.expense.ui.design.proListRowShape
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Day headers with their rows, the same in the week, a range and search. */
internal fun LazyListScope.journalDays(
    days: List<JournalDayUi>,
    actions: JournalRowActions,
    swipeGroup: ProSwipeGroupState,
    matchesIn: ((String) -> List<IntRange>)? = null,
) {
    days.forEach { day ->
        item(key = "header-${day.id}", contentType = "day") {
            Box(Modifier.padding(horizontal = ProExpenseTheme.dimensions.screenPadding)) {
                DayHeader(title = day.title, total = day.total, income = day.income)
            }
        }
        itemsIndexed(items = day.rows, key = { _, row -> row.id }, contentType = { _, _ -> "row" }) { index, row ->
            JournalRow(
                row = row,
                shape = proListRowShape(isFirst = index == 0, isLast = index == day.rows.lastIndex),
                showDivider = index < day.rows.lastIndex,
                actions = actions,
                swipeGroup = swipeGroup,
                matchesIn = matchesIn,
            )
        }
    }
}

@Composable
private fun JournalRow(
    row: ProTransactionRowModel,
    shape: Shape,
    showDivider: Boolean,
    actions: JournalRowActions,
    swipeGroup: ProSwipeGroupState,
    matchesIn: ((String) -> List<IntRange>)?,
) {
    val dimens = ProExpenseTheme.dimensions
    // A split or loan row stands for something kept in its own feature: it opens there and is edited there.
    val isPlainEntry = row.linkedId == null && (row.rowKind == ProRowKind.EXPENSE || row.rowKind == ProRowKind.INCOME)
    val content: @Composable () -> Unit = {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = proBoundedRipple(),
                        onClick = { actions.onOpen(row) },
                        onLongClick = if (isPlainEntry) ({ actions.onQuickNote(row) }) else null,
                    ).padding(horizontal = dimens.space12),
        ) {
            TransactionRow(
                categoryId = row.categoryId,
                note = row.note,
                meta = row.meta,
                amount = row.amount,
                isIncome = row.isIncome,
                tag = row.tag,
                showDivider = showDivider,
                rowKind = row.rowKind,
                matchesIn = matchesIn,
            )
        }
    }
    Box(
        modifier =
            Modifier
                .padding(horizontal = dimens.screenPadding)
                .clip(shape)
                .background(ProExpenseTheme.colors.surface),
    ) {
        if (isPlainEntry) {
            ProSwipeActionsRow(
                key = journalSwipeKey(row.id),
                group = swipeGroup,
                startActions =
                    listOf(
                        ProSwipeAction(
                            stringResource(R.string.journal_row_log_again),
                            ProIconGlyph.Repeat,
                            ProSwipeActionTone.Primary,
                        ) { actions.onLogAgain(row.id) },
                    ),
                endActions =
                    listOf(
                        ProSwipeAction(
                            stringResource(R.string.journal_edit_action),
                            ProIconGlyph.Edit,
                            ProSwipeActionTone.Neutral,
                        ) { actions.onEdit(row.id) },
                        ProSwipeAction(
                            stringResource(R.string.journal_delete_action),
                            ProIconGlyph.Trash,
                            ProSwipeActionTone.Danger,
                        ) { actions.onDelete(row) },
                    ),
                content = content,
            )
        } else {
            content()
        }
    }
}

fun journalSwipeKey(rowId: String): String = "journal:$rowId"

/** The first entries are not here yet: the same bar as on Home, above the place where they will be. */
@Composable
internal fun JournalLoading() {
    val dimens = ProExpenseTheme.dimensions
    val loading = stringResource(R.string.journal_loading_cd)
    ProLoadingBar(
        Modifier
            .padding(horizontal = dimens.screenPadding, vertical = dimens.space16)
            .testTag("journal_loading")
            .semantics { contentDescription = loading },
    )
}

@Composable
internal fun JournalProgress() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = ProExpenseTheme.dimensions.space16),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(ProExpenseTheme.dimensions.iconInline),
            color = ProExpenseTheme.colors.onSurfaceMuted,
            strokeWidth = 2.dp,
        )
    }
}

/** Asks for the next page a few rows before the end is reached. */
@Composable
internal fun LoadMoreNearEnd(
    listState: LazyListState,
    onLoadMore: () -> Unit,
) {
    val nearEnd by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - ROWS_BEFORE_END
        }
    }
    LaunchedEffect(nearEnd) {
        if (nearEnd) onLoadMore()
    }
}

private const val ROWS_BEFORE_END = 5

@Preview(name = "Journal rows — every kind", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalRowsPreview() {
    ProExpenseTheme {
        LazyColumn {
            journalDays(previewJournalMixedDays, JournalRowActions(), ProSwipeGroupState())
        }
    }
}
