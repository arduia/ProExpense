package com.arduia.expense.feature.plan.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.applyRate
import com.arduia.expense.feature.plan.parseRate
import com.arduia.expense.feature.plan.ui.rememberEndCursorValue
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val MAX_RATE_CHARS = 14

/** REQ-PLN-5 R11 — one rate for one other currency of this plan; dismissing saves nothing. */
@Composable
fun RateSheetContent(
    rate: PlanRateUi,
    field: PlanRateFieldUi,
    raw: String,
    onChange: (String) -> Unit,
    onSave: (rateMicros: Long) -> Unit,
    modifier: Modifier = Modifier,
    onSelectCurrency: (String) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val micros = parseRate(raw)
    val label = stringResource(R.string.plan_rate_field, field.currency, rate.planCurrency)
    val focus = rememberAutoFocusRequester()
    val shape = ProExpenseTheme.shapes.searchField
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        if (rate.fields.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                rate.fields.forEach {
                    ProButton(
                        text = it.currency,
                        onClick = { onSelectCurrency(it.currency) },
                        variant = if (it == field) ProButtonVariant.Primary else ProButtonVariant.Secondary,
                        size = ProButtonSize.Md,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.plan_rate_help, field.currency, rate.planCurrency),
            style = typography.body,
            color = colors.onSurfaceVariant,
        )
        Text(text = label, style = typography.bodyMedium, color = colors.onSurface)
        var typed by rememberEndCursorValue(raw)
        BasicTextField(
            value = typed,
            onValueChange = { input ->
                val text = input.text
                if (text.length <= MAX_RATE_CHARS && text.all { it.isDigit() || it == '.' }) {
                    typed = input
                    onChange(text)
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .semantics { contentDescription = label },
            textStyle = typography.cardAmount.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            decorationBox = { inner ->
                Row(
                    modifier =
                        Modifier
                            .clip(shape)
                            .border(BorderStroke(2.dp, colors.primary), shape)
                            .background(colors.surface)
                            .padding(horizontal = dimens.space14, vertical = dimens.space12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (raw.isEmpty()) Text(text = "0.00", style = typography.cardAmount, color = colors.muted)
                        inner()
                    }
                    Text(text = rate.planCurrency, style = typography.caption, color = colors.onSurfaceMuted)
                }
            },
        )
        val example =
            if (micros != null) {
                stringResource(
                    R.string.plan_rate_example,
                    AmountInput.formatMoney(field.sampleCents, field.sampleSymbol),
                    AmountInput.formatMoney(applyRate(field.sampleCents, micros), rate.planSymbol),
                )
            } else {
                field.waiting.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.plan_rate_used_for, it, it) }
            }
        example?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
        ProButton(
            text = stringResource(R.string.plan_rate_save),
            onClick = { micros?.let(onSave) },
            modifier = Modifier.padding(top = dimens.space8),
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = micros != null,
        )
    }
}

@Preview(name = "Rate sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun RateSheetPreview() {
    val field = PlanRateFieldUi("USD", "", 1, 2_000, "$")
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space24),
        ) {
            RateSheetContent(PlanRateUi("THB", "฿", listOf(field)), field, "", {}, {})
            RateSheetContent(PlanRateUi("THB", "฿", listOf(field)), field, "35.70", {}, {})
        }
    }
}
