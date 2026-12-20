package com.arduia.expense.feature.plan.ui.groupcosts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.EventDetailHeader
import com.arduia.expense.feature.plan.ui.preview.EventDetailUiState
import com.arduia.expense.ui.design.EventBudgetSummaryCard
import com.arduia.expense.ui.design.EventBudgetSummaryState
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderMenuButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

data class GroupPersonUi(
    val key: String,
    val name: String,
    val isMe: Boolean = false,
    val holdsFund: Boolean = false,
    val inUse: Boolean = false,
)

data class GroupOweUi(
    val fromKey: String,
    val toKey: String,
    val line: String,
    val note: String? = null,
    val cents: Long = 0L,
    val amountLabel: String = "",
    val initial: String = "?",
)

data class GroupExpenseUi(
    val id: String,
    val title: String,
    val amountLabel: String,
    val note: String,
)

data class GroupFundUi(
    val headline: String,
    val short: Boolean,
    val progress: Float,
    val caption: String,
)

data class GroupDetailUi(
    val share: EventBudgetSummaryState?,
    val shareLine: String,
    val fund: GroupFundUi?,
    val owes: List<GroupOweUi>,
    val expenses: List<GroupExpenseUi>,
    val people: List<GroupPersonUi>,
    val toSettleLabel: String,
    val closeWarning: Boolean = false,
    val loading: Boolean = false,
)

@Composable
fun GroupDetailScreen(
    state: EventDetailUiState,
    group: GroupDetailUi,
    onBack: () -> Unit,
    onMore: () -> Unit,
    onAddFund: () -> Unit,
    onSettle: (GroupOweUi) -> Unit,
    onAddExpense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .proHeaderTint()
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = "",
            onBack = onBack,
            backContentDescription = stringResource(R.string.events_back),
            trailing = {
                ProHeaderMenuButton(onClick = onMore, contentDescription = stringResource(R.string.event_more))
            },
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space8, bottom = dimens.space18),
            verticalArrangement = Arrangement.spacedBy(dimens.space20),
        ) {
            EventDetailHeader(state)
            if (!group.loading) GroupBody(state, group, onAddFund, onSettle)
        }
        if (!state.readOnly && !group.loading) {
            GroupAddExpenseButton(onAddExpense)
        }
    }
}

@Composable
private fun GroupBody(
    state: EventDetailUiState,
    group: GroupDetailUi,
    onAddFund: () -> Unit,
    onSettle: (GroupOweUi) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space20)) {
        if (group.share != null) {
            EventBudgetSummaryCard(state = group.share)
        } else {
            GroupShareCard(group.shareLine)
        }
        group.fund?.let { GroupFundCard(it, readOnly = state.readOnly, onAddFund = onAddFund) }
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
            ProSectionHeader(
                label = stringResource(R.string.group_who_owes),
                trailing =
                    if (group.owes.isNotEmpty()) {
                        { Text(text = group.toSettleLabel, style = typography.caption, color = colors.onSurfaceMuted) }
                    } else {
                        null
                    },
            )
            if (group.owes.isEmpty()) {
                GroupAllSettled()
            } else {
                GroupOwesCard(group.owes, readOnly = state.readOnly, onSettle = onSettle)
            }
        }
        if (group.expenses.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
                ProSectionHeader(label = stringResource(R.string.group_expenses))
                GroupExpensesCard(group.expenses)
            }
        }
    }
}

@Composable
private fun GroupAddExpenseButton(onAddExpense: () -> Unit) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    ProButton(
        text = stringResource(R.string.group_add_expense),
        onClick = onAddExpense,
        variant = ProButtonVariant.Primary,
        size = ProButtonSize.Lg,
        fillMaxWidth = true,
        leading = {
            val tint = colors.onPrimary
            ProIcon(glyph = ProIconGlyph.Plus, contentDescription = null, tint = tint, size = dimens.iconInline)
        },
        modifier = Modifier.padding(horizontal = dimens.screenPadding, vertical = dimens.space12),
    )
}

