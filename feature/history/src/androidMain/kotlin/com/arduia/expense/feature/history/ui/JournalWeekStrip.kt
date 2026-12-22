package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.R
import com.arduia.expense.ui.design.ProHoldBubble
import com.arduia.expense.ui.design.ProHoldReporter
import com.arduia.expense.ui.design.ProThisWeekPill
import com.arduia.expense.ui.design.ProWeekStepperHeader
import com.arduia.expense.ui.design.ProWeekSummary
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proSelectableLongClickable
import com.arduia.expense.ui.design.weekSwipe
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import java.text.DateFormatSymbols
import java.util.Calendar

/**
 * Monday-to-Sunday day picker card (canvas Journal-B-WeekStrip, US-HIS-8 Scenarios 4–5). REQ-UI-3: a
 * horizontal swipe moves a week, away from the current week a This week pill jumps back, and holding a
 * day (not after today) shows a bubble and then calls [onDayLongClick]. REQ-HIS-2: the week's [total]
 * sits under its dates and a dot marks each day in [daysWithEntries]; [flat] drops the card's own corners
 * and shadow for the bar that stays at the top while the list scrolls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalWeekStrip(
    weekStart: LocalDate,
    today: LocalDate,
    selectedDay: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    onWeekShift: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onDayLongClick: (LocalDate) -> Unit = {},
    onThisWeek: () -> Unit = {},
    total: String? = null,
    daysWithEntries: Set<LocalDate> = emptySet(),
    flat: Boolean = false,
    previewHeldDay: LocalDate? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.weekCard
    val days = JournalWeek.days(weekStart)
    val canGoForward = JournalWeek.canGoForward(weekStart, today)
    val rangeLabel = JournalLabels.week(weekStart, today)
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var heldDay by remember(weekStart) { mutableStateOf(previewHeldDay) }
    val step: (Int) -> Unit = { direction ->
        if (direction < 0 || canGoForward) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onWeekShift(direction)
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (flat) Modifier else Modifier.proCardShadow(shape).background(colors.surface, shape),
                    ).weekSwipe(isRtl = isRtl, threshold = dimens.space24, onStep = step)
                    .padding(horizontal = dimens.space8, vertical = dimens.space8),
        ) {
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ProWeekStepperHeader(
                    label = rangeLabel,
                    previousContentDescription = stringResource(R.string.journal_week_previous),
                    nextContentDescription = stringResource(R.string.journal_week_next),
                    onPrevious = { onWeekShift(-1) },
                    onNext = { onWeekShift(1) },
                    canGoNext = canGoForward,
                    fillLabel = false,
                    summary =
                        ProWeekSummary(total = total ?: UNREAD_TOTAL, caption = stringResource(R.string.journal_spent)),
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                if (!JournalWeek.isCurrentWeek(weekStart, today)) {
                    // On its own line when large text leaves no room beside the dates.
                    ProThisWeekPill(
                        text = stringResource(R.string.journal_this_week),
                        onClick = onThisWeek,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                days.forEach { day ->
                    JournalWeekDay(
                        day = day,
                        today = today,
                        selected = day == selectedDay,
                        hasEntries = day in daysWithEntries,
                        onClick = { onDayClick(day) },
                        onLongClick = {
                            heldDay = null
                            onDayLongClick(day)
                        },
                        onHeld = { held -> heldDay = if (held) day else heldDay.takeUnless { it == day } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        heldDay?.let { held ->
            val index = days.indexOf(held)
            if (index >= 0) {
                ProHoldBubble(
                    text =
                        stringResource(
                            R.string.journal_week_hold_to_add,
                            JournalLabels.date(held, today),
                        ),
                    modifier = Modifier.holdBubblePosition(index = index, isRtl = isRtl, inset = dimens.space8),
                )
            }
        }
    }
}

/** Centres the bubble over day cell [index] of the seven in the card, kept inside the card's width. */
private fun Modifier.holdBubblePosition(
    index: Int,
    isRtl: Boolean,
    inset: Dp,
): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0))
        val insetPx = inset.roundToPx()
        val cell = (constraints.maxWidth - 2 * insetPx) / DAYS_IN_WEEK
        val start = insetPx + index * cell + cell / 2
        val center = if (isRtl) constraints.maxWidth - start else start
        val x = (center - placeable.width / 2).coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
        layout(constraints.maxWidth, placeable.height) { placeable.place(x, insetPx) }
    }

