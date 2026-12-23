package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.design.ProSwipeAction
import com.arduia.expense.ui.design.ProSwipeActionTone
import com.arduia.expense.ui.design.ProSwipeActionsRow
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Bills shown before **Show all n** (REQ-HOME-4 R17). */
internal const val HOME_BILLS_VISIBLE_ROWS = 3

/** Large text moves a bill's amount under its line so neither is cut off. */
private const val BILL_ROW_STACK_FONT_SCALE = 1.3f

/** One bill that is due by the end of today (REQ-PRD-1 R4, REQ-HOME-4 R17). */
data class HomeDueItem(
    val ruleId: String,
    val categoryId: String,
    val title: String,
    val amount: String,
    /** 0 when it is due today. */
    val daysLate: Int,
)

/** Bills that are due, oldest first; nothing at all when none is (R17). */
@Composable
internal fun HomeBillsSection(
    items: List<HomeDueItem>,
    group: ProSwipeGroupState,
    actions: HomeRowActions,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visible = if (expanded) items else items.take(HOME_BILLS_VISIBLE_ROWS)
    val hasMore = items.size > visible.size
    val skipLabel = stringResource(R.string.home_due_skip)
    HomeSectionBlock(
        title = stringResource(R.string.home_bills_title),
        trailing = pluralStringResource(R.plurals.home_bills_due, items.size, items.size),
        modifier = modifier,
    ) {
        ProCard(modifier = Modifier.fillMaxWidth().testTag("home_due_card"), padding = 0.dp) {
            Column {
                visible.forEachIndexed { index, item ->
                    ProSwipeActionsRow(
                        key = "due:${item.ruleId}",
                        group = group,
                        endActions =
                            listOf(
                                ProSwipeAction(skipLabel, ProIconGlyph.Close, ProSwipeActionTone.Warning) {
                                    actions.onSkipDue(item.ruleId)
                                },
                            ),
                    ) {
                        HomeBillRow(item, index < visible.lastIndex || hasMore) { actions.onLogDue(item.ruleId) }
                    }
                }
                if (hasMore) ShowAllBills(items.size) { expanded = true }
            }
        }
    }
}

@Composable
private fun ShowAllBills(
    count: Int,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        ProTextAction(
            text = stringResource(R.string.home_bills_show_all, count),
            onClick = onClick,
            style = ProExpenseTheme.typography.bodySemiBold,
            color = ProExpenseTheme.colors.primaryText,
        )
    }
}

@Composable
private fun HomeBillRow(
    item: HomeDueItem,
    showDivider: Boolean,
    onLog: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val logDescription = stringResource(R.string.home_due_log_a11y, item.title)
    val stacked = LocalDensity.current.fontScale >= BILL_ROW_STACK_FONT_SCALE
    val amount: @Composable () -> Unit = {
        Text(text = item.amount, style = typography.listAmount, color = colors.onSurface, maxLines = 1)
    }
    HomeRow(
        title = item.title,
        line =
            if (item.daysLate == 0) {
                stringResource(R.string.home_bills_due_today)
            } else {
                pluralStringResource(R.plurals.home_bills_days_late, item.daysLate, item.daysLate)
            },
        badge = { LogCategoryBadge(categoryId = item.categoryId, overrideColors = colors.categoryBills) },
        modifier = Modifier.testTag("home_due_row_${item.ruleId}"),
        showDivider = showDivider,
        below = amount.takeIf { stacked },
    ) {
        if (!stacked) amount()
        ProInlineTextAction(
            text = stringResource(R.string.home_due_log),
            onClick = onLog,
            modifier = Modifier.semantics { contentDescription = logDescription },
        )
    }
}

internal val previewDueItems =
    listOf(
        HomeDueItem("rent", "home", "Rent", "$650", daysLate = 2),
        HomeDueItem("stream", "subscription", "Streaming", "$9.99", daysLate = 0),
        HomeDueItem("photos", "entertainment", "Photo storage", "€2.99", daysLate = 0),
        HomeDueItem("gym", "fitness", "Gym", "$55", daysLate = 0),
    )

@Preview(name = "Bills, two due and four due", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeBillsSectionPreview() {
    ProExpenseTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            HomeBillsSection(previewDueItems.take(2), rememberProSwipeGroupState(), object : HomeRowActions {})
            HomeBillsSection(previewDueItems, rememberProSwipeGroupState(), object : HomeRowActions {})
        }
    }
}

@Preview(name = "Bills, text 200%", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, fontScale = 2f)
@Composable
private fun HomeBillsSectionLargePreview() {
    ProExpenseTheme {
        HomeBillsSection(previewDueItems, rememberProSwipeGroupState(), object : HomeRowActions {})
    }
}
