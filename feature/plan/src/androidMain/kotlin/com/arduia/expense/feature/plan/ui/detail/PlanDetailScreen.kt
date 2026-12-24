package com.arduia.expense.feature.plan.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.events.EventItemsSection
import com.arduia.expense.ui.design.PlanTypeTile
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderMenuButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val TITLE_LINES = 2

/**
 * REQ-PLN-5 — one plan of any type: what it is, its answer, its sections, and the next action pinned
 * below. A null [state] is the plan still loading, never an empty one.
 */
@Composable
fun PlanDetailScreen(
    state: PlanPageUi?,
    actions: PlanPageActions,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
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
            onBack = actions.onBack,
            backContentDescription = stringResource(R.string.events_back),
            trailing =
                state?.let {
                    {
                        ProHeaderMenuButton(
                            onClick = actions.onMore,
                            contentDescription = stringResource(R.string.event_more),
                        )
                    }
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
            if (state == null) PlanLoading() else PlanBody(state, actions)
        }
        state?.let { PinnedAction(it.closed, actions) }
    }
}

@Composable
private fun PlanBody(
    state: PlanPageUi,
    actions: PlanPageActions,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    PlanTitle(state)
    PlanSummaryCard(state.summary, onRaiseLimit = actions.onRaiseLimit, onSetBudget = actions.onSetBudget)
    if (state.closed) {
        Text(
            text = stringResource(R.string.plan_closed_note),
            style = typography.body,
            color = colors.onSurfaceVariant,
        )
    }
    state.notCounted?.let { NotCounted(it, canAdd = !state.closed, onAddRate = actions.onAddRate) }
    state.about?.let { PlanAboutSection(it, readOnly = state.closed, onEdit = actions.onEditPlan) }
    state.items?.let {
        EventItemsSection(
            items = it,
            readOnly = state.closed,
            onEdit = actions.onEditItem,
            onAdd = actions.onAddItem,
            onRecord = actions.onRecordItem,
            onConfirm = actions.onConfirmItem,
            onReorder = actions.onReorderItems,
            onExpense = actions.onExpense,
        )
    }
    state.days?.let { PlanDaysSection(it) }
    state.categories?.let { PlanCategoriesSection(it, onEditBudget = actions.onSetBudget) }
    state.fund?.let {
        PlanFundSection(it, state.closed, onAddMoney = actions.onAddFund, onHistory = actions.onFundHistory)
    }
    if (state.friends.isNotEmpty()) {
        PlanFriendsSection(state.friends, state.closed, onEdit = actions.onEditFriends, onFriend = actions.onFriend)
    }
    PlanExpensesSection(state.expenses, onExpense = actions.onExpense)
    if (state.balances.isNotEmpty()) PlanBalancesSection(state.balances, actions.onShareBalances)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanTitle(state: PlanPageUi) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlanTypeTile(glyph = state.kind.glyph, size = dimens.planTile)
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Text(
                text = state.title,
                style = typography.heroGreeting,
                color = colors.onSurface,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        stringResource(
                            if (state.closed) R.string.plan_status_closed else R.string.plan_status_active,
                        ),
                    style = typography.captionMedium,
                    color = if (state.closed) colors.onSurfaceVariant else colors.success,
                    modifier =
                        Modifier
                            .clip(ProExpenseTheme.shapes.chip)
                            .background(if (state.closed) colors.paperAlt else colors.successTint)
                            .padding(horizontal = dimens.space8, vertical = dimens.space2),
                )
                Text(text = state.meta, style = typography.caption, color = colors.onSurfaceMuted)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotCounted(
    text: String,
    canAdd: Boolean,
    onAddRate: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    FlowRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .background(colors.warningTint)
                .padding(horizontal = dimens.space14, vertical = dimens.space12),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = ProExpenseTheme.typography.bodyMedium, color = colors.warning)
        if (canAdd) {
            ProTextAction(
                text = stringResource(R.string.plan_add_rate),
                onClick = onAddRate,
                style = ProExpenseTheme.typography.bodySemiBold,
                color = colors.warning,
            )
        }
    }
}

