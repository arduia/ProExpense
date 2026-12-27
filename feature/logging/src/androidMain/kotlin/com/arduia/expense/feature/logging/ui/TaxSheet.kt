package com.arduia.expense.feature.logging.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.R
import com.arduia.expense.feature.logging.TaxDraft
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProBottomSheet
import com.arduia.expense.ui.design.ProFigureSheetContent
import com.arduia.expense.ui.design.ProSheetAction
import com.arduia.expense.ui.design.ProSheetFigure
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

/** What the tax sheet starts from. */
data class TaxSheetStart(
    val paid: Money,
    /** The tax on the entry, or the one just taken off; null starts from [usualPercent]. */
    val tax: IncludedTax?,
    /** True when the entry has a tax, which the sheet can then remove. */
    val isExisting: Boolean,
    val usualPercent: TaxPercent?,
)

/** Enters the tax inside the amount paid, as a percent or an exact figure (REQ-LOG-2 R8, R9). */
@Composable
fun TaxSheetContent(
    start: TaxSheetStart,
    onDone: (tax: IncludedTax, newUsualPercent: TaxPercent?) -> Unit,
    onRemove: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialDraft: TaxDraft = TaxDraft.startingFrom(start.tax, start.usualPercent),
) {
    var draft by remember(start) { mutableStateOf(initialDraft) }
    val tax = draft.taxOf(start.paid)
    val newUsual = draft.newUsualPercent(start.usualPercent)
    ProFigureSheetContent(
        body = stringResource(R.string.tax_sheet_body, start.paid.label()),
        figure = taxFigure(draft, start.paid, tax),
        onRawChange = { raw ->
            draft = if (draft.isPercent) draft.copy(percentRaw = raw) else draft.copy(amountRaw = raw)
        },
        secondary =
            if (start.isExisting) {
                ProSheetAction(stringResource(R.string.tax_remove), onClick = onRemove)
            } else {
                ProSheetAction(stringResource(SharedR.string.sheet_cancel), onClick = onCancel)
            },
        primary =
            ProSheetAction(stringResource(SharedR.string.sheet_done), enabled = tax != null) {
                tax?.let { onDone(it, newUsual.takeIf { draft.useAsUsual }) }
            },
        modifier = modifier,
        choice = {
            SegmentedToggle(
                options = listOf(stringResource(R.string.amount_step), stringResource(R.string.tax_sheet_percent)),
                selectedIndex = if (draft.isPercent) 1 else 0,
                onSelected = { draft = draft.copy(isPercent = it == 1) },
                usePrimarySelection = true,
            )
        },
        option =
            newUsual?.let { percent ->
                {
                    UsualTaxSwitch(
                        percent = percent,
                        current = start.usualPercent,
                        checked = draft.useAsUsual,
                        onChange = { draft = draft.copy(useAsUsual = it) },
                    )
                }
            },
    )
}

@Composable
private fun taxFigure(
    draft: TaxDraft,
    paid: Money,
    tax: IncludedTax?,
): ProSheetFigure =
    if (draft.isPercent) {
        ProSheetFigure(
            raw = draft.percentRaw,
            suffix = "%",
            result = tax?.let { "= " + it.amountLabel(paid.currency.code) },
            error = stringResource(SharedR.string.percent_over_100).takeIf { draft.isPercentOver },
        )
    } else {
        ProSheetFigure(
            raw = draft.amountRaw,
            prefix = currencySymbol(paid.currency.code),
            error = stringResource(R.string.tax_sheet_over, paid.label()).takeIf { draft.isOver(paid) },
            maxFractionDigits = CurrencyCatalog.fractionDigitsFor(paid.currency.code),
        )
    }

@Composable
private fun UsualTaxSwitch(
    percent: TaxPercent,
    current: TaxPercent?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proSwitchRow(checked = checked, onCheckedChange = onChange)
                .heightIn(min = dimens.touchTargetMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.tax_use_as_usual, percent.label()),
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.tax_in_place_of, current?.label().orEmpty()),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        ProSwitch(checked = checked)
    }
}

private fun Money.label(): String = AmountInput.formatMoney(amount.valueInCents, currencySymbol(currency.code))

@Composable
private fun TaxSheetSample(draft: TaxDraft) {
    ProBottomSheet(title = stringResource(R.string.tax_sheet_title), onClose = {}) {
        TaxSheetContent(
            start = TaxSheetStart(Money(Amount(5400), CurrencyCode("USD")), null, false, TaxPercent(800)),
            onDone = { _, _ -> },
            onRemove = {},
            onCancel = {},
            initialDraft = draft,
        )
    }
}

@Preview(name = "Tax sheet — another percent", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun TaxSheetPercentPreview() {
    ProExpenseTheme { TaxSheetSample(TaxDraft(isPercent = true, percentRaw = "5")) }
}

@Preview(name = "Tax sheet — above the amount", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun TaxSheetOverPreview() {
    ProExpenseTheme { TaxSheetSample(TaxDraft(isPercent = false, amountRaw = "60")) }
}
