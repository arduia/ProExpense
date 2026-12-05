package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.R
import com.arduia.expense.ui.design.DateZone
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import java.text.DateFormatSymbols
import java.util.Calendar

/** Monday-to-Sunday day picker card (canvas Journal-B-WeekStrip, US-HIS-8 Scenarios 4–5). */
@Composable
fun JournalWeekStrip(
    weekStart: LocalDate,
    today: LocalDate,
    selectedDay: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    onWeekShift: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val days = JournalWeek.days(weekStart)
    val canGoForward = JournalWeek.canGoForward(weekStart, today)
    val rangeLabel = weekRangeLabel(days.first(), days.last())
    val weekdayLetters = DateFormatSymbols.getInstance().shortWeekdays

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .proCardShadow(shape)
                .background(colors.surface, shape)
                .padding(horizontal = dimens.space8, vertical = dimens.space8),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.proIconClickable(onClick = { onWeekShift(-1) }), contentAlignment = Alignment.Center) {
                ProIcon(
                    glyph = ProIconGlyph.Back,
                    contentDescription = stringResource(R.string.journal_week_previous),
                    tint = colors.onSurfaceMuted,
                    size = dimens.iconInline,
                )
            }
            Text(
                text = rangeLabel.uppercase(),
                style = typography.eyebrow,
                color = colors.onSurfaceMuted,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Box(
                Modifier
                    .alpha(if (canGoForward) 1f else DISABLED_ALPHA)
                    .proIconClickable(enabled = canGoForward, onClick = { onWeekShift(1) }),
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(
                    glyph = ProIconGlyph.ChevronRight,
                    contentDescription = stringResource(R.string.journal_week_next),
                    tint = colors.onSurfaceMuted,
                    size = dimens.iconInline,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { day ->
                val isSelected = day == selectedDay
                val isFuture = day > today
                val letter = weekdayLetters[calendarDayOf(day)].take(1).uppercase()
                val description =
                    PlatformDateFormatter.shortDateLabel(JournalWeek.utcMidnightMillis(day), DateZone.Utc, false)
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(horizontal = dimens.space2)
                            .heightIn(min = dimens.touchTargetMin)
                            .clip(ProExpenseTheme.shapes.chip)
                            .background(if (isSelected) colors.primary else colors.surface)
                            .alpha(if (isFuture) DISABLED_ALPHA else 1f)
                            .proClickable(
                                onClick = { onDayClick(day) },
                                shape = ProExpenseTheme.shapes.chip,
                                enabled = !isFuture,
                                role = Role.Tab,
                            ).semantics {
                                selected = isSelected
                                contentDescription = description
                            }.padding(vertical = dimens.space6),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val fg = if (isSelected) colors.onPrimary else colors.onSurfaceMuted
                    Text(text = letter, style = typography.caption, color = fg)
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = typography.bodySemiBold,
                        color = if (isSelected) colors.onPrimary else colors.onSurface,
                    )
                    Box(
                        Modifier
                            .padding(top = dimens.space2)
                            .size(TodayDotSize)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                when {
                                    day != today -> androidx.compose.ui.graphics.Color.Transparent
                                    isSelected -> colors.onPrimary
                                    else -> colors.primary
                                },
                            ),
                    )
                }
            }
        }
    }
}

private val TodayDotSize = 4.dp
private const val DISABLED_ALPHA = 0.38f

// DateFormatSymbols is indexed by Calendar.SUNDAY (1) .. Calendar.SATURDAY (7).
private fun calendarDayOf(day: LocalDate): Int = (day.dayOfWeek.isoDayNumber % DAYS_IN_WEEK) + Calendar.SUNDAY

private const val DAYS_IN_WEEK = 7

private fun weekRangeLabel(
    first: LocalDate,
    last: LocalDate,
): String =
    PlatformDateFormatter.shortDateLabel(JournalWeek.utcMidnightMillis(first), DateZone.Utc, false) + " – " +
        PlatformDateFormatter.shortDateLabel(JournalWeek.utcMidnightMillis(last), DateZone.Utc, false)

@Preview(name = "Journal week strip", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalWeekStripPreview() {
    ProExpenseTheme {
        JournalWeekStrip(
            weekStart = LocalDate(2026, 5, 25),
            today = LocalDate(2026, 5, 27),
            selectedDay = null,
            onDayClick = {},
            onWeekShift = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Journal week strip — day picked", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalWeekStripSelectedPreview() {
    ProExpenseTheme {
        JournalWeekStrip(
            weekStart = LocalDate(2026, 5, 18),
            today = LocalDate(2026, 5, 27),
            selectedDay = LocalDate(2026, 5, 22),
            onDayClick = {},
            onWeekShift = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
