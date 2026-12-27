package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalDetailUiState
import com.arduia.expense.feature.history.ui.preview.JournalLinkedTagUi
import com.arduia.expense.feature.history.ui.preview.previewJournalDetail
import com.arduia.expense.feature.history.ui.preview.previewJournalDetailForeign
import com.arduia.expense.feature.history.ui.preview.previewJournalDetailIncome
import com.arduia.expense.feature.history.ui.preview.previewJournalDetailLinked
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRow
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFactCard
import com.arduia.expense.ui.design.ProFactRow
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderMenuButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.categoryIcon
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

/** Keeps rows readable on a tablet or in landscape. */
private val PageMaxWidth = 560.dp

/** The smallest the amount shrinks to, so 999,999,999.99 stays on one line on a small phone. */
private const val AMOUNT_MIN_DP = 28
private const val AMOUNT_STEP_DP = 0.5f

/** What can be done on an entry's page; [onEditNote] null fixes the note (REQ-HIS-3 R8). */
class JournalDetailActions(
    val onBack: () -> Unit = {},
    val onMenu: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onEditNote: (() -> Unit)? = {},
    val onLinkedTag: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/** One recorded entry: what was recorded, then Edit and Close (REQ-HIS-3). */
@Composable
fun JournalDetailScreen(
    state: JournalDetailUiState,
    actions: JournalDetailActions,
    modifier: Modifier = Modifier,
    // Null when the entry does not repeat.
    repeatLabel: String? = null,
    toast: ProToastData? = null,
    // The plan card of a plan expense (REQ-PLN-5 R14); it replaces the linked tag.
    partOfSlot: (@Composable () -> Unit)? = null,
    // Null is the plain "Back", for a detail opened from somewhere other than Journal.
    backContentDescription: String? = stringResource(R.string.journal_detail_back),
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()

    Box(modifier = modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
        ) {
            ProFlatHeader(
                title =
                    stringResource(
                        if (state.isIncome) R.string.journal_kind_income else R.string.journal_detail_expense_title,
                    ),
                onBack = actions.onBack,
                backContentDescription = backContentDescription,
                centerTitle = true,
                trailing = {
                    ProHeaderMenuButton(
                        onClick = actions.onMenu,
                        contentDescription = stringResource(R.string.journal_more_action),
                    )
                },
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalFadingEdge(scroll)
                            .verticalScroll(scroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .widthIn(max = PageMaxWidth)
                                .fillMaxWidth()
                                .padding(horizontal = dimens.screenPadding, vertical = dimens.space16),
                        verticalArrangement = Arrangement.spacedBy(dimens.space18),
                    ) {
                        AmountHero(state)
                        DetailFacts(state, repeatLabel, actions.onEditNote)
                        if (partOfSlot != null) {
                            partOfSlot()
                        } else if (state.linkedTag != null) {
                            LinkedTo(tag = state.linkedTag, onClick = actions.onLinkedTag)
                        }
                    }
                }
            }
            DetailBar(onEdit = actions.onEdit, onClose = actions.onBack)
        }
        ProToastHost(toast = toast, onDismiss = actions.onMessageShown)
    }
}

@Composable
private fun AmountHero(state: JournalDetailUiState) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val amountStyle = ProExpenseTheme.typography.displayAmount
    val density = LocalDensity.current
    // Sized in dp: the figure is already the largest on the page, and larger text must not cut it.
    val amountSize = with(density) { Dp(amountStyle.fontSize.value).toSp() }
    val minSize = with(density) { AMOUNT_MIN_DP.dp.toSp() }
    val stepSize = with(density) { AMOUNT_STEP_DP.dp.toSp() }
    val autoSize =
        remember(amountSize, minSize, stepSize) {
            TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = amountSize, stepSize = stepSize)
        }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        LogCategoryBadge(categoryId = state.categoryId, size = dimens.space44 + dimens.space8)
        BasicText(
            text = if (state.isIncome) "+${state.amountLabel}" else state.amountLabel,
            style =
                amountStyle.copy(
                    color = if (state.isIncome) colors.success else colors.onSurface,
                    lineHeight = amountSize,
                    textAlign = TextAlign.Center,
                ),
            autoSize = autoSize,
            maxLines = 1,
            softWrap = false,
            // The font's own line is half as tall again as its figures; the slot keeps their neighbours close.
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(amountStyle.fontSize.value.dp)
                    .wrapContentHeight(unbounded = true),
        )
        if (state.homeAmountLabel != null && state.rateLabel != null) {
            HomeLine(home = "≈ ${state.homeAmountLabel}", rate = state.rateLabel)
        }
    }
}

