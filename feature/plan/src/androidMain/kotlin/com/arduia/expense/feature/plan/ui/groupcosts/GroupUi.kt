package com.arduia.expense.feature.plan.ui.groupcosts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.EventDetailScreen
import com.arduia.expense.feature.plan.ui.preview.EventDetailUiState
import com.arduia.expense.feature.plan.ui.preview.EventLinkedExpenseUi
import com.arduia.expense.ui.design.EventBudgetSummaryState
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

data class GroupPersonUi(
    val key: String,
    val name: String,
    val isMe: Boolean = false,
    val holdsFund: Boolean = false,
    val inUse: Boolean = false,
    val putInLabel: String? = null,
)

data class GroupFundUi(
    val headline: String,
    val short: Boolean,
    val progress: Float,
    val caption: String,
)

/** What a Group cost adds to the plan detail (REQ-PLN-4 S9): the fund and the friends with what each put in. */
data class GroupDetailUi(
    val fund: GroupFundUi?,
    val people: List<GroupPersonUi>,
    val paidFromFundIds: Set<String> = emptySet(),
    val fundLeftCents: Long = 0L,
    val closeWarning: Boolean = false,
    val loading: Boolean = false,
)

@Composable
internal fun GroupFundCard(
    fund: GroupFundUi,
    readOnly: Boolean,
    onAddFund: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val bar = if (fund.short) colors.danger else colors.primary
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, if (fund.short) colors.danger else colors.line), shape)
                .background(colors.surface)
                .padding(dimens.space16),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.group_fund),
                    style = typography.eyebrow,
                    color = colors.onSurfaceMuted,
                )
                Text(
                    text = fund.headline,
                    style = typography.sectionHead,
                    color = if (fund.short) colors.danger else colors.onSurface,
                )
            }
            if (!readOnly) {
                ProTextAction(
                    text = stringResource(R.string.group_add_to_fund),
                    onClick = onAddFund,
                    style = typography.bodyMedium,
                    color = colors.primaryText,
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(dimens.space8)
                    .clip(ProExpenseTheme.shapes.chip)
                    .background(if (fund.short) colors.dangerTint else colors.primaryTint),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(fund.progress.coerceIn(0f, 1f))
                        .height(dimens.space8)
                        .background(bar),
            )
        }
        Text(text = fund.caption, style = typography.caption, color = colors.onSurfaceMuted)
    }
}

/** "Friends · N" with what each person put in; the same card and rows as the linked expenses. */
@Composable
internal fun GroupFriendsSection(people: List<GroupPersonUi>) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        ProSectionHeader(label = stringResource(R.string.group_friends_section, people.size))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(BorderStroke(1.dp, colors.line), shape)
                    .background(colors.surface),
        ) {
            people.forEachIndexed { index, p ->
                if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                Row(
                    modifier = Modifier.fillMaxWidth().proListRowPadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    ProAvatar(initial = p.name.take(1).uppercase())
                    Column(Modifier.weight(1f)) {
                        Text(text = p.name, style = typography.bodySemiBold, color = colors.onSurface)
                        if (p.holdsFund) {
                            Text(
                                text = stringResource(R.string.group_holds_fund_short),
                                style = typography.caption,
                                color = colors.onSurfaceMuted,
                            )
                        }
                    }
                    p.putInLabel?.let {
                        Text(text = it, style = typography.caption, color = colors.onSurfaceMuted)
                    }
                }
            }
        }
    }
}

/** S8 — tapping a group expense: switch "Paid from the fund", or open the expense itself. */
@Composable
fun GroupExpenseSheetContent(
    paidFromFund: Boolean,
    canMark: Boolean,
    onPaidFromFundChange: (Boolean) -> Unit,
    onOpenExpense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
        Row(
            modifier = Modifier.fillMaxWidth().proSwitchRow(paidFromFund, onPaidFromFundChange, enabled = canMark),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            Column(Modifier.weight(1f)) {
                Text(text = stringResource(R.string.group_paid_from_fund_switch), style = typography.bodySemiBold, color = colors.onSurface)
                Text(text = stringResource(R.string.group_paid_from_fund_hint), style = typography.caption, color = colors.onSurfaceMuted)
            }
            ProSwitch(checked = paidFromFund, enabled = canMark)
        }
        ProButton(
            text = stringResource(R.string.group_open_expense),
            onClick = onOpenExpense,
            variant = ProButtonVariant.Secondary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
        )
    }
}

val previewGroupUi =
    GroupDetailUi(
        fund = GroupFundUi("$120 left", short = false, progress = 0.6f, caption = "$300 put in · $180 paid from the fund · held by You"),
        people =
            listOf(
                GroupPersonUi("me", "You", isMe = true, holdsFund = true, putInLabel = "$100 put in"),
                GroupPersonUi("min", "Min", putInLabel = "$100 put in", inUse = true),
                GroupPersonUi("su", "Su", putInLabel = "$100 put in", inUse = true),
            ),
        paidFromFundIds = setOf("1"),
        fundLeftCents = 12_000,
    )

/** A Group cost's detail with a budget, the fund and two linked expenses, one paid from the fund. */
val previewGroupDetailState =
    EventDetailUiState(
        id = "g",
        title = "Penang weekend",
        subtitle = "Jun 06 – Jun 08 · 2 friends · 2 expenses",
        statusEyebrow = "ACTIVE · GROUP COST",
        summary =
            EventBudgetSummaryState(
                eyebrow = "REMAINING",
                remainingLabel = "$1,820",
                spentLabel = "$180",
                budgetLabel = "$2,000",
                spentCaption = "Spent",
                budgetCaption = "Budget",
                progress = 0.09f,
                tone = EventBudgetTone.OnTrack,
                percentLabel = "9%",
                ringCaption = "Spent",
            ),
        linkedCount = 2,
        linkedExpenses =
            listOf(
                EventLinkedExpenseUi("1", "Seafood dinner", "food", "Food", "$150", note = "From the fund"),
                EventLinkedExpenseUi("2", "Drinks", "drinks", "Drinks", "$30"),
            ),
        showAddExpense = true,
        group = previewGroupUi,
    )

@Preview(
    name = "Group detail",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun GroupDetailPreview() {
    ProExpenseTheme { EventDetailScreen(state = previewGroupDetailState, onBack = {}, onMore = {}, onAddTagged = {}, onExpenseClick = {}) }
}

@Preview(name = "Group — fund card and friends", widthDp = 412, showBackground = true)
@Composable
private fun GroupFundAndFriendsPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            GroupFundCard(previewGroupUi.fund!!, readOnly = false, onAddFund = {})
            GroupFriendsSection(previewGroupUi.people)
        }
    }
}

@Preview(name = "Group — fund short", widthDp = 412, showBackground = true)
@Composable
private fun GroupFundShortPreview() {
    ProExpenseTheme {
        GroupFundCard(GroupFundUi("$40 short", short = true, progress = 1f, caption = "The fund is short. Add money to it."), false, {})
    }
}

@Preview(name = "Group — expense sheet", widthDp = 412, showBackground = true)
@Composable
private fun GroupExpenseSheetPreview() {
    ProExpenseTheme { GroupExpenseSheetContent(paidFromFund = true, canMark = true, onPaidFromFundChange = {}, onOpenExpense = {}) }
}
