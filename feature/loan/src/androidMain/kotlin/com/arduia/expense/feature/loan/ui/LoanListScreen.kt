package com.arduia.expense.feature.loan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.preview.LoanListUiState
import com.arduia.expense.feature.loan.ui.preview.LoanRecordUi
import com.arduia.expense.feature.loan.ui.preview.LoanSide
import com.arduia.expense.feature.loan.ui.preview.previewLoanLent
import com.arduia.expense.feature.loan.ui.preview.previewLoanLoading
import com.arduia.expense.feature.loan.ui.preview.previewLoanNone
import com.arduia.expense.feature.loan.ui.preview.previewLoanOwe
import com.arduia.expense.feature.loan.ui.preview.previewLoanSettled
import com.arduia.expense.ui.design.EmptyStateContent
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderAddButton
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.centeredGlyph

const val LOAN_LIST_TAG = "loan_list"
const val LOAN_EMPTY_TAG = "loan_empty"

@Composable
fun LoanListScreen(
    state: LoanListUiState,
    onSideSelected: (LoanSide) -> Unit,
    onAddRecord: () -> Unit,
    onRecordClick: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .testTag(LOAN_LIST_TAG)
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.loan_title),
            eyebrow = stringResource(R.string.loan_eyebrow),
            onBack = onBack,
            trailing = { ProHeaderAddButton(text = stringResource(R.string.loan_add_title), onClick = onAddRecord) },
            content = {
                SegmentedToggle(
                    options =
                        listOf(
                            stringResource(R.string.loan_tab_lent),
                            stringResource(R.string.loan_tab_owe),
                        ),
                    selectedIndex = if (state.side == LoanSide.Lent) 0 else 1,
                    onSelected = { index ->
                        onSideSelected(if (index == 0) LoanSide.Lent else LoanSide.Owe)
                    },
                    usePrimarySelection = true,
                    modifier = Modifier.padding(top = dimens.space16),
                )
            },
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space16, bottom = dimens.space24),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            // Loans load asynchronously after first composition — without this check, the summary
            // card would briefly show "$0 · 0 active" before real data has had a chance to load.
            if (!state.isLoading && state.hasNone) {
                LoanSideEmpty(side = state.side, onAddRecord = onAddRecord)
            } else if (!state.isLoading) {
                LoanRecords(state = state, onRecordClick = onRecordClick)
            }
        }
    }
}

@Composable
private fun LoanRecords(
    state: LoanListUiState,
    onRecordClick: (String) -> Unit,
) {
    LoanSummaryCard(state = state)

    if (state.active.isNotEmpty()) {
        LoanSection(label = stringResource(R.string.loan_section_active)) {
            LoanRecordGroup(
                records = state.active,
                side = state.side,
                onRecordClick = onRecordClick,
            )
        }
    }

    if (state.settled.isNotEmpty()) {
        LoanSection(label = stringResource(R.string.loan_section_settled)) {
            LoanRecordGroup(
                records = state.settled,
                side = state.side,
                onRecordClick = onRecordClick,
            )
        }
    }
}

/** Only this side is empty, so it speaks of this side alone (REQ-LOAN-1 R13). */
@Composable
private fun LoanSideEmpty(
    side: LoanSide,
    onAddRecord: () -> Unit,
) {
    EmptyStateContent(
        title = stringResource(if (side == LoanSide.Lent) R.string.loan_none_lent else R.string.loan_none_owe),
        subtitle = stringResource(R.string.loan_none_line),
        actionLabel = stringResource(R.string.loan_add_title),
        onActionClick = onAddRecord,
        modifier = Modifier.fillMaxWidth().testTag(LOAN_EMPTY_TAG).padding(top = ProExpenseTheme.dimensions.space32),
    )
}

