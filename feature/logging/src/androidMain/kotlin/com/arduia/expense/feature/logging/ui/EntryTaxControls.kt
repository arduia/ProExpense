package com.arduia.expense.feature.logging.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.EntryTax
import com.arduia.expense.feature.logging.R
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DetailFieldCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTaxChip
import com.arduia.expense.ui.design.ProTaxChipState
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The tax on the amount step (REQ-LOG-2 R7); nothing when the entry has none and none is offered. */
@Composable
internal fun EntryTaxChip(
    tax: EntryTax,
    currencyCode: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state =
        when (tax) {
            EntryTax.None -> return
            is EntryTax.Waiting -> ProTaxChipState.Waiting
            is EntryTax.Offered -> ProTaxChipState.Offered
            is EntryTax.Included -> ProTaxChipState.Chosen
            is EntryTax.OverAmount -> ProTaxChipState.Problem
        }
    val figure =
        when (tax) {
            is EntryTax.Waiting -> tax.percent.label()
            is EntryTax.Offered -> tax.tax.percent?.label() ?: tax.tax.amountLabel(currencyCode)
            is EntryTax.Included -> tax.tax.amountLabel(currencyCode)
            else -> ""
        }
    val isOver = state == ProTaxChipState.Problem
    ProTaxChip(
        text = if (isOver) stringResource(R.string.tax_chip_over) else stringResource(R.string.tax_chip, figure),
        state = state,
        checked = state == ProTaxChipState.Chosen || isOver || (tax as? EntryTax.Waiting)?.entered == true,
        description =
            if (isOver) {
                stringResource(R.string.tax_over_amount)
            } else {
                stringResource(R.string.tax_chip_description, figure)
            },
        onToggle = onToggle,
        modifier = modifier,
    )
}

/** The tax on Details, in the form of the date row below it (REQ-LOG-2 R8). */
@Composable
internal fun EntryTaxField(
    tax: EntryTax,
    currencyCode: String,
    usualPercent: TaxPercent?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entered =
        when (tax) {
            EntryTax.None -> return
            is EntryTax.Offered -> null
            is EntryTax.Waiting -> IncludedTax(Amount.ZERO, tax.percent).takeIf { tax.entered }
            is EntryTax.Included -> tax.tax
            is EntryTax.OverAmount -> tax.tax
        }
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isOver = tax is EntryTax.OverAmount
    DetailFieldCard(
        modifier = modifier,
        onClick = onClick,
        borderColor = if (isOver) colors.danger else null,
        leading = {
            ProIcon(
                glyph = ProIconGlyph.Percent,
                contentDescription = null,
                tint = if (isOver) colors.danger else colors.muted,
                size = dimens.iconNav,
            )
        },
        trailing = {
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                size = dimens.iconInline,
            )
        },
    ) {
        Column {
            Text(
                text =
                    if (entered == null) {
                        stringResource(R.string.tax_add)
                    } else {
                        stringResource(R.string.tax_row, entered.amountLabel(currencyCode))
                    },
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            Text(
                text = if (isOver) stringResource(R.string.tax_over_amount) else taxKind(entered, usualPercent),
                style = typography.caption,
                color = if (isOver) colors.danger else colors.onSurfaceMuted,
                modifier = Modifier.padding(top = dimens.space2),
            )
        }
    }
}

@Composable
private fun taxKind(
    entered: IncludedTax?,
    usualPercent: TaxPercent?,
): String {
    val percent = entered?.percent
    return when {
        entered == null -> stringResource(R.string.tax_optional)
        percent == null -> stringResource(R.string.tax_row_exact)
        percent == usualPercent -> stringResource(R.string.tax_row_usual, percent.label())
        else -> percent.label()
    }
}

internal fun TaxPercent.label(): String = "$this%"

internal fun IncludedTax.amountLabel(currencyCode: String): String =
    AmountInput.formatMoney(amount.valueInCents, currencySymbol(currencyCode))

private val previewPercentTax = IncludedTax(Amount(400), TaxPercent(800))
private val previewExactTax = IncludedTax(Amount(375))

@Composable
private fun EntryTaxSamples() {
    val taxes =
        listOf(
            EntryTax.Waiting(TaxPercent(800), entered = false),
            EntryTax.Offered(previewPercentTax),
            EntryTax.Included(previewPercentTax),
            EntryTax.Included(previewExactTax),
            EntryTax.OverAmount(previewExactTax),
        )
    Column(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
        taxes.forEach { tax ->
            EntryTaxChip(tax, "USD", onToggle = {})
            EntryTaxField(tax, "USD", TaxPercent(800), onClick = {})
        }
    }
}

@Preview(name = "Entry tax", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun EntryTaxPreview() {
    ProExpenseTheme { EntryTaxSamples() }
}
