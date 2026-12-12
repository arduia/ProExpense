package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.domain.BudgetAlert
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionCard
import com.arduia.expense.ui.design.ProSectionHeaderCount
import com.arduia.expense.ui.design.ProSwipeAction
import com.arduia.expense.ui.design.ProSwipeActionTone
import com.arduia.expense.ui.design.ProSwipeActionsRow
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProSwipeRowValue
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Rows the Due card shows before **Show all (n)** (REQ-PRD-1 R5). */
internal const val HOME_DUE_VISIBLE_ROWS = 3

/** Large text moves a Due row's amount under its meta so the due date is never cut off. */
private const val DUE_ROW_STACK_FONT_SCALE = 1.3f

/** One repeat rule that is due by the end of today (REQ-PRD-1 R4, R5). */
data class HomeDueItem(
    val ruleId: String,
    val categoryId: String,
    val title: String,
    val amount: String,
    val frequency: RepeatFrequency,
    val dueDateLabel: String,
    val isDueToday: Boolean,
    val overdue: Boolean,
)

/** The budget banner's input; [alert] is [BudgetAlert.NONE] when no banner shows (REQ-PRD-1 R21). */
data class HomeBudgetAlertState(
    val alert: BudgetAlert,
    val percentUsed: Int,
    val spentLabel: String,
    val budgetLabel: String,
)

/** The entry a Home Delete is asking about (REQ-PRD-1 R3a, D9). */
data class HomeDeleteTarget(
    val recordId: String,
    val title: String,
    val repeats: Boolean,
)

/** Home's phase A actions; every default is a no-op so previews and older call sites need none. */
class HomeCaptureActions(
    val onLogDue: (String) -> Unit = {},
    val onSkipDue: (String) -> Unit = {},
    val onLogAgain: (String) -> Unit = {},
    val onEditRecord: (String) -> Unit = {},
    val onDeleteRecord: (String) -> Unit = {},
    val onViewBudget: () -> Unit = {},
)

@Composable
internal fun HomeBudgetBanner(
    state: HomeBudgetAlertState,
    onView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state.alert) {
        BudgetAlert.NONE -> Unit
        BudgetAlert.WARNING ->
            ProAlertBanner(
                message = stringResource(R.string.home_budget_warning, state.percentUsed),
                tone = ProAlertTone.Warning,
                actionLabel = stringResource(R.string.home_budget_view),
                onAction = onView,
                modifier = modifier.testTag("home_budget_banner"),
            )
        BudgetAlert.USED_UP ->
            ProAlertBanner(
                message = stringResource(R.string.home_budget_used_up, state.spentLabel, state.budgetLabel),
                tone = ProAlertTone.Danger,
                actionLabel = stringResource(R.string.home_budget_view),
                onAction = onView,
                modifier = modifier.testTag("home_budget_banner"),
            )
    }
}

/** REQ-PRD-1 R4–R5: due repeats, oldest first; at most three rows until **Show all (n)**. */
@Composable
internal fun HomeDueCard(
    items: List<HomeDueItem>,
    group: ProSwipeGroupState,
    onLog: (String) -> Unit,
    onSkip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visible = if (expanded) items else items.take(HOME_DUE_VISIBLE_ROWS)
    val skipLabel = stringResource(R.string.home_due_skip)
    ProSectionCard(
        title = stringResource(R.string.home_due_title),
        modifier = modifier.testTag("home_due_card"),
        trailing = { ProSectionHeaderCount(pluralStringResource(R.plurals.home_due_bills, items.size, items.size)) },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            visible.forEachIndexed { index, item ->
                ProSwipeActionsRow(
                    key = "due:${item.ruleId}",
                    group = group,
                    endActions =
                        listOf(
                            ProSwipeAction(skipLabel, ProIconGlyph.Close, ProSwipeActionTone.Warning) {
                                onSkip(item.ruleId)
                            },
                        ),
                ) {
                    HomeDueRow(
                        item = item,
                        showDivider = index < visible.lastIndex || items.size > visible.size,
                        onLog = { onLog(item.ruleId) },
                    )
                }
            }
            if (items.size > visible.size) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = ProExpenseTheme.dimensions.space6),
                    contentAlignment = Alignment.Center,
                ) {
                    ProTextAction(
                        text = stringResource(R.string.home_due_show_all, items.size),
                        onClick = { expanded = true },
                        color = ProExpenseTheme.colors.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDueRow(
    item: HomeDueItem,
    showDivider: Boolean,
    onLog: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val lineColor = colors.lineSoft
    val repeats =
        stringResource(
            if (item.frequency == RepeatFrequency.YEARLY) R.string.home_due_repeats_yearly else R.string.home_due_repeats_monthly,
        )
    val meta =
        when {
            item.overdue -> stringResource(R.string.home_due_overdue, item.dueDateLabel)
            item.isDueToday -> stringResource(R.string.home_due_meta, repeats, stringResource(R.string.home_due_today))
            else -> stringResource(R.string.home_due_meta, repeats, item.dueDateLabel)
        }
    val logDescription = stringResource(R.string.home_due_log_a11y, item.title)
    val stackAmount = LocalDensity.current.fontScale >= DUE_ROW_STACK_FONT_SCALE
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (showDivider) {
                        val stroke = 1.dp.toPx()
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, size.height - stroke / 2f),
                            end = Offset(size.width, size.height - stroke / 2f),
                            strokeWidth = stroke,
                        )
                    }
                }.padding(horizontal = dimens.cardPadding - dimens.space4, vertical = dimens.rowPaddingV)
                .testTag("home_due_row_${item.ruleId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        LogCategoryBadge(categoryId = item.categoryId)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = typography.bodyMedium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = typography.caption,
                color = if (item.overdue) colors.danger else colors.onSurfaceMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (stackAmount) {
                Text(text = item.amount, style = typography.listAmount, color = colors.onSurface, maxLines = 1)
            }
        }
        if (!stackAmount) {
            Text(text = item.amount, style = typography.listAmount, color = colors.onSurface, maxLines = 1)
        }
        ProTextAction(
            text = stringResource(R.string.home_due_log),
            onClick = onLog,
            color = colors.primary,
            modifier = Modifier.semantics { contentDescription = logDescription },
        )
    }
}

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

