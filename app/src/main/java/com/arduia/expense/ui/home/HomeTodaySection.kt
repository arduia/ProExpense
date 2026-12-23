package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProSwipeAction
import com.arduia.expense.ui.design.ProSwipeActionTone
import com.arduia.expense.ui.design.ProSwipeActionsRow
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.TransactionRow
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The entry a Home Delete is asking about (REQ-PRD-1 R3a, D9). */
data class HomeDeleteTarget(
    val recordId: String,
    val title: String,
    val repeats: Boolean,
)

/** Today's entries, newest first, at most five before **See all** (REQ-HOME-4 R19). */
@Composable
internal fun HomeTodaySection(
    today: HomeToday,
    group: ProSwipeGroupState,
    actions: HomeRowActions,
    modifier: Modifier = Modifier,
) {
    val visible = today.rows.take(HOME_TODAY_VISIBLE_ROWS)
    val hasMore = today.rows.size > visible.size
    HomeSectionBlock(
        title = stringResource(R.string.home_today_section),
        trailing = today.totalLabel.takeIf { today.rows.isNotEmpty() },
        modifier = modifier,
    ) {
        ProCard(modifier = Modifier.fillMaxWidth().testTag("home_today_card"), padding = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (visible.isEmpty()) TodayEmpty()
                visible.forEachIndexed { index, item ->
                    TodaySwipeRow(item, index < visible.lastIndex || hasMore, group, actions)
                }
                if (hasMore) {
                    ProTextAction(
                        text = stringResource(R.string.home_see_all),
                        onClick = actions::onSeeAllToday,
                        style = ProExpenseTheme.typography.bodySemiBold,
                        color = ProExpenseTheme.colors.primaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayEmpty() {
    Text(
        text = stringResource(R.string.home_today_empty),
        style = ProExpenseTheme.typography.body,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        modifier = Modifier.fillMaxWidth().padding(ProExpenseTheme.dimensions.space18),
    )
}

/** D11: only plain records swipe; loan and split rows stay tap-only. */
@Composable
private fun TodaySwipeRow(
    item: HomeTransactionItem,
    showDivider: Boolean,
    group: ProSwipeGroupState,
    actions: HomeRowActions,
) {
    if (!item.isPlainRecord()) {
        TodayRow(item, showDivider, actions)
        return
    }
    val logAgain = stringResource(R.string.home_row_log_again)
    val edit = stringResource(R.string.edit)
    val delete = stringResource(R.string.delete)
    ProSwipeActionsRow(
        key = "record:${item.id}",
        group = group,
        startActions =
            listOf(
                ProSwipeAction(logAgain, ProIconGlyph.Repeat, ProSwipeActionTone.Primary) {
                    actions.onLogAgain(item.id)
                },
            ),
        endActions =
            listOf(
                ProSwipeAction(edit, ProIconGlyph.Edit, ProSwipeActionTone.Neutral) { actions.onEditRecord(item.id) },
                ProSwipeAction(delete, ProIconGlyph.Trash, ProSwipeActionTone.Danger) {
                    actions.onDeleteRecord(item.id)
                },
            ),
    ) {
        TodayRow(item, showDivider, actions)
    }
}

/** A loan or split says what it is, never whose (R19). */
@Composable
private fun TodayRow(
    item: HomeTransactionItem,
    showDivider: Boolean,
    actions: HomeRowActions,
) {
    val title =
        when (item.rowKind) {
            ProRowKind.DEBT_LENT, ProRowKind.DEBT_OWED -> stringResource(R.string.home_row_loan)
            ProRowKind.SPLIT -> stringResource(R.string.home_row_split)
            ProRowKind.EXPENSE, ProRowKind.INCOME -> item.note
        }
    val line =
        when (item.rowKind) {
            ProRowKind.DEBT_LENT -> stringResource(R.string.home_row_lent, item.meta)
            ProRowKind.DEBT_OWED -> stringResource(R.string.home_row_borrowed, item.meta)
            ProRowKind.SPLIT -> stringResource(R.string.home_row_share, item.meta)
            ProRowKind.EXPENSE, ProRowKind.INCOME -> item.meta
        }
    // TransactionRow pads itself by rowPaddingH; together they match the 14dp card inset.
    TransactionRow(
        categoryId = item.categoryId,
        note = title,
        meta = line,
        amount = item.amount,
        isIncome = item.isIncome,
        tag = item.tag,
        showDivider = showDivider,
        rowKind = item.rowKind,
        planLinked = item.isPlanLinked,
        onClick = { actions.onOpenEntry(item) },
        modifier = Modifier.padding(horizontal = ProExpenseTheme.dimensions.space6),
    )
}

internal fun HomeTransactionItem.isPlainRecord(): Boolean =
    linkedId == null && (rowKind == ProRowKind.EXPENSE || rowKind == ProRowKind.INCOME)

@Preview(name = "Today, all kinds and empty", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeTodaySectionPreview() {
    ProExpenseTheme {
        Column(modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
            HomeTodaySection(previewTodayFull, rememberProSwipeGroupState(), object : HomeRowActions {})
            HomeTodaySection(HomeToday("$0", emptyList()), rememberProSwipeGroupState(), object : HomeRowActions {})
        }
    }
}
