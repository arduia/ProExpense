package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProCheckMark
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** "More → Clear data": what is on this phone, nothing ticked beforehand (REQ-MORE-5 R1, R2). */
@Composable
fun ClearChooseScreen(
    state: ClearDataState,
    onToggle: (DataKind) -> Unit,
    onReview: () -> Unit,
    onStartOver: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val amounts = state.amounts
    val kinds = DataKind.entries.filter { amounts == null || amounts[it] > 0 }
    DataPage(
        modifier = modifier,
        header = {
            ProFlatHeader(
                title = stringResource(R.string.clear_title),
                eyebrow = stringResource(R.string.more_back),
                onBack = onBack,
                backContentDescription = stringResource(R.string.more_back),
            )
        },
        footer =
            if (kinds.isEmpty()) {
                null
            } else {
                {
                    PageButton(
                        text = stringResource(R.string.clear_review),
                        onClick = onReview,
                        enabled = state.kinds.isNotEmpty(),
                    )
                }
            },
    ) {
        StartOverCard(state.isNothingRecorded, enabled = amounts != null, onClick = onStartOver)
        if (kinds.isEmpty()) {
            ProMessageState(
                glyph = ProIconGlyph.Note,
                title = stringResource(R.string.clear_empty_title),
                body = stringResource(R.string.clear_empty_line),
            )
        } else {
            PageLabel(stringResource(R.string.clear_choose))
            kinds.forEach { kind ->
                if (amounts == null) {
                    LoadingCard(kind)
                } else {
                    ChoiceCard(kind, amounts, isChosen = kind in state.kinds, onToggle = { onToggle(kind) })
                }
            }
        }
    }
}

@Composable
private fun StartOverCard(
    isNothingRecorded: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val line = if (isNothingRecorded) R.string.clear_start_over_line_empty else R.string.clear_start_over_line
    ProCard(padding = 0.dp, onClick = if (enabled) onClick else null, modifier = Modifier.testTag("clear-start-over")) {
        InfoRow(
            title = stringResource(R.string.clear_start_over),
            line = stringResource(line),
            leading = { ProGlyphTile(ProIconGlyph.Refresh) },
            trailing = {
                ProIcon(
                    glyph = ProIconGlyph.ChevronRight,
                    contentDescription = null,
                    tint = ProExpenseTheme.colors.onSurfaceMuted,
                    size = ProExpenseTheme.dimensions.iconFact,
                )
            },
        )
    }
}

@Composable
private fun ChoiceCard(
    kind: DataKind,
    amounts: DataAmounts,
    isChosen: Boolean,
    onToggle: () -> Unit,
) {
    ProCard(padding = 0.dp) {
        InfoRow(
            title = stringResource(kind.title),
            line = amounts.lineOf(kind),
            trailing = { ProCheckMark(if (isChosen) ToggleableState.On else ToggleableState.Off) },
            modifier =
                Modifier
                    .testTag("clear-${kind.name}")
                    .toggleable(value = isChosen, role = Role.Checkbox, onValueChange = { onToggle() }),
        )
    }
}

/** The amounts are being counted; "nothing recorded" is not said before they are known. */
@Composable
private fun LoadingCard(kind: DataKind) {
    val dimens = ProExpenseTheme.dimensions
    ProCard(padding = 0.dp) {
        InfoRow(
            title = stringResource(kind.title),
            below = {
                Box(contentAlignment = Alignment.CenterStart) {
                    // As high as the line it stands for, so nothing moves when it arrives.
                    Text("", style = ProExpenseTheme.typography.caption)
                    Box(
                        Modifier
                            .width(dimens.space44 * BAR_WIDTHS[kind.ordinal % BAR_WIDTHS.size])
                            .height(dimens.space10)
                            .alpha(BAR_ALPHA)
                            .background(ProExpenseTheme.colors.lineStrong, ProExpenseTheme.shapes.checkbox),
                    )
                }
            },
            trailing = {
                ProCheckMark(ToggleableState.Off, Modifier.alpha(ProExpenseTheme.motion.disabledOpacity))
            },
        )
    }
}

private val BAR_WIDTHS = listOf(3.4f, 1.4f, 3f, 1.4f, 2.5f)
private const val BAR_ALPHA = 0.7f

private class ChoosePreviewStates : PreviewParameterProvider<ClearDataState> {
    private val ticked = previewClear(ClearStep.CHOOSE)
    override val values =
        sequenceOf(
            ticked,
            ticked.copy(chosen = emptySet()),
            ticked.copy(amounts = null),
            ticked.copy(amounts = DataAmounts()),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearChoosePreview(
    @PreviewParameter(ChoosePreviewStates::class) state: ClearDataState,
) {
    ProExpenseTheme { ClearChooseScreen(state, onToggle = {}, onReview = {}, onStartOver = {}, onBack = {}) }
}
