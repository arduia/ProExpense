package com.arduia.expense.feature.plan.ui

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
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The "Archived plans (N)" row at the end of the All filter (PC5, PC7). */
@Composable
internal fun ArchivedRow(
    count: Int,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface)
                .proClickable(onClick = onClick, shape = shape)
                .proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProIcon(glyph = ProIconGlyph.Archive, contentDescription = null, tint = colors.onSurfaceMuted)
        Text(
            text = stringResource(R.string.plans_archived_title),
            style = ProExpenseTheme.typography.bodyMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(text = count.toString(), style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            size = dimens.iconInline,
        )
    }
}

/** Archived plans, each with Unarchive; tapping a row opens the plan (PC7). */
@Composable
fun ArchivedPlansList(
    plans: List<EventBudgetCardState>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onUnarchive: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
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
            title = stringResource(R.string.plans_archived_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.events_back),
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding, vertical = dimens.space16),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(BorderStroke(1.dp, colors.line), shape)
                        .background(colors.surface),
            ) {
                plans.forEachIndexed { index, plan ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .proClickable(onClick = { onOpen(plan.id) }, shape = shape)
                                .proListRowPadding(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = plan.title, style = typography.bodySemiBold, color = colors.onSurface)
                            Text(text = plan.dateRange, style = typography.caption, color = colors.onSurfaceMuted)
                        }
                        ProTextAction(
                            text = stringResource(R.string.plans_unarchive),
                            onClick = { onUnarchive(plan.id) },
                            style = typography.bodyMedium,
                            color = colors.primaryText,
                        )
                    }
                }
            }
        }
    }
}

@Preview(
    name = "Archived plans",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ArchivedPlansPreview() {
    ProExpenseTheme {
        ArchivedPlansList(previewEventList.take(2), onBack = {}, onOpen = {}, onUnarchive = {})
    }
}

@Preview(name = "Archived row", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 120, showBackground = true)
@Composable
private fun ArchivedRowPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) { ArchivedRow(count = 2, onClick = {}) }
    }
}
