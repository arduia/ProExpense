package com.arduia.expense.feature.plan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsSection
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendsSection
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundCard
import com.arduia.expense.feature.plan.ui.preview.EventBalanceUi
import com.arduia.expense.feature.plan.ui.preview.EventDetailUiState
import com.arduia.expense.feature.plan.ui.preview.EventLinkedExpenseUi
import com.arduia.expense.feature.plan.ui.preview.PlanRecapUi
import com.arduia.expense.feature.plan.ui.preview.previewEventDetail
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailClosed
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailNoLinked
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailWarn
import com.arduia.expense.feature.plan.ui.trips.TripSection
import com.arduia.expense.ui.design.EventBudgetSummaryCard
import com.arduia.expense.ui.design.LogCategoryBadge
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

@Composable
fun EventDetailScreen(
    state: EventDetailUiState,
    onBack: () -> Unit,
    onMore: () -> Unit,
    onAddTagged: () -> Unit,
    onExpenseClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onShareBalances: () -> Unit = {},
    onToggleItem: (String) -> Unit = {},
    onEditItem: (EventItemUi) -> Unit = {},
    onAddItem: (mustHave: Boolean) -> Unit = {},
    onRecordItem: (EventItemUi) -> Unit = {},
    onReorderItems: (orderedIds: List<String>) -> Unit = {},
    onTripBudget: () -> Unit = {},
    onAddFund: () -> Unit = {},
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

            if (!state.hideSummary) EventBudgetSummaryCard(state = state.summary)

            state.group
                ?.takeIf { !it.loading }
                ?.fund
                ?.let { GroupFundCard(it, readOnly = state.readOnly, onAddFund = onAddFund) }

            state.trip?.let { TripSection(it, readOnly = state.readOnly, onBudget = onTripBudget) }

            if (state.readOnly) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                    verticalAlignment = Alignment.Top,
                ) {
                    ProIcon(
                        glyph = ProIconGlyph.Eye,
                        contentDescription = null,
                        tint = colors.muted,
                        size = dimens.iconInline,
                    )
                    Text(
                        text = stringResource(R.string.event_readonly_notice),
                        style = typography.caption,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            if (state.withoutRateCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.plan_no_rate, state.withoutRateCount, state.withoutRateCount),
                    style = typography.caption,
                    color = colors.warning,
                )
            }

            state.recap?.let { PlanRecapCard(it) }

            state.items?.let {
                EventItemsSection(
                    items = it,
                    readOnly = state.readOnly,
                    onToggle = onToggleItem,
                    onEdit = onEditItem,
                    onAdd = onAddItem,
                    onRecord = onRecordItem,
                    onReorder = onReorderItems,
                )
            }

            state.group?.takeIf { !it.loading && it.people.isNotEmpty() }?.let { GroupFriendsSection(it.people) }

            if (state.linkedExpenses.isNotEmpty() || state.showAddExpense) {
                Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
                    ProSectionHeader(
                        label = stringResource(R.string.event_linked_expenses_count, state.linkedCount),
                        trailing =
                            if (state.showAddExpense) {
                                {
                                    ProTextAction(
                                        text = stringResource(R.string.event_add_expense_action),
                                        onClick = onAddTagged,
                                        style = typography.bodyMedium,
                                        color = colors.primaryText,
                                        leading = {
                                            ProIcon(
                                                glyph = ProIconGlyph.Plus,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                size = dimens.iconInline,
                                            )
                                        },
                                    )
                                }
                            } else {
                                null
                            },
                    )
                    if (state.linkedExpenses.isNotEmpty()) {
                        EventLinkedExpenseCard(
                            expenses = state.linkedExpenses,
                            onExpenseClick = onExpenseClick,
                        )
                    }
                }
            } else if (state.isClosed) {
                Text(
                    text = stringResource(R.string.event_closed_no_linked),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }

            if (state.balances.isNotEmpty()) {
                EventBalancesSection(state.balances, onShareBalances)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventDetailHeader(state: EventDetailUiState) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        if (state.statusEyebrow != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space6),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(dimens.space8)
                            .clip(CircleShape)
                            .background(colors.success),
                )
                Text(
                    text = state.statusEyebrow,
                    style = typography.eyebrow,
                    color = colors.success,
                )
            }
        }
        // The status chip wraps under a long title instead of squeezing to "CLOS/ED".
        FlowRow(
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space10),
            verticalArrangement = Arrangement.spacedBy(dimens.space4),
        ) {
            Text(
                text = state.title,
                style = typography.profileScreenTitle,
                color = colors.onSurface,
            )
            if (state.statusInlineChip != null) {
                Text(
                    text = state.statusInlineChip,
                    style = typography.eyebrow,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier
                            .border(BorderStroke(1.dp, colors.lineStrong), ProExpenseTheme.shapes.chip)
                            .padding(horizontal = dimens.space8, vertical = dimens.space4),
                )
            }
        }
        Text(
            text = state.subtitle,
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun EventLinkedExpenseCard(
    expenses: List<EventLinkedExpenseUi>,
    onExpenseClick: (String) -> Unit,
) {
    val colors = ProExpenseTheme.colors

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface),
    ) {
        expenses.forEachIndexed { index, expense ->
            if (index > 0) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.lineSoft),
                )
            }
            EventLinkedExpenseRow(
                expense = expense,
                onClick = { onExpenseClick(expense.id) },
            )
        }
    }
}