/** On one line while it fits; otherwise the rate takes its own, instead of breaking inside it. */
@Composable
private fun HomeLine(
    home: String,
    rate: String,
) {
    val style = ProExpenseTheme.typography.body
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val oneLine = "$home · $rate"
        val fits = measurer.measure(oneLine, style, maxLines = 1).size.width <= constraints.maxWidth
        Text(
            text = if (fits) oneLine else "$home\n$rate",
            style = style,
            color = ProExpenseTheme.colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DetailFacts(
    state: JournalDetailUiState,
    repeatLabel: String?,
    onEditNote: (() -> Unit)?,
) {
    val hasNote = state.note.isNotBlank()
    ProFactCard {
        ProFactRow(
            glyph = categoryIcon(state.categoryId),
            label = stringResource(R.string.journal_filter_category),
            value = state.categoryLabel,
            showDivider = false,
        )
        if (state.taxLabel != null) {
            ProFactRow(
                glyph = ProIconGlyph.Percent,
                label = stringResource(R.string.journal_tax_label),
                value = state.taxLabel,
            )
        }
        ProFactRow(
            glyph = ProIconGlyph.Calendar,
            label = stringResource(R.string.journal_date_label),
            value = state.dateTimeLabel,
        )
        if (hasNote) {
            ProFactRow(
                glyph = ProIconGlyph.Note,
                label = stringResource(R.string.journal_note_label),
                value = state.note,
                onClick = onEditNote,
                onClickLabel = stringResource(R.string.journal_edit_note),
            )
        } else if (onEditNote != null) {
            ProFactRow(
                glyph = ProIconGlyph.Note,
                label = null,
                value = stringResource(R.string.journal_add_note),
                onClick = onEditNote,
            )
        }
        if (repeatLabel != null) {
            ProFactRow(
                glyph = ProIconGlyph.Repeat,
                label = stringResource(R.string.journal_repeats_label),
                value = repeatLabel,
            )
        }
    }
}

@Composable
private fun DetailBar(
    onEdit: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        ProButtonRow(
            modifier =
                Modifier
                    .widthIn(max = PageMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = dimens.screenPadding, vertical = dimens.space16)
                    .proToastFloor(),
            spacing = dimens.space10,
        ) {
            ProButton(
                text = stringResource(R.string.journal_edit_action),
                onClick = onEdit,
                modifier = Modifier.background(colors.surface, ProExpenseTheme.shapes.buttonLg),
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                leading = {
                    ProIcon(
                        glyph = ProIconGlyph.Edit,
                        contentDescription = null,
                        tint = colors.onSurface,
                        size = dimens.space18,
                    )
                },
            )
            ProButton(
                text = stringResource(SharedR.string.close),
                onClick = onClose,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
            )
        }
    }
}

@Composable
private fun LinkedTo(
    tag: JournalLinkedTagUi,
    onClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space10)) {
        Text(
            text = stringResource(R.string.journal_linked_to_label),
            style = ProExpenseTheme.typography.sectionHead,
            color = ProExpenseTheme.colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        LinkedTagCard(tag = tag, onClick = onClick)
    }
}

@Composable
private fun LinkedTagCard(
    tag: JournalLinkedTagUi,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val meta = if (tag.loanId != null) stringResource(R.string.journal_linked_loan, tag.meta) else tag.meta

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface)
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.card)
                .proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.iconBadge)
                    .clip(CircleShape)
                    .background(colors.tagTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = ProIconGlyph.At,
                contentDescription = null,
                tint = colors.tag,
                size = dimens.iconInline,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = tag.title, style = typography.bodySemiBold, color = colors.onSurface)
            Text(
                text = meta,
                style = typography.caption,
                color = colors.onSurfaceMuted,
                modifier = Modifier.padding(top = dimens.space2),
            )
        }
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            size = dimens.iconInline,
        )
    }
}

@Composable
private fun PreviewPage(
    state: JournalDetailUiState,
    darkTheme: Boolean = false,
    repeatLabel: String? = null,
    message: String? = null,
) {
    ProExpenseTheme(darkTheme = darkTheme) {
        JournalDetailScreen(
            state = state,
            actions = JournalDetailActions(),
            repeatLabel = repeatLabel,
            toast = if (message == null) null else remember(message) { ProToastData(ProToastKind.Problem, message) },
        )
    }
}

@Preview(
    name = "Expense detail — ordinary",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun JournalDetailPreview() = PreviewPage(previewJournalDetail)

@Preview(
    name = "Expense detail — ordinary (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun JournalDetailDarkPreview() = PreviewPage(previewJournalDetail, darkTheme = true)

@Preview(
    name = "Expense detail — foreign currency",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun JournalDetailForeignPreview() = PreviewPage(previewJournalDetailForeign)

@Preview(
    name = "Expense detail — no note",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun JournalDetailNoNotePreview() = PreviewPage(previewJournalDetail.copy(note = ""))

@Preview(
    name = "Expense detail — income",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun JournalDetailIncomePreview() = PreviewPage(previewJournalDetailIncome)

@Preview(
    name = "Expense detail — linked to a loan",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun JournalDetailLinkedPreview() = PreviewPage(previewJournalDetailLinked)

@Preview(
    name = "Expense detail — repeating, delete not done",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun JournalDetailMessagePreview() =
    PreviewPage(
        previewJournalDetail,
        repeatLabel = "Monthly · Next: Jun 1",
        message = stringResource(R.string.journal_delete_expense_failed),
    )
