package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate

private val DayRowHeight = 44.dp
private val DayCircle = 40.dp
private val TodayRing = 1.dp

/** Height of the six fixed weeks, whatever the month. */
internal val MonthGridHeight = DayRowHeight * MonthLayout.WEEKS

/** One month as six fixed weeks with the chosen range drawn across them (REQ-UI-4 R7, R12). */
@Composable
internal fun MonthGrid(
    page: Int,
    span: DateSpan,
    today: LocalDate,
    firstDayOfWeek: Int,
    text: DateRangeText,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    /** Days outside it are pale and cannot be chosen; null allows every day. */
    allowed: DateSpan? = null,
) {
    val weeks = remember(page, firstDayOfWeek) { MonthLayout.weeksOf(page, firstDayOfWeek) }
    Column(modifier.fillMaxWidth()) {
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth().height(DayRowHeight)) {
                week.forEachIndexed { column, day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(
                            day = day,
                            column = column,
                            span = span,
                            isToday = day == today,
                            enabled = allowed == null || day in allowed.start..allowed.end,
                            text = text,
                            onClick = { onDayClick(day) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    day: LocalDate,
    column: Int,
    span: DateSpan,
    isToday: Boolean,
    enabled: Boolean,
    text: DateRangeText,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val isEnd = day == span.start || day == span.end
    val inRange = day in span.start..span.end
    val part = rangePart(day, span)
    val todayLabel = stringResource(R.string.date_range_today)
    val description = text.full(day).let { if (isToday) "$todayLabel, $it" else it }
    val band = colors.primaryTint
    Box(
        modifier =
            Modifier
                .weight(1f)
                .height(DayRowHeight)
                .drawBehind { if (inRange && !span.isOneDay) drawBand(day, column, span, band) }
                .proCircularRippleClickable(onClick = onClick, enabled = enabled, role = Role.Button)
                .semantics {
                    contentDescription = description
                    selected = inRange
                    if (part != null) stateDescription = part
                },
        contentAlignment = Alignment.Center,
    ) {
        val circle =
            when {
                isEnd -> Modifier.background(colors.primary, CircleShape)
                isToday -> Modifier.border(TodayRing, colors.primaryText, CircleShape)
                else -> Modifier
            }
        Box(Modifier.size(DayCircle).then(circle), contentAlignment = Alignment.Center) {
            Text(
                text = day.dayOfMonth.toString(),
                style = if (isEnd) typography.pickerDaySelected else typography.pickerDay,
                color =
                    when {
                        isEnd -> colors.onPrimary
                        enabled -> colors.onSurface
                        else -> colors.inactive
                    },
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun rangePart(
    day: LocalDate,
    span: DateSpan,
): String? =
    when (day) {
        span.start ->
            stringResource(if (span.isOneDay) R.string.date_range_day_start_end else R.string.date_range_day_start)
        span.end -> stringResource(R.string.date_range_day_end)
        in span.start..span.end -> stringResource(R.string.date_range_day_between)
        else -> null
    }

/** Half a cell at the start and end day, a whole one between, rounded where a week row begins or ends. */
private fun DrawScope.drawBand(
    day: LocalDate,
    column: Int,
    span: DateSpan,
    color: Color,
) {
    val height = DayCircle.toPx()
    val from = if (day == span.start) size.width / 2 else 0f
    val to = if (day == span.end) size.width / 2 else size.width
    val roundStart = column == 0 && day != span.start
    val roundEnd = column == MonthLayout.DAYS_PER_WEEK - 1 && day != span.end
    val rtl = layoutDirection == LayoutDirection.Rtl
    val left = if (rtl) size.width - to else from
    val radius = CornerRadius(height / 2)
    val leftRadius = if (if (rtl) roundEnd else roundStart) radius else CornerRadius.Zero
    val rightRadius = if (if (rtl) roundStart else roundEnd) radius else CornerRadius.Zero
    val rect = Rect(Offset(left, (size.height - height) / 2), Size(to - from, height))
    drawPath(Path().apply { addRoundRect(RoundRect(rect, leftRadius, rightRadius, rightRadius, leftRadius)) }, color)
}

/** One-letter weekday names above the grid; the days themselves are read out in full. */
@Composable
internal fun WeekdayRow(
    firstDayOfWeek: Int,
    text: DateRangeText,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().clearAndSetSemantics {}) {
        MonthLayout.weekdayOrder(firstDayOfWeek).forEach { isoDay ->
            Text(
                text = text.weekdayLetter(isoDay),
                style = ProExpenseTheme.typography.captionMedium,
                color = ProExpenseTheme.colors.muted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Preview(name = "Month grid", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun MonthGridPreview() {
    ProExpenseTheme {
        val text = rememberDateRangeText(currentYear = 2024)
        Column(Modifier.padding(ProExpenseTheme.dimensions.space20)) {
            WeekdayRow(firstDayOfWeek = 7, text = text)
            MonthGrid(
                page = MonthLayout.pageOf(LocalDate(2024, 6, 1)),
                span = DateSpan(LocalDate(2024, 6, 12), LocalDate(2024, 6, 18)),
                today = LocalDate(2024, 6, 5),
                firstDayOfWeek = 7,
                text = text,
                onDayClick = {},
            )
        }
    }
}
