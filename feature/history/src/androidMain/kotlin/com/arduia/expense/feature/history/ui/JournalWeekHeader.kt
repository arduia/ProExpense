package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.R
import com.arduia.expense.ui.design.ProThisWeekPill
import com.arduia.expense.ui.design.ProWeekStepperHeader
import com.arduia.expense.ui.design.ProWeekSummary
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

private const val UNREAD_TOTAL = "–"
private const val MONTHS_IN_YEAR = 12

/** The dates in view, their total, the arrows and the way back to this week. */
@Composable
internal fun JournalWeekHeader(
    week: JournalWeekUi,
    spinner: JournalDaySpinnerState,
    actions: JournalListActions,
) {
    val density = LocalDensity.current
    val firstDayOfWeek = week.weekStart.dayOfWeek.isoDayNumber
    val weekStart by remember(spinner, firstDayOfWeek) {
        derivedStateOf { JournalWeek.weekStart(spinner.centre, firstDayOfWeek) }
    }
    val total = week.total.takeIf { weekStart == week.weekStart }
    val thisWeek: (@Composable () -> Unit)? =
        if (JournalWeek.isCurrentWeek(weekStart, week.today) && week.selectedDay == null) {
            null
        } else {
            {
                ProThisWeekPill(
                    text = stringResource(R.string.journal_this_week),
                    onClick = {
                        spinner.takeOver()
                        actions.onThisWeek()
                    },
                )
            }
        }
    var readHeight by remember(density) { mutableIntStateOf(0) }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            // The days must not move under the finger when a tall total gives way to "–".
            .heightIn(min = if (total == null) with(density) { readHeight.toDp() } else 0.dp)
            .onSizeChanged { if (total != null) readHeight = it.height },
    ) {
        val room = rememberHeaderRoom(week.today, firstDayOfWeek, maxWidth)
        val tuck = (room.oneLineWidth - maxWidth).coerceAtLeast(0.dp) / 2
        val isOneLine = tuck <= (ProExpenseTheme.dimensions.touchTargetMin - ProExpenseTheme.dimensions.iconInline) / 2
        val header: @Composable () -> Unit = {
            JournalWeekDates(
                weekStart = weekStart,
                total = total,
                today = week.today,
                spinner = spinner,
                actions = actions,
                tuck = if (isOneLine) tuck else 0.dp,
                modifier = Modifier.heightIn(min = room.datesHeight),
            )
        }
        if (isOneLine) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                header()
                thisWeek?.invoke()
            }
        } else {
            Column {
                header()
                // Kept free on the current week too, so the card is as tall wherever the days spin.
                Box(Modifier.heightIn(min = room.pillHeight)) { thisWeek?.invoke() }
            }
        }
    }
}

@Composable
private fun JournalWeekDates(
    weekStart: LocalDate,
    total: String?,
    today: LocalDate,
    spinner: JournalDaySpinnerState,
    actions: JournalListActions,
    tuck: Dp,
    modifier: Modifier = Modifier,
) {
    val shiftWeek: (Int) -> Unit = { direction ->
        // An arrow counts from the days in view, also when they are still rolling.
        if (spinner.isSpinning) actions.onDay(spinner.centre)
        spinner.takeOver()
        actions.onWeekShift(direction)
    }
    ProWeekStepperHeader(
        label = JournalLabels.week(weekStart, today),
        previousContentDescription = stringResource(R.string.journal_week_previous),
        nextContentDescription = stringResource(R.string.journal_week_next),
        onPrevious = { shiftWeek(-1) },
        onNext = { shiftWeek(1) },
        canGoNext = JournalWeek.canGoForward(weekStart, today),
        fillLabel = false,
        summary = ProWeekSummary(total = total ?: UNREAD_TOTAL, caption = stringResource(R.string.journal_spent)),
        summaryTuck = tuck,
        modifier = modifier,
    )
}

/** What the header needs for any dates the days can spin to, so it is laid out once for all of them. */
private class HeaderRoom(
    /** Both arrows, the longest dates and the This week pill side by side. */
    val oneLineWidth: Dp,
    /** The dates, wrapped where they must, over the total. */
    val datesHeight: Dp,
    val pillHeight: Dp,
)

@Composable
private fun rememberHeaderRoom(
    today: LocalDate,
    firstDayOfWeek: Int,
    width: Dp,
): HeaderRoom {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    // Text merges its own defaults, and they change a line's height.
    val base = LocalTextStyle.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val thisWeek = stringResource(R.string.journal_this_week)
    val spent = stringResource(R.string.journal_spent)
    return remember<HeaderRoom>(today, firstDayOfWeek, width, thisWeek, spent, density, typography, base, measurer) {
        val figures = base.merge(typography.monoFigure)
        val caption = base.merge(typography.caption)
        with(density) {
            val beside = Constraints(maxWidth = (width - dimens.touchTargetMin * 2).roundToPx().coerceAtLeast(0))
            val labels =
                (1..MONTHS_IN_YEAR).map { month ->
                    val start = JournalWeek.weekStart(LocalDate(today.year - 1, month, 1), firstDayOfWeek)
                    JournalLabels.week(start, today)
                }
            val dates = labels.maxOf { measurer.measure(it, figures, softWrap = false).size.width }
            val pillStyle = caption.copy(fontWeight = FontWeight.SemiBold)
            val pill = measurer.measure(thisWeek, pillStyle).size
            val datesHeight = labels.maxOf { measurer.measure(it, figures, constraints = beside).size.height }
            val totalHeight =
                maxOf(
                    measurer.measure(UNREAD_TOTAL, base.merge(typography.weekAmount)).size.height,
                    measurer.measure(spent, caption).size.height,
                )
            HeaderRoom(
                oneLineWidth = (dates + pill.width).toDp() + (dimens.touchTargetMin + dimens.space12) * 2,
                datesHeight = (datesHeight + totalHeight).toDp(),
                pillHeight = maxOf(dimens.touchTargetMin, pill.height.toDp() + dimens.space8 * 2),
            )
        }
    }
}