@Composable
private fun LoanSummaryCard(
    state: LoanListUiState,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val accent = if (state.side == LoanSide.Lent) colors.success else colors.danger
    val eyebrow =
        if (state.side == LoanSide.Lent) {
            stringResource(R.string.loan_youre_owed)
        } else {
            stringResource(R.string.loan_you_owe)
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface)
                .padding(dimens.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            Text(text = eyebrow, style = typography.eyebrow, color = colors.onSurfaceMuted)
            Text(
                text = state.netLabel,
                style = typography.summaryAmount,
                color = accent,
            )
        }
        Text(
            text =
                androidx.compose.ui.res.pluralStringResource(
                    R.plurals.loan_active_count,
                    state.activeCount,
                    state.activeCount,
                ),
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun LoanSection(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        Text(text = label, style = typography.eyebrow, color = colors.onSurfaceVariant)
        content()
    }
}

@Composable
private fun LoanRecordGroup(
    records: List<LoanRecordUi>,
    side: LoanSide,
    onRecordClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface),
    ) {
        records.forEachIndexed { index, record ->
            if (index > 0) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.lineSoft),
                )
            }
            LoanRecordRow(
                record = record,
                side = side,
                onClick = { onRecordClick(record.id) },
            )
        }
    }
}

@Composable
private fun LoanRecordRow(
    record: LoanRecordUi,
    side: LoanSide,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val accent = if (side == LoanSide.Lent) colors.success else colors.danger
    val rowAlpha = if (record.settled) 0.5f else 1f
    val meta =
        if (record.subtitle != null) {
            "${record.dateLabel} · ${record.subtitle}"
        } else {
            record.dateLabel
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .alpha(rowAlpha)
                .proClickable(onClick = onClick, shape = androidx.compose.ui.graphics.RectangleShape)
                .proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        LoanAvatar(
            initial = record.initial,
            tint = if (record.settled) colors.onSurfaceMuted else accent,
            background =
                when {
                    record.settled -> colors.paperAlt
                    side == LoanSide.Lent -> colors.successTint
                    else -> colors.dangerTint
                },
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.name,
                style = typography.bodySemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    if (record.settled) {
                        stringResource(R.string.loan_settled_meta, record.dateLabel)
                    } else {
                        meta
                    },
                style = typography.caption,
                color = colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = dimens.space2),
            )
        }
        if (record.settled) {
            Text(
                text = stringResource(R.string.loan_settled_chip),
                style = typography.eyebrow,
                color = colors.onSurfaceMuted,
                modifier =
                    Modifier
                        .border(BorderStroke(1.dp, colors.lineStrong), ProExpenseTheme.shapes.chip)
                        .padding(horizontal = dimens.space10, vertical = dimens.space4),
            )
        } else {
            Text(
                text = record.amountLabel,
                style = typography.listAmount,
                color = accent,
            )
        }
    }
}

@Composable
internal fun LoanAvatar(
    initial: String,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = ProExpenseTheme.dimensions.iconBadge,
) {
    val typography = ProExpenseTheme.typography
    Box(
        modifier =
            modifier
                .size(size)
                .clip(CircleShape)
                .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = typography.bodySemiBold.centeredGlyph(),
            color = tint,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(
    name = "Loan — I Lent",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanListLentPreview() {
    ProExpenseTheme {
        LoanListScreen(
            state = previewLoanLent,
            onSideSelected = {},
            onAddRecord = {},
            onRecordClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Loan — I Lent (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanListLentDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        LoanListScreen(
            state = previewLoanLent,
            onSideSelected = {},
            onAddRecord = {},
            onRecordClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Loan — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanListLoadingPreview() {
    ProExpenseTheme {
        LoanListScreen(
            state = previewLoanLoading,
            onSideSelected = {},
            onAddRecord = {},
            onRecordClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Loan — I Owe",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanListOwePreview() {
    ProExpenseTheme {
        LoanListScreen(
            state = previewLoanOwe,
            onSideSelected = {},
            onAddRecord = {},
            onRecordClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Loan — settled only",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanListSettledPreview() {
    ProExpenseTheme {
        LoanListScreen(
            state = previewLoanSettled,
            onSideSelected = {},
            onAddRecord = {},
            onRecordClick = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Loans — nothing on this side",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanListNonePreview() {
    ProExpenseTheme {
        LoanListScreen(previewLoanNone, onSideSelected = {}, onAddRecord = {}, onRecordClick = {}, onBack = {})
    }
}
