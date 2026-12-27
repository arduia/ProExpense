package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The figure being typed in a [ProFigureSheetContent]. */
data class ProSheetFigure(
    val raw: String,
    val prefix: String = "",
    val suffix: String = "",
    /** What the figure comes to, at the end of its line. */
    val result: String? = null,
    /** Why the figure cannot be used; it turns the figure red. */
    val error: String? = null,
    val maxFractionDigits: Int = 2,
)

data class ProSheetAction(
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * One figure typed on the app's keypad inside a bottom sheet: [body] line, [choice] above the figure, [option]
 * under the keypad, and two actions that stay in reach while the rest scrolls on a short screen.
 */
@Composable
fun ProFigureSheetContent(
    body: String,
    figure: ProSheetFigure,
    onRawChange: (String) -> Unit,
    secondary: ProSheetAction,
    primary: ProSheetAction,
    modifier: Modifier = Modifier,
    choice: (@Composable () -> Unit)? = null,
    option: (@Composable () -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    // The figure the sheet opens with is a suggestion: the first digit replaces it, a dot or ⌫ edits it.
    var isSuggestion by remember(figure.prefix, figure.suffix) { mutableStateOf(true) }
    val scrollState = rememberScrollState()
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .verticalFadingEdge(scrollState)
                    .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            Text(text = body, style = typography.caption, color = colors.onSurfaceMuted)
            choice?.invoke()
            FigureLine(figure)
            if (figure.error != null) {
                Text(text = figure.error, style = typography.caption, color = colors.danger)
            }
            DigitKeypadGrid(
                onKey = { key ->
                    val typed = if (isSuggestion && key != ".") "" else figure.raw
                    isSuggestion = false
                    onRawChange(AmountInput.applyKey(typed, key, figure.maxFractionDigits))
                },
                onBackspace = {
                    isSuggestion = false
                    onRawChange(AmountInput.applyBackspace(figure.raw))
                },
                showDecimalKey = figure.maxFractionDigits > 0,
            )
            option?.invoke()
        }
        ProButtonRow(modifier = Modifier.padding(top = dimens.space16)) {
            ProButton(
                text = secondary.label,
                onClick = secondary.onClick,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Lg,
                enabled = secondary.enabled,
                fillMaxWidth = true,
            )
            ProButton(
                text = primary.label,
                onClick = primary.onClick,
                size = ProButtonSize.Lg,
                enabled = primary.enabled,
                fillMaxWidth = true,
            )
        }
    }
}

@Composable
private fun FigureLine(figure: ProSheetFigure) {
    val typography = ProExpenseTheme.typography
    val style = typography.summaryAmount
    val fontScale = LocalDensity.current.fontScale
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
    ) {
        BasicText(
            text = figureText(figure),
            style = style,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = MIN_FIGURE_SP.sp / fontScale.coerceAtLeast(1f),
                    maxFontSize = style.fontSize,
                ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
        )
        if (figure.result != null) {
            Text(text = figure.result, style = typography.bodySemiBold, color = ProExpenseTheme.colors.onSurface)
        }
    }
}

private const val MIN_FIGURE_SP = 18

@Composable
private fun figureText(figure: ProSheetFigure): AnnotatedString {
    val colors = ProExpenseTheme.colors
    val sign = SpanStyle(color = colors.primary)
    val digits =
        SpanStyle(
            color =
                when {
                    figure.error != null -> colors.danger
                    AmountInput.canProceed(figure.raw) -> colors.onSurface
                    else -> colors.muted2
                },
        )
    return buildAnnotatedString {
        withStyle(sign) { append(figure.prefix) }
        withStyle(digits) { append(AmountInput.formatDisplay(figure.raw)) }
        withStyle(sign) { append(figure.suffix) }
    }
}

@Composable
private fun FigureSheetSample(figure: ProSheetFigure) {
    ProBottomSheet(title = "Usual tax", onClose = {}) {
        ProFigureSheetContent(
            body = "Offered on the categories with tax.",
            figure = figure,
            onRawChange = {},
            secondary = ProSheetAction("Cancel") {},
            primary = ProSheetAction("Done", enabled = figure.error == null) {},
        )
    }
}

@Preview(name = "ProFigureSheet — percent", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun FigureSheetPreview() {
    ProExpenseTheme { FigureSheetSample(ProSheetFigure("8", suffix = "%", result = "= $4")) }
}

@Preview(name = "ProFigureSheet — error", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun FigureSheetErrorPreview() {
    ProExpenseTheme { FigureSheetSample(ProSheetFigure("108", suffix = "%", error = "Enter a percent up to 100")) }
}