@Composable
private fun EventLinkedExpenseRow(
    expense: EventLinkedExpenseUi,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        LogCategoryBadge(categoryId = expense.categoryId, size = dimens.iconBadge)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = expense.title,
                style = typography.bodySemiBold,
                color = colors.onSurface,
            )
            Text(
                text = expense.note?.let { "${expense.categoryLabel} · $it" } ?: expense.categoryLabel,
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        Text(
            text = expense.amountLabel,
            style = typography.listAmount,
            color = colors.onSurface,
        )
    }
}

@Preview(
    name = "Event detail — on track",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventDetailPreview() {
    ProExpenseTheme {
        EventDetailScreen(
            state = previewEventDetail,
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )
    }
}

@Preview(
    name = "Event detail — on track (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventDetailDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        EventDetailScreen(
            state = previewEventDetail,
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )
    }
}

@Preview(
    name = "Event detail — over budget",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventDetailWarnPreview() {
    ProExpenseTheme {
        EventDetailScreen(
            state = previewEventDetailWarn,
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )
    }
}

@Preview(
    name = "Event detail — closed read-only",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventDetailClosedPreview() {
    ProExpenseTheme {
        EventDetailScreen(
            state = previewEventDetailClosed,
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )
    }
}

@Preview(
    name = "Event detail — no linked expenses",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventDetailNoLinkedPreview() {
    ProExpenseTheme {
        EventDetailScreen(
            state = previewEventDetailNoLinked,
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )
    }
}

@Composable
private fun EventBalancesSection(
    balances: List<EventBalanceUi>,
    onShare: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        ProSectionHeader(
            label = stringResource(R.string.event_balances_title),
            trailing = {
                ProTextAction(
                    text = stringResource(R.string.event_share_balances),
                    onClick = onShare,
                    style = typography.bodyMedium,
                    color = colors.primaryText,
                )
            },
        )
        balances.forEach { balance ->
            Text(
                text = balance.line,
                style = typography.bodyMedium,
                color = if (balance.owedToMe) colors.success else colors.danger,
            )
        }
    }
}

@Preview(
    name = "Event detail — balances",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventDetailBalancesPreview() {
    ProExpenseTheme {
        EventDetailScreen(
            state =
                previewEventDetail.copy(
                    balances =
                        listOf(
                            EventBalanceUi("Aiko", "Aiko owes me $120.00", owedToMe = true),
                            EventBalanceUi("Sam", "I owe Sam $40.00", owedToMe = false),
                        ),
                ),
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )
    }
}

@Composable
fun PlanRecapCard(recap: PlanRecapUi) {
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
                .background(colors.surface)
                .padding(dimens.space16),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Text(
            text = stringResource(R.string.plan_recap_title),
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
        RecapLine(stringResource(R.string.plan_recap_expenses), recap.count.toString())
        recap.averageLabel?.let { RecapLine(stringResource(R.string.plan_recap_average), it) }
        if (recap.biggestTitle != null && recap.biggestLabel != null) {
            RecapLine(stringResource(R.string.plan_recap_biggest, recap.biggestTitle), recap.biggestLabel)
        }
    }
}

@Composable
private fun RecapLine(
    label: String,
    value: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = ProExpenseTheme.typography.bodyMedium,
            color = ProExpenseTheme.colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = ProExpenseTheme.typography.bodySemiBold, color = ProExpenseTheme.colors.onSurface)
    }
}

@Preview(
    name = "Plan recap",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = 220,
    showBackground = true,
)
@Composable
private fun PlanRecapPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) { PlanRecapCard(PlanRecapUi(7, "Catering", "$850", "$242.50")) }
    }
}