@Composable
private fun GroupShareCard(line: String) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface)
                .padding(dimens.space16),
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        Text(
            text = stringResource(R.string.group_my_share),
            style = ProExpenseTheme.typography.eyebrow,
            color = colors.onSurfaceMuted,
        )
        Text(text = line, style = ProExpenseTheme.typography.bodyMedium, color = colors.onSurface)
    }
}

@Composable
private fun GroupFundCard(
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

@Composable
private fun GroupAllSettled() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        ProIcon(glyph = ProIconGlyph.Check, contentDescription = null, tint = colors.success, size = dimens.iconInline)
        Text(
            text = stringResource(R.string.group_all_settled),
            style = ProExpenseTheme.typography.body,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun GroupOwesCard(
    owes: List<GroupOweUi>,
    readOnly: Boolean,
    onSettle: (GroupOweUi) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface),
    ) {
        owes.forEachIndexed { index, owe ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
            Row(
                modifier = Modifier.fillMaxWidth().proListRowPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                ProAvatar(initial = owe.initial)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = owe.line, style = typography.bodyMedium, color = colors.onSurface)
                    owe.note?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
                }
                if (!readOnly) {
                    ProTextAction(
                        text = stringResource(R.string.group_settle),
                        onClick = { onSettle(owe) },
                        style = typography.bodyMedium,
                        color = colors.primaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupExpensesCard(expenses: List<GroupExpenseUi>) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface),
    ) {
        expenses.forEachIndexed { index, e ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
            Row(
                modifier = Modifier.fillMaxWidth().proListRowPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                ProIcon(glyph = ProIconGlyph.People, contentDescription = null, tint = colors.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = e.title, style = typography.bodySemiBold, color = colors.onSurface)
                    Text(text = e.note, style = typography.caption, color = colors.onSurfaceMuted)
                }
                Text(text = e.amountLabel, style = typography.listAmount, color = colors.onSurface)
            }
        }
    }
}

val previewGroupDetail =
    GroupDetailUi(
        share =
            EventBudgetSummaryState(
                eyebrow = "MY SHARE",
                remainingLabel = "$74",
                progress = 0.61f,
                tone = EventBudgetTone.OnTrack,
                percentLabel = "61%",
                ringCaption = "my limit",
                footerStartLabel = "$46 left of $120 · group total $222",
            ),
        shareLine = "$74 · group total $222",
        fund = GroupFundUi("$108 left", false, 0.64f, "$300 put in · $192 paid from the fund · held by You"),
        owes =
            listOf(
                GroupOweUi("me", "min", "You owe Min $36", "from the fund left", 3_600, "$36", "Y"),
                GroupOweUi("me", "su", "You owe Su $46", "fund left $36 · drinks $10", 4_600, "$46", "Y"),
                GroupOweUi("min", "su", "Min owes Su $10", "drinks", 1_000, "$10", "M"),
            ),
        expenses =
            listOf(
                GroupExpenseUi("1", "Seafood dinner", "$150", "From the fund · equal"),
                GroupExpenseUi("2", "Drinks", "$30", "Paid by Su · equal"),
            ),
        people = emptyList(),
        toSettleLabel = "3 to settle",
    )

val previewGroupDetailState =
    EventDetailUiState(
        id = "g",
        title = "Penang weekend",
        subtitle = "Jun 06 – Jun 08 · 3 friends · 2 expenses",
        statusEyebrow = "ACTIVE · GROUP COST",
        summary = previewGroupDetail.share!!,
    )

@Preview(
    name = "Group detail",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun GroupDetailPreview() {
    ProExpenseTheme {
        GroupDetailScreen(previewGroupDetailState, previewGroupDetail, {}, {}, {}, {}, {})
    }
}

@Preview(
    name = "Group detail — fund short, all settled",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun GroupDetailShortPreview() {
    ProExpenseTheme {
        GroupDetailScreen(
            previewGroupDetailState,
            previewGroupDetail.copy(
                share = null,
                fund = GroupFundUi("$24 short", true, 1f, "$300 put in · $324 paid from the fund · held by You"),
                owes = emptyList(),
            ),
            {},
            {},
            {},
            {},
            {},
        )
    }
}