/** Swipe actions for one Home entry row; only plain records get them (D11). */
@Composable
internal fun homeRecordSwipeActions(
    recordId: String,
    actions: HomeCaptureActions,
): Pair<List<ProSwipeAction>, List<ProSwipeAction>> {
    val logAgain = stringResource(R.string.home_row_log_again)
    val edit = stringResource(R.string.edit)
    val delete = stringResource(R.string.delete)
    return listOf(
        ProSwipeAction(logAgain, ProIconGlyph.Repeat, ProSwipeActionTone.Primary) { actions.onLogAgain(recordId) },
    ) to
        listOf(
            ProSwipeAction(edit, ProIconGlyph.Edit, ProSwipeActionTone.Neutral) { actions.onEditRecord(recordId) },
            ProSwipeAction(delete, ProIconGlyph.Trash, ProSwipeActionTone.Danger) { actions.onDeleteRecord(recordId) },
        )
}

internal val previewDueItems =
    listOf(
        HomeDueItem("bus", "transport", "Bus pass", "$40.00", RepeatFrequency.MONTHLY, "Dec 1", false, true),
        HomeDueItem("rent", "home", "Rent", "$650.00", RepeatFrequency.MONTHLY, "Dec 11", true, false),
        HomeDueItem("stream", "subscription", "Streaming", "$9.99", RepeatFrequency.MONTHLY, "Dec 11", true, false),
        HomeDueItem("gym", "fitness", "Gym", "$30.00", RepeatFrequency.MONTHLY, "Dec 11", true, false),
        HomeDueItem("domain", "bills", "Domain renewal", "$12.00", RepeatFrequency.YEARLY, "Dec 11", true, false),
    )

@Preview(name = "Due card — two bills", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeDueCardPreview() {
    ProExpenseTheme {
        HomeDueCard(
            items = previewDueItems.drop(1).take(2),
            group = rememberProSwipeGroupState(),
            onLog = {},
            onSkip = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Due card — collapsed", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeDueCardCollapsedPreview() {
    ProExpenseTheme {
        HomeDueCard(
            items = previewDueItems,
            group = rememberProSwipeGroupState(),
            onLog = {},
            onSkip = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Due card — skip revealed", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeDueCardSkipPreview() {
    ProExpenseTheme {
        HomeDueCard(
            items = previewDueItems.drop(1).take(2),
            group = ProSwipeGroupState("due:rent", ProSwipeRowValue.EndRevealed),
            onLog = {},
            onSkip = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Budget banner — warning", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeBudgetBannerWarningPreview() {
    ProExpenseTheme {
        HomeBudgetBanner(
            state = HomeBudgetAlertState(BudgetAlert.WARNING, 85, "$110.50", "$130.00"),
            onView = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Budget banner — used up", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeBudgetBannerUsedUpPreview() {
    ProExpenseTheme {
        HomeBudgetBanner(
            state = HomeBudgetAlertState(BudgetAlert.USED_UP, 109, "$142.00", "$130.00"),
            onView = {},
            modifier = Modifier.padding(16.dp),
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
