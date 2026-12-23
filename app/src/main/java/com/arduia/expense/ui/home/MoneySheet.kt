package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.R
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.LedgerPersonLine
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.LedgerSummary
import com.arduia.expense.domain.LedgerTotal
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** People a sheet lists before "n more in See all" (REQ-HOME-4 R25). */
internal const val MONEY_SHEET_VISIBLE_PEOPLE = 3
private const val NAME_LINES = 2

/** Which sheet is open and what it shows; a null [summary] is still loading, never "None". */
data class MoneySheetState(
    val source: LedgerSource,
    val summary: LedgerSummary?,
    val nowMillis: Long,
)

interface MoneySheetActions {
    fun onSeeAll() = Unit

    fun onPerson(personKey: String) = Unit

    fun onAdd() = Unit

    fun onClose() = Unit
}

/** The Debt or Split sheet over Home: a short answer, with everything else one tap away. */
@Composable
internal fun MoneySheet(
    visible: Boolean,
    state: MoneySheetState,
    actions: MoneySheetActions,
    modifier: Modifier = Modifier,
) {
    val title = if (state.source == LedgerSource.LOAN) R.string.quick_access_debt else R.string.quick_access_split
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(title),
        onClose = actions::onClose,
        modifier = modifier,
        headerAction = {
            ProInlineTextAction(
                text = stringResource(R.string.home_see_all),
                onClick = actions::onSeeAll,
            )
        },
    ) {
        MoneySheetContent(state, actions)
    }
}

@Composable
internal fun MoneySheetContent(
    state: MoneySheetState,
    actions: MoneySheetActions,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val summary = state.summary
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("money_sheet")) {
        when {
            summary == null -> HomeCardPlaceholder(Modifier.testTag("money_sheet_loading"))
            summary.isEmpty -> MoneySheetEmpty(state.source)
            else -> {
                MoneySheetTotal(summary, state.source)
                MoneySheetPeople(summary.lines, state, actions::onPerson)
            }
        }
        val isLoan = state.source == LedgerSource.LOAN
        ProButton(
            text = stringResource(if (isLoan) R.string.shortcut_record_loan else R.string.money_split_bill),
            onClick = actions::onAdd,
            fillMaxWidth = true,
            modifier = Modifier.padding(top = dimens.space12).testTag("money_sheet_add"),
            leading = {
                ProIcon(
                    ProIconGlyph.Plus,
                    contentDescription = null,
                    tint = ProExpenseTheme.colors.onPrimaryWarm,
                    size = dimens.iconInline,
                )
            },
        )
    }
}

@Composable
private fun MoneySheetEmpty(source: LedgerSource) {
    val isLoan = source == LedgerSource.LOAN
    HomeCardEyebrow(stringResource(if (isLoan) R.string.money_open_loans else R.string.money_open_shares))
    HomeCardFigure(stringResource(R.string.money_none))
    HomeCardLine(stringResource(if (isLoan) R.string.money_none_loans else R.string.money_none_shares))
}

/** The home currency leads and the others follow in the line; they are never added together. */
@Composable
private fun MoneySheetTotal(
    summary: LedgerSummary,
    source: LedgerSource,
) {
    val owed = summary.owedToYou
    val owe = summary.youOwe
    val leading = owed.ifEmpty { owe }
    HomeCardEyebrow(stringResource(if (owed.isEmpty()) R.string.money_owe else R.string.money_owed))
    HomeCardFigure(leading.first().label())
    val others = leading.drop(1).takeIf { it.isNotEmpty() }?.let { stringResource(R.string.money_and, it.joined()) }
    val otherWay =
        when {
            owed.isEmpty() -> stringResource(R.string.money_owed_nothing)
            owe.isNotEmpty() -> stringResource(R.string.money_also_owe, owe.joined())
            source == LedgerSource.SPLIT ->
                pluralStringResource(R.plurals.money_from_bills, summary.openEntries, summary.openEntries)
            else -> stringResource(R.string.money_owe_nothing)
        }
    HomeCardLine(listOfNotNull(others, otherWay).joinToString(" · "))
}

private fun LedgerTotal.label(): String = homeMoney(cents, currencySymbol(currency.code))

private fun List<LedgerTotal>.joined(): String = joinToString(", ") { it.label() }

@Composable
private fun MoneySheetPeople(
    lines: List<LedgerPersonLine>,
    state: MoneySheetState,
    onPerson: (String) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val visible = lines.take(MONEY_SHEET_VISIBLE_PEOPLE)
    Column(modifier = Modifier.padding(top = dimens.space8)) {
        visible.forEachIndexed { index, line ->
            MoneySheetPerson(line, state, onClick = { onPerson(line.personKey) })
            if (index < visible.lastIndex) HorizontalDivider(color = ProExpenseTheme.colors.lineSoft)
        }
    }
    val more = lines.size - visible.size
    if (more > 0) HomeCardLine(pluralStringResource(R.plurals.money_more, more, more))
}

@Composable
private fun MoneySheetPerson(
    line: LedgerPersonLine,
    state: MoneySheetState,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val amount = homeMoney(line.openCents, currencySymbol(line.currency.code))
    val youOwe = line.direction == DebtDirection.I_OWE
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.searchField, role = Role.Button)
                .testTag("money_person_${line.personKey}_${line.direction}")
                .heightIn(min = dimens.touchTargetMin)
                .padding(vertical = dimens.space10),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProAvatar(initial = line.personName.take(1).uppercase())
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = line.personName,
                style = typography.bodyMedium,
                color = colors.onSurface,
                maxLines = NAME_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = personLine(line, state), style = typography.caption, color = colors.onSurfaceMuted)
        }
        Text(
            text = if (youOwe) stringResource(R.string.money_line_owe, amount) else amount,
            style = typography.listAmount,
            color = if (youOwe) colors.danger else colors.success,
        )
    }
}

@Composable
private fun personLine(
    line: LedgerPersonLine,
    state: MoneySheetState,
): String {
    val days = daysBetween(line.oldestAtEpochMillis, state.nowMillis)
    val borrowed = line.direction == DebtDirection.I_OWE
    return when {
        state.source == LedgerSource.SPLIT -> "${line.oldestTitle}, ${sheetDate(line.oldestAtEpochMillis, days)}"
        days == 0 -> stringResource(if (borrowed) R.string.money_borrowed_today else R.string.money_lent_today)
        borrowed -> pluralStringResource(R.plurals.money_borrowed_days, days, days)
        else -> pluralStringResource(R.plurals.money_lent_days, days, days)
    }
}

private class MoneySheetPreviewStates : PreviewParameterProvider<MoneySheetState> {
    override val values =
        sequenceOf(
            previewDebtSheet,
            previewDebtSheetBothWays,
            previewDebtSheetEmpty,
            previewSplitSheet,
            previewSplitSheetEmpty,
            previewDebtSheet.copy(summary = null),
        )
}

@Preview(
    name = "Debt and Split sheet, every state",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoneySheetPreview(
    @PreviewParameter(MoneySheetPreviewStates::class) state: MoneySheetState,
) {
    ProExpenseTheme { MoneySheet(visible = true, state = state, actions = object : MoneySheetActions {}) }
}