/** The next step stays in reach however far the page is scrolled. */
@Composable
private fun PinnedAction(
    closed: Boolean,
    actions: PlanPageActions,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    PinnedBar {
        ProButton(
            text = stringResource(if (closed) R.string.plan_reopen else R.string.plan_add_expense),
            onClick = if (closed) actions.onReopen else actions.onAddExpense,
            modifier = Modifier.heightIn(min = dimens.pinnedButtonHeight),
            variant = if (closed) ProButtonVariant.Secondary else ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            leading = {
                ProIcon(
                    glyph = if (closed) ProIconGlyph.Undo else ProIconGlyph.Plus,
                    contentDescription = null,
                    tint = if (closed) colors.onSurface else colors.onPrimary,
                    size = dimens.iconInline,
                )
            },
        )
    }
}

@Composable
internal fun PinnedBar(content: @Composable () -> Unit) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(modifier = Modifier.fillMaxWidth().proToastFloor().background(colors.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        Box(Modifier.padding(horizontal = dimens.screenPadding, vertical = dimens.space12)) { content() }
    }
}

@Composable
private fun PlanLoading() {
    val dimens = ProExpenseTheme.dimensions
    val description = stringResource(R.string.plan_loading_cd)
    Column(
        modifier = Modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(dimens.space20),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.space12)) {
            Bone(dimens.planTile, dimens.planTile)
            Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                Bone(dimens.emptyIllustrationWidth, dimens.space24)
                Bone(dimens.planRingSize, dimens.space14)
            }
        }
        PlanCard {
            Row(
                modifier = Modifier.padding(dimens.space16),
                horizontalArrangement = Arrangement.spacedBy(dimens.space16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(dimens.planRingSize)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(ProExpenseTheme.colors.line),
                )
                Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                    Bone(dimens.planRingSize, dimens.space12)
                    Bone(dimens.emptyIllustrationWidth, dimens.space32)
                    Bone(dimens.emptyIllustrationWidth, dimens.space12)
                }
            }
        }
        Bone(dimens.planRingSize, dimens.space18)
        PlanCard {
            repeat(SKELETON_ROWS) { index ->
                if (index > 0) PlanDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(dimens.space14),
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Bone(dimens.space38, dimens.space38)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                        Bone(dimens.emptyIllustrationWidth, dimens.space14)
                        Bone(dimens.planRingSize, dimens.space12)
                    }
                    Bone(dimens.space44, dimens.space14)
                }
            }
        }
    }
}

private const val SKELETON_ROWS = 3

@Composable
private fun Bone(
    width: Dp,
    height: Dp,
) {
    Box(
        Modifier
            .width(width)
            .height(height)
            .clip(ProExpenseTheme.shapes.chip)
            .background(ProExpenseTheme.colors.line),
    )
}

@Preview(
    name = "Plan — event",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanEventPreview() {
    ProExpenseTheme { PlanDetailScreen(previewEventPage, PlanPageActions()) }
}

@Preview(
    name = "Plan — trip",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanTripPreview() {
    ProExpenseTheme { PlanDetailScreen(previewTripPage, PlanPageActions()) }
}

@Preview(
    name = "Plan — group",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanGroupPreview() {
    ProExpenseTheme { PlanDetailScreen(previewGroupPage, PlanPageActions()) }
}

@Preview(
    name = "Plan — closed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanClosedPreview() {
    ProExpenseTheme { PlanDetailScreen(previewClosedPage, PlanPageActions()) }
}

@Preview(
    name = "Plan — description",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanAboutPreview() {
    ProExpenseTheme { PlanDetailScreen(previewEventPage.copy(about = PREVIEW_ABOUT), PlanPageActions()) }
}

@Preview(
    name = "Plan — long description",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanAboutLongPreview() {
    ProExpenseTheme { PlanDetailScreen(previewTripPage.copy(about = PREVIEW_ABOUT_LONG), PlanPageActions()) }
}

@Preview(
    name = "Plan — closed, description",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanAboutClosedPreview() {
    ProExpenseTheme { PlanDetailScreen(previewClosedPage.copy(about = PREVIEW_ABOUT), PlanPageActions()) }
}

@Preview(
    name = "Plan — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun PlanLoadingPreview() {
    ProExpenseTheme { PlanDetailScreen(null, PlanPageActions()) }
}
