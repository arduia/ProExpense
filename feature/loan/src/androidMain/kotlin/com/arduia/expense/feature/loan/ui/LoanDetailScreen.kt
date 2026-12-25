package com.arduia.expense.feature.loan.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.preview.LoanDetailUiState
import com.arduia.expense.feature.loan.ui.preview.LoanSide
import com.arduia.expense.feature.loan.ui.preview.previewLoanLentDetail
import com.arduia.expense.feature.loan.ui.preview.previewLoanOweDetail
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRow
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderMenuButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun LoanDetailScreen(
    state: LoanDetailUiState,
    onBack: () -> Unit,
    onMore: () -> Unit,
    onEdit: () -> Unit,
    onMarkSettled: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    backLabel: String = stringResource(R.string.loan_detail_back),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = "",
            onBack = onBack,
            backContentDescription = backLabel,
            trailing = {
                ProHeaderMenuButton(onClick = onMore, contentDescription = stringResource(R.string.loan_more_action))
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
            LoanDetailHeader(state)

            LoanFieldsCard(state)

            if (state.note != null) {
                LoanNoteCard(note = state.note)
            }

            if (state.linkedExpense != null) {
                LoanLinkedExpenseSection(state)
            }
        }

        ProButtonRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimens.screenPadding)
                    .padding(bottom = dimens.space18),
            spacing = dimens.space12,
        ) {
            ProButton(
                text = stringResource(R.string.loan_edit),
                onClick = onEdit,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
            )
            if (state.settled) {
                ProButton(
                    text = stringResource(R.string.loan_close),
                    onClick = onClose,
                    variant = ProButtonVariant.Secondary,
                    size = ProButtonSize.Lg,
                    fillMaxWidth = true,
                )
            } else {
                ProButton(
                    text = stringResource(R.string.loan_mark_as_settled),
                    onClick = onMarkSettled,
                    variant =
                        if (state.side == LoanSide.Lent) {
                            ProButtonVariant.Success
                        } else {
                            ProButtonVariant.Danger
                        },
                    size = ProButtonSize.Lg,
                    fillMaxWidth = true,
                    leading = {
                        ProIcon(
                            glyph = ProIconGlyph.Check,
                            contentDescription = null,
                            tint = colors.onPrimaryWarm,
                            size = dimens.iconInline,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun LoanDetailHeader(state: LoanDetailUiState) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val accent = if (state.side == LoanSide.Lent) colors.success else colors.danger
    val eyebrow =
        if (state.side == LoanSide.Lent) {
            stringResource(R.string.loan_you_lent)
        } else {
            stringResource(R.string.loan_you_owe_caps)
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        LoanAvatar(
            initial = state.initial,
            tint = accent,
            background = if (state.side == LoanSide.Lent) colors.successTint else colors.dangerTint,
            size = dimens.space44 + dimens.space24,
        )
        Text(
            text = state.name,
            style = typography.profileScreenTitle,
            color = colors.onSurface,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Text(
            text = eyebrow,
            style = typography.eyebrow,
            color = accent,
            textAlign = TextAlign.Center,
        )
        Text(
            text = state.amountLabel,
            style = typography.displayAmount,
            color = accent,
        )
    }
}

@Composable
private fun LoanFieldsCard(state: LoanDetailUiState) {
    val colors = ProExpenseTheme.colors

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface),
    ) {
        LoanFieldRow(
            label = stringResource(R.string.loan_date_recorded),
            value = state.dateRecordedLabel,
        )
        LoanFieldDivider()
        LoanFieldRow(
            label = stringResource(R.string.loan_due_date),
            value = state.dueLabel,
        )
        LoanFieldDivider()
        LoanFieldRow(
            label = stringResource(R.string.loan_status),
            value = state.statusLabel,
        )
    }
}

@Composable
private fun LoanFieldRow(
    label: String,
    value: String,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.cardPadding, vertical = dimens.space14),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = typography.body,
            color = colors.onSurfaceMuted,
        )
        Text(
            text = value,
            style = typography.bodyMedium,
            color = colors.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LoanFieldDivider() {
    val colors = ProExpenseTheme.colors
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.lineSoft),
    )
}

@Composable
private fun LoanNoteCard(note: String) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface)
                .padding(dimens.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Note,
            contentDescription = null,
            tint = colors.muted,
            size = dimens.iconNav,
        )
        Text(
            text = note,
            style = typography.body.copy(fontStyle = FontStyle.Italic),
            color = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LoanLinkedExpenseSection(state: LoanDetailUiState) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val expense = state.linkedExpense ?: return

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        Text(
            text = stringResource(R.string.loan_linked_expense),
            style = typography.eyebrow,
            color = colors.onSurfaceVariant,
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(ProExpenseTheme.shapes.card)
                    .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                    .background(colors.surface)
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
                    text = stringResource(R.string.loan_reference_only),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(top = dimens.space2),
                )
            }
            Text(
                text = expense.amountLabel,
                style = typography.listAmount,
                color = colors.onSurface,
            )
        }
    }
}

@Preview(
    name = "Loan detail — lent",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanDetailLentPreview() {
    ProExpenseTheme {
        LoanDetailScreen(
            state = previewLoanLentDetail,
            onBack = {},
            onMore = {},
            onEdit = {},
            onMarkSettled = {},
            onClose = {},
        )
    }
}

@Preview(
    name = "Loan detail — owe",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanDetailOwePreview() {
    ProExpenseTheme {
        LoanDetailScreen(
            state = previewLoanOweDetail,
            onBack = {},
            onMore = {},
            onEdit = {},
            onMarkSettled = {},
            onClose = {},
        )
    }
}

@Preview(
    name = "Loan detail — settled",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanDetailSettledPreview() {
    ProExpenseTheme {
        LoanDetailScreen(
            state = previewLoanLentDetail.copy(settled = true, statusLabel = "Settled"),
            onBack = {},
            onMore = {},
            onEdit = {},
            onMarkSettled = {},
            onClose = {},
        )
    }
}
