package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.rememberDateRangeText
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Stands in for the amount inside a translated sentence, so its place can be styled. */
private const val AMOUNT_TOKEN = "\u0000"

internal fun homeMoney(
    cents: Long,
    symbol: String,
): String = AmountInput.formatMoney(cents, symbol)

private const val NOON = 12

/** "May", in the form a month takes on its own. */
internal fun monthName(date: LocalDate): String = date.format("LLLL")

/** "May 15 – Jun 14", for a month that starts on another day than the 1st (REQ-MORE-4 R14). */
@Composable
internal fun periodName(
    period: DateSpan,
    today: LocalDate,
): String = rememberDateRangeText(today.year).monthDates(period, today)

internal fun LocalDate.format(pattern: String): String {
    val calendar = Calendar.getInstance().apply { set(year, monthNumber - 1, dayOfMonth, NOON, 0, 0) }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(calendar.time)
}

@Composable
internal fun HomeCardEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ProExpenseTheme.colors.onSurfaceVariant,
) {
    Text(text = text.uppercase(), style = ProExpenseTheme.typography.eyebrow, color = color, modifier = modifier)
}

/** The card's one big figure; [sentence] adds the smaller words around it ("$23 a day"). */
@Composable
internal fun HomeCardFigure(
    amount: String,
    color: Color = ProExpenseTheme.colors.onSurface,
    sentence: Int? = null,
) {
    val typography = ProExpenseTheme.typography
    val unit = typography.bodySemiBold
    val unitStyle =
        SpanStyle(
            fontFamily = unit.fontFamily,
            fontSize = unit.fontSize,
            fontWeight = unit.fontWeight,
            letterSpacing = unit.letterSpacing,
            color = ProExpenseTheme.colors.onSurface,
        )
    val template = sentence?.let { stringResource(it, AMOUNT_TOKEN) } ?: AMOUNT_TOKEN
    Text(
        text =
            buildAnnotatedString {
                withStyle(unitStyle) { append(template.substringBefore(AMOUNT_TOKEN)) }
                append(amount)
                withStyle(unitStyle) { append(template.substringAfter(AMOUNT_TOKEN)) }
            },
        style = typography.heroAmount,
        color = color,
    )
}

@Composable
internal fun HomeCardLine(
    text: String,
    color: Color = ProExpenseTheme.colors.onSurfaceMuted,
) {
    HomeCardLine(AnnotatedString(text), color)
}

@Composable
internal fun HomeCardLine(
    text: AnnotatedString,
    color: Color = ProExpenseTheme.colors.onSurfaceMuted,
) {
    Text(
        text = text,
        style = ProExpenseTheme.typography.caption,
        color = color,
        modifier = Modifier.padding(top = ProExpenseTheme.dimensions.space2),
    )
}

/** Bars in place of figures that are not ready yet (R27); read out as one word. */
@Composable
internal fun HomeCardPlaceholder(modifier: Modifier = Modifier) {
    val dimens = ProExpenseTheme.dimensions
    val loading = stringResource(R.string.home_loading)
    Column(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        PlaceholderBar(PLACEHOLDER_SHORT, dimens.space12)
        PlaceholderBar(PLACEHOLDER_FIGURE, dimens.space32)
        PlaceholderBar(PLACEHOLDER_LINE, dimens.space12)
        PlaceholderBar(PLACEHOLDER_LONG, dimens.space12)
        Box(Modifier.height(dimens.space44))
    }
}

@Composable
internal fun PlaceholderBar(
    widthFraction: Float,
    height: Dp,
) {
    Box(
        Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .background(ProExpenseTheme.colors.line, ProExpenseTheme.shapes.buttonSm),
    )
}

private const val PLACEHOLDER_SHORT = 0.26f
private const val PLACEHOLDER_FIGURE = 0.44f
private const val PLACEHOLDER_LINE = 0.64f
private const val PLACEHOLDER_LONG = 0.95f