@Composable
private fun JournalWeekDay(
    day: LocalDate,
    today: LocalDate,
    selected: Boolean,
    hasEntries: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onHeld: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isFuture = day > today
    val letter =
        DateFormatSymbols
            .getInstance()
            .shortWeekdays[calendarDayOf(day)]
            .take(1)
            .uppercase()
    val description = JournalLabels.date(day, today)
    val entriesLabel = stringResource(R.string.journal_day_has_entries)
    val interactionSource = remember { MutableInteractionSource() }
    ProHoldReporter(interactionSource, onHeld)
    Column(
        modifier =
            modifier
                .padding(horizontal = dimens.space2)
                .heightIn(min = dimens.touchTargetMin)
                .clip(ProExpenseTheme.shapes.chip)
                .background(if (selected) colors.primary else colors.surface)
                .proSelectableLongClickable(
                    selected = selected,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onLongClickLabel = stringResource(R.string.journal_week_add_on_day, description),
                    interactionSource = interactionSource,
                    enabled = !isFuture,
                ).semantics {
                    contentDescription = description
                    if (hasEntries) stateDescription = entriesLabel
                }.padding(vertical = dimens.space6),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val fg = if (selected) colors.onPrimary else colors.onSurfaceMuted
        Text(text = letter, style = typography.caption, color = fg)
        Text(
            text = day.dayOfMonth.toString(),
            style = typography.bodySemiBold,
            color =
                when {
                    selected -> colors.onPrimary
                    isFuture -> colors.onSurfaceMuted
                    else -> colors.onSurface
                },
        )
        Box(
            Modifier
                .padding(top = dimens.space2)
                .size(EntryDotSize)
                .clip(CircleShape)
                .background(
                    when {
                        !hasEntries -> Color.Transparent
                        selected -> colors.onPrimary
                        else -> colors.primaryText
                    },
                ),
        )
    }
}

private val EntryDotSize = 5.dp
private const val UNREAD_TOTAL = "–"

// DateFormatSymbols is indexed by Calendar.SUNDAY (1) .. Calendar.SATURDAY (7).
private fun calendarDayOf(day: LocalDate): Int = (day.dayOfWeek.isoDayNumber % DAYS_IN_WEEK) + Calendar.SUNDAY

private const val DAYS_IN_WEEK = 7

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
            total = "$127.50",
            daysWithEntries = setOf(LocalDate(2026, 5, 19), LocalDate(2026, 5, 26)),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Journal week strip — holding a day", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalWeekStripHeldPreview() {
    ProExpenseTheme {
        JournalWeekStrip(
            weekStart = LocalDate(2026, 5, 18),
            today = LocalDate(2026, 5, 27),
            selectedDay = LocalDate(2026, 5, 19),
            onDayClick = {},
            onWeekShift = {},
            total = "$127.50",
            daysWithEntries = setOf(LocalDate(2026, 5, 19), LocalDate(2026, 5, 26)),
            previewHeldDay = LocalDate(2026, 5, 20),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    name = "Journal week strip — past week, 200% font",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
    fontScale = 2f,
)
@Composable
private fun JournalWeekStripLargeFontPreview() {
    ProExpenseTheme {
        JournalWeekStrip(
            weekStart = LocalDate(2026, 5, 18),
            today = LocalDate(2026, 5, 27),
            selectedDay = LocalDate(2026, 5, 19),
            onDayClick = {},
            onWeekShift = {},
            total = "$127.50",
            daysWithEntries = setOf(LocalDate(2026, 5, 19), LocalDate(2026, 5, 26)),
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
            total = "$127.50",
            daysWithEntries = setOf(LocalDate(2026, 5, 19), LocalDate(2026, 5, 26)),
            modifier = Modifier.padding(16.dp),
        )
    }
}
