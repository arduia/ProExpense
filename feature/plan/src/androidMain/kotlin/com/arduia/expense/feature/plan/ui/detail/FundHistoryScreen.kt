package com.arduia.expense.feature.plan.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** REQ-PLN-5 R17 — the shared fund: what is left, and every put-in and payment behind it. */
data class FundHistoryUi(
    val left: String,
    val short: Boolean,
    val totals: String,
    val empty: Boolean,
    val rows: List<FundRowUi>,
)

sealed interface FundRowUi {
    data class PutIn(
        val entryId: String,
        val name: String,
        val date: String,
        val amount: String,
    ) : FundRowUi

    data class Paid(
        val expense: PlanExpenseUi,
    ) : FundRowUi
}

@Composable
fun FundHistoryScreen(
    state: FundHistoryUi,
    readOnly: Boolean,
    onBack: () -> Unit,
    onExpense: (recordId: String) -> Unit,
    onRemove: (FundRowUi.PutIn) -> Unit,
    onAddMoney: () -> Unit,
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
        ProFlatHeader(title = "", onBack = onBack)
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
            Text(
                text = stringResource(R.string.plan_fund_history_title),
                style = typography.heroGreeting,
                color = colors.onSurface,
            )
            PlanCard {
                Column(
                    modifier = Modifier.padding(dimens.space16),
                    verticalArrangement = Arrangement.spacedBy(dimens.space4),
                ) {
                    Text(
                        text = stringResource(R.string.plan_fund_history_left),
                        style = typography.caption,
                        color = colors.onSurfaceMuted,
                    )
                    FitAmount(
                        state.left,
                        typography.summaryAmount,
                        if (state.short) colors.danger else colors.onSurface,
                    )
                    Text(text = state.totals, style = typography.caption, color = colors.onSurfaceMuted)
                }
            }
            if (state.empty) {
                Text(
                    text = stringResource(R.string.plan_fund_history_hint),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            } else {
                PlanSection(title = stringResource(R.string.plan_section_history)) {
                    PlanCard {
                        state.rows.forEachIndexed { index, row ->
                            if (index > 0) PlanDivider()
                            when (row) {
                                is FundRowUi.Paid ->
                                    PlanExpenseRow(
                                        row.expense,
                                        onClick = { onExpense(row.expense.id) },
                                        modifier = Modifier.heightIn(min = paidRowMinHeight(readOnly)),
                                    )
                                is FundRowUi.PutIn -> PutInRow(row, readOnly, onRemove = { onRemove(row) })
                            }
                        }
                    }
                }
            }
            if (!state.empty && !readOnly) {
                Text(
                    text = stringResource(R.string.plan_fund_history_fix),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        if (!readOnly) {
            PinnedBar {
                ProButton(
                    text = stringResource(R.string.plan_fund_add_money),
                    onClick = onAddMoney,
                    modifier = Modifier.heightIn(min = dimens.pinnedButtonHeight),
                    size = ProButtonSize.Lg,
                    fillMaxWidth = true,
                    leading = { ProIcon(ProIconGlyph.Plus, null, tint = colors.onPrimary, size = dimens.iconInline) },
                )
            }
        }
    }
}

/** A paid row is as tall as a put-in row, which holds a full-size remove button until the plan closes. */
@Composable
private fun paidRowMinHeight(readOnly: Boolean): Dp {
    val dimens = ProExpenseTheme.dimensions
    return if (readOnly) 0.dp else dimens.touchTargetMin + dimens.rowPaddingV * 2
}

@Composable
private fun PutInRow(
    row: FundRowUi.PutIn,
    readOnly: Boolean,
    onRemove: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProAvatar(initial = row.name.take(1).uppercase())
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = typography.bodySemiBold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.plan_fund_row_put_in, row.date),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        Text(text = "+" + row.amount, style = typography.listAmount, color = colors.success)
        if (!readOnly) {
            ProIcon(
                glyph = ProIconGlyph.Trash,
                contentDescription = stringResource(R.string.plan_fund_remove_cd, row.amount, row.name),
                tint = colors.onSurfaceVariant,
                size = dimens.iconInline,
                modifier = Modifier.proIconClickable(onClick = onRemove),
            )
        }
    }
}

@Preview(
    name = "Fund history",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun FundHistoryPreview() {
    ProExpenseTheme { FundHistoryScreen(previewFundHistory, false, {}, {}, {}, {}) }
}

@Preview(
    name = "Fund history — empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun FundHistoryEmptyPreview() {
    ProExpenseTheme {
        FundHistoryScreen(FundHistoryUi("$0", false, "Nothing put in yet", true, emptyList()), false, {}, {}, {}, {})
    }
}
