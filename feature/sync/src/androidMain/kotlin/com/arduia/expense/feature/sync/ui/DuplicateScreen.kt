package com.arduia.expense.feature.sync.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.data.DuplicateEntry
import com.arduia.expense.data.DuplicatePair
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.sync.DuplicateUiState
import com.arduia.expense.feature.sync.R
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRow
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInfoPill
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.design.ProLoadingRing
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.categoryIcon
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.expenseCategoryLabel
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import java.util.Date

class DuplicateActions(
    val onBack: () -> Unit = {},
    val onKeepBoth: (DuplicatePair) -> Unit = {},
    val onKeepOne: (DuplicatePair) -> Unit = {},
)

/** "Same expense?": two look-alike entries from two phones, and the user's word on them (REQ-SYNC-3 R17). */
@Composable
fun DuplicateScreen(
    state: DuplicateUiState,
    actions: DuplicateActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(title = stringResource(R.string.same_title), onBack = actions.onBack)
        when (state) {
            DuplicateUiState.Loading -> Centred { LoadingPairs() }
            DuplicateUiState.Nothing ->
                Centred {
                    ProMessageState(
                        glyph = ProIconGlyph.Check,
                        title = stringResource(R.string.same_nothing),
                        body = stringResource(R.string.same_nothing_line),
                    )
                }
            is DuplicateUiState.Asking -> {
                PairBody(state, Modifier.weight(1f))
                AnswerButtons(state, actions)
            }
        }
    }
}

@Composable
private fun Centred(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = ABOVE_CENTRE),
    ) {
        Box(Modifier.verticalScroll(rememberScrollState())) { content() }
    }
}

@Composable
private fun LoadingPairs() {
    val spoken = stringResource(R.string.same_loading)
    ProLoadingRing(Modifier.semantics { contentDescription = spoken })
}

@Composable
private fun PairBody(
    state: DuplicateUiState.Asking,
    modifier: Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val colors = ProExpenseTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.screenPadding, vertical = dimens.space18),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Text(
            text = stringResource(R.string.same_count, state.left),
            style = typography.bodyMedium,
            color = colors.onSurfaceMuted,
        )
        DuplicateEntryCard(state.pair.earlier, state.categoryOf(state.pair.earlier), isStaying = true)
        DuplicateEntryCard(state.pair.later, state.categoryOf(state.pair.later), isStaying = false)
        Text(stringResource(R.string.same_note), style = typography.body, color = colors.onSurfaceMuted)
    }
}

@Composable
private fun DuplicateEntryCard(
    entry: DuplicateEntry,
    category: Category?,
    isStaying: Boolean,
) {
    val dimens = ProExpenseTheme.dimensions
    val record = entry.record
    val money = record.money
    val amount = AmountInput.formatMoney(money.amount.valueInCents, currencySymbol(money.currency.code))
    // Beside the lines it would squeeze them; the amount itself is never cut.
    val isAmountBelow = LocalDensity.current.fontScale > LARGE_TEXT || amount.length > LONG_AMOUNT
    ProCard(modifier = Modifier.fillMaxWidth(), padding = dimens.space14) {
        Row(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            ProGlyphTile(categoryIcon(category?.iconId?.takeIf { it.isNotBlank() } ?: record.categoryId.value))
            Column(Modifier.weight(1f)) {
                EntryLines(entry, category?.name ?: expenseCategoryLabel(record.categoryId.value))
                if (isAmountBelow) AmountText(amount)
                if (isStaying) {
                    ProInfoPill(
                        text = stringResource(R.string.same_stays),
                        tone = ProInfoPillTone.Info,
                        modifier = Modifier.padding(top = dimens.space6),
                    )
                }
            }
            if (!isAmountBelow) AmountText(amount)
        }
    }
}

@Composable
private fun AmountText(amount: String) {
    Text(amount, style = ProExpenseTheme.typography.listAmount, color = ProExpenseTheme.colors.onSurface)
}

@Composable
private fun EntryLines(
    entry: DuplicateEntry,
    categoryName: String,
) {
    val typography = ProExpenseTheme.typography
    val muted = ProExpenseTheme.colors.onSurfaceMuted
    val context = LocalContext.current
    val at = entry.record.recordedAtEpochMillis
    val time = DateFormat.getTimeFormat(context).format(Date(at))
    val date = stringResource(R.string.drive_time_day, syncDay(at), time)
    val note = entry.record.note?.takeIf { it.isNotBlank() }
    Text(
        text = note ?: categoryName,
        style = typography.bodySemiBold,
        color = ProExpenseTheme.colors.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Text(if (note == null) date else "$categoryName · $date", style = typography.caption, color = muted)
    Text(phoneLine(entry), style = typography.caption, color = muted)
}

@Composable
private fun phoneLine(entry: DuplicateEntry): String {
    val name = entry.phoneName
    return when {
        name != null && entry.isThisPhone -> stringResource(R.string.same_added_on_this, name)
        name != null -> stringResource(R.string.same_added_on, name)
        entry.isThisPhone -> stringResource(R.string.same_added_here)
        else -> stringResource(R.string.same_added_elsewhere)
    }
}

/** Always on screen, whatever the text size; the message with Undo sits above them. */
@Composable
private fun AnswerButtons(
    state: DuplicateUiState.Asking,
    actions: DuplicateActions,
) {
    val dimens = ProExpenseTheme.dimensions
    ProButtonRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .proToastFloor()
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space8, bottom = dimens.space24),
    ) {
        ProButton(
            text = stringResource(R.string.same_keep_both),
            onClick = { actions.onKeepBoth(state.pair) },
            variant = ProButtonVariant.Secondary,
            size = ProButtonSize.Lg,
            enabled = !state.isAnswering,
            fillMaxWidth = true,
            modifier = Modifier.testTag("same-both"),
        )
        ProButton(
            text = stringResource(R.string.same_keep_one),
            onClick = { actions.onKeepOne(state.pair) },
            size = ProButtonSize.Lg,
            enabled = !state.isAnswering,
            fillMaxWidth = true,
            modifier = Modifier.testTag("same-one"),
        )
    }
}

private const val ABOVE_CENTRE = -0.27f
private const val LARGE_TEXT = 1.3f
private const val LONG_AMOUNT = 12

private class DuplicatePreviewStates : PreviewParameterProvider<DuplicateUiState> {
    private fun entry(
        id: String,
        minutes: Int,
        phone: String?,
        isThisPhone: Boolean,
    ): DuplicateEntry {
        val money = Money(Amount(1_250), CurrencyCode("USD"))
        val at = System.currentTimeMillis() + minutes * 60_000L
        val record =
            FinanceRecord(RecordId(id), money, money, CategoryId("transport"), RecordType.EXPENSE, "Taxi home", at)
        return DuplicateEntry(record, phone, isThisPhone)
    }

    private val pair = DuplicatePair(entry("a", 0, "Pixel 9", true), entry("b", 15, "Galaxy A54", false))

    override val values =
        sequenceOf(
            DuplicateUiState.Loading,
            DuplicateUiState.Asking(pair, left = 3),
            DuplicateUiState.Asking(pair, left = 3, isAnswering = true),
            DuplicateUiState.Asking(pair.copy(later = entry("b", 15, null, false)), left = 1),
            DuplicateUiState.Nothing,
        )
}

@Preview(
    name = "Same expense? — every state",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun DuplicateScreenPreview(
    @PreviewParameter(DuplicatePreviewStates::class) state: DuplicateUiState,
) {
    ProExpenseTheme { DuplicateScreen(state, DuplicateActions()) }
}
