package com.arduia.expense.feature.plan.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.preview.EventBalanceUi
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProBar
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProSectionHeaderCount
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val PREVIEW_ROWS = 3
private const val NAME_LINES = 2
private const val ABOUT_LINES = 4

/** A plan page section: a heading with a count or an action, then its content. */
@Composable
internal fun PlanSection(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space10)) {
        ProSectionHeader(
            label = title,
            labelColor = ProExpenseTheme.colors.onSurface,
            labelStyle = ProExpenseTheme.typography.sectionHead,
            trailing = trailing,
        )
        content()
    }
}

/** REQ-PLN-6 R6, R8 — what the plan is about. Long text starts at [ABOUT_LINES] lines; a closed plan only shows it. */
@Composable
internal fun PlanAboutSection(
    text: String,
    readOnly: Boolean,
    onEdit: () -> Unit,
) {
    PlanSection(
        title = stringResource(R.string.plan_section_about),
        trailing = { if (!readOnly) PlanLink(stringResource(R.string.event_edit), onEdit) },
    ) {
        PlanCard { AboutText(text) }
    }
}

@Composable
private fun AboutText(text: String) {
    val dimens = ProExpenseTheme.dimensions
    val style = ProExpenseTheme.typography.body
    var all by rememberSaveable(text) { mutableStateOf(false) }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.padding(horizontal = dimens.space14)) {
        // Measured before drawing, so Show more is there from the first frame and nothing moves.
        val width = constraints.maxWidth
        val isLong =
            remember(text, style, width, measurer) {
                measurer.measure(text, style, constraints = Constraints(maxWidth = width)).lineCount > ABOUT_LINES
            }
        Column(Modifier.padding(top = dimens.space14, bottom = if (isLong) dimens.space2 else dimens.space14)) {
            Text(
                text = text,
                style = style,
                color = ProExpenseTheme.colors.onSurfaceVariant,
                maxLines = if (all) Int.MAX_VALUE else ABOUT_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            if (isLong) {
                PlanLink(
                    text = stringResource(if (all) R.string.plan_about_less else R.string.plan_about_more),
                    onClick = { all = !all },
                    // The label lines up with the text; its ripple reaches past it.
                    modifier = Modifier.offset(x = -dimens.space8),
                )
            }
        }
    }
}

@Composable
internal fun PlanDaysSection(days: PlanDaysUi) {
    var all by rememberSaveable { mutableStateOf(false) }
    val rows = if (all) days.rows else days.rows.take(PREVIEW_ROWS)
    PlanSection(
        title = stringResource(R.string.plan_section_by_day),
        trailing = days.dailyBudget?.let { { ProSectionHeaderCount(it) } },
    ) {
        val dimens = ProExpenseTheme.dimensions
        PlanCard {
            Column(
                modifier = Modifier.padding(dimens.space16),
                verticalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                rows.forEach { DayRow(it) }
                val extras =
                    listOfNotNull(
                        days.before?.let { stringResource(R.string.plan_before_trip) to it },
                        days.after?.let { stringResource(R.string.plan_after_trip) to it },
                    )
                if (rows.isNotEmpty() && extras.isNotEmpty()) PlanDivider()
                extras.forEach { (label, amount) -> PlainRow(label, amount) }
                if (days.rows.size > PREVIEW_ROWS) {
                    PlanDivider()
                    PlanLink(
                        text =
                            if (all) {
                                stringResource(R.string.plan_show_fewer)
                            } else {
                                stringResource(R.string.plan_see_all_days, days.rows.size)
                            },
                        onClick = { all = !all },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayRow(day: PlanDayUi) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = day.label, style = typography.bodyMedium, color = colors.onSurface)
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = day.count, style = typography.caption, color = colors.onSurfaceMuted)
                Text(
                    text = day.amount,
                    style = typography.listAmount,
                    color = if (day.over) colors.danger else colors.onSurface,
                )
            }
        }
        ProBar(day.fraction, fill = if (day.over) colors.danger else colors.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlainRow(
    label: String,
    amount: String,
) {
    val colors = ProExpenseTheme.colors
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        Text(text = amount, style = ProExpenseTheme.typography.listAmount, color = colors.onSurface)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanCategoriesSection(
    categories: PlanCategoriesUi,
    onEditBudget: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    PlanSection(
        title = stringResource(R.string.plan_section_by_category),
        trailing =
            if (categories.canEdit) {
                { PlanLink(stringResource(R.string.plan_edit_budget), onEditBudget) }
            } else {
                null
            },
    ) {
        PlanCard {
            Column(
                modifier = Modifier.padding(dimens.space16),
                verticalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                categories.rows.forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
                        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = row.name, style = typography.bodyMedium, color = colors.onSurface)
                            Text(
                                text = row.value,
                                style = typography.bodyMedium,
                                color = if (row.over) colors.danger else colors.onSurface,
                            )
                        }
                        ProBar(row.fraction, fill = if (row.over) colors.danger else colors.primary)
                    }
                }
                categories.notPlanned?.let {
                    PlanDivider()
                    PlainRow(stringResource(R.string.plan_not_planned), it)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanFundSection(
    fund: PlanFundUi,
    readOnly: Boolean,
    onAddMoney: () -> Unit,
    onHistory: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val addMoney: @Composable () -> Unit = {
        if (!readOnly) PlanLink(stringResource(R.string.plan_fund_add_money), onAddMoney, plus = true)
    }
    PlanCard {
        Column(
            modifier = Modifier.padding(dimens.space16),
            verticalArrangement = Arrangement.spacedBy(dimens.space10),
        ) {
            if (fund.empty) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(dimens.space38)
                                .clip(ProExpenseTheme.shapes.tile)
                                .background(colors.primaryTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProIcon(ProIconGlyph.Wallet, null, tint = colors.onPrimaryTint, size = dimens.iconNav)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = fund.title, style = typography.bodySemiBold, color = colors.onSurface)
                        Text(
                            text = stringResource(R.string.plan_fund_empty_body),
                            style = typography.caption,
                            color = colors.onSurfaceMuted,
                        )
                        if (planStacks()) addMoney()
                    }
                    if (!planStacks()) addMoney()
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(text = fund.title, style = typography.caption, color = colors.onSurfaceMuted)
                        Text(
                            text = fund.headline,
                            style = typography.cardAmount,
                            color = if (fund.short) colors.danger else colors.onSurface,
                        )
                    }
                    addMoney()
                }
                ProBar(fund.progress, fill = if (fund.short) colors.danger else colors.primary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = fund.totals, style = typography.caption, color = colors.onSurfaceMuted)
                    PlanLink(stringResource(R.string.plan_fund_history), onHistory)
                }
            }
        }
    }
}

@Composable
internal fun PlanFriendsSection(
    friends: List<PlanFriendUi>,
    readOnly: Boolean,
    onEdit: () -> Unit,
    onFriend: (String) -> Unit,
) {
    PlanSection(
        title = stringResource(R.string.plan_section_friends),
        trailing =
            if (readOnly) {
                null
            } else {
                { PlanLink(stringResource(R.string.event_edit), onEdit) }
            },
    ) {
        PlanCard {
            friends.forEachIndexed { index, friend ->
                if (index > 0) PlanDivider()
                FriendRow(friend, onClick = { onFriend(friend.key) })
            }
        }
    }
}

@Composable
private fun FriendRow(
    friend: PlanFriendUi,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val open = if (friend.isMe) Modifier else Modifier.proRippleClickable(onClick = onClick, role = Role.Button)
    val stacked = planStacks()
    val putIn: @Composable (Alignment.Horizontal) -> Unit = { align ->
        friend.putIn?.let {
            Column(horizontalAlignment = align) {
                Text(text = it, style = typography.listAmount, color = colors.onSurface)
                Text(
                    text = stringResource(R.string.plan_fund_put_in_label),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().then(open).proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProAvatar(initial = friend.name.take(1).uppercase())
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = friend.name,
                style = typography.bodySemiBold,
                color = colors.onSurface,
                maxLines = NAME_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            friend.subtitle?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
            if (stacked) putIn(Alignment.Start)
        }
        if (!stacked) putIn(Alignment.End)
        if (!friend.isMe) {
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
                size = dimens.iconInline,
            )
        }
    }
}

@Composable
internal fun PlanExpensesSection(
    expenses: List<PlanExpenseUi>,
    onExpense: (String) -> Unit,
) {
    var all by rememberSaveable { mutableStateOf(false) }
    val rows = if (all) expenses else expenses.take(PREVIEW_ROWS)
    PlanSection(
        title = stringResource(R.string.plan_section_expenses),
        trailing = {
            when {
                expenses.size > PREVIEW_ROWS ->
                    PlanLink(
                        text =
                            if (all) {
                                stringResource(R.string.plan_show_fewer)
                            } else {
                                stringResource(R.string.plan_see_all, expenses.size)
                            },
                        onClick = { all = !all },
                    )
                expenses.isNotEmpty() -> ProSectionHeaderCount(expenses.size.toString())
            }
        },
    ) {
        if (expenses.isEmpty()) {
            Text(
                text = stringResource(R.string.plan_nothing_recorded),
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
            )
        } else {
            PlanCard {
                rows.forEachIndexed { index, expense ->
                    if (index > 0) PlanDivider()
                    PlanExpenseRow(expense, onClick = { onExpense(expense.id) })
                }
            }
        }
    }
}

/** Who owes whom for shared costs recorded in this plan. */
@Composable
internal fun PlanBalancesSection(
    balances: List<EventBalanceUi>,
    onShare: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    PlanSection(
        title = stringResource(R.string.event_balances_title),
        trailing = { PlanLink(stringResource(R.string.event_share_balances), onShare) },
    ) {
        balances.forEach { balance ->
            Text(
                text = balance.line,
                style = ProExpenseTheme.typography.bodyMedium,
                color = if (balance.owedToMe) colors.success else colors.danger,
            )
        }
    }
}

@Preview(name = "Plan sections", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun PlanSectionsPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space20),
        ) {
            PlanAboutSection(PREVIEW_ABOUT, readOnly = false, onEdit = {})
            PlanAboutSection(PREVIEW_ABOUT_LONG, readOnly = true, onEdit = {})
            PlanDaysSection(previewDays)
            PlanCategoriesSection(previewCategories, onEditBudget = {})
            previewFunds.forEach { PlanFundSection(it, readOnly = false, onAddMoney = {}, onHistory = {}) }
            PlanFriendsSection(previewFriends, readOnly = false, onEdit = {}, onFriend = {})
        }
    }
}
