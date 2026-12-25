package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.ui.design.horizontalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.sign

/** Where the day spinner stands, and who is moving it: the user, or the card following what was asked for. */
@Stable
internal class JournalDaySpinnerState(
    centre: LocalDate,
) {
    val list = LazyListState(firstVisibleItemIndex = firstIndexFor(centre))

    /** The day nearest the middle. */
    val centre: LocalDate by derivedStateOf {
        dayAt(list.firstVisibleItemIndex + JournalWeek.DAYS_BESIDE_CENTRE + if (startOffset() > HALF) 1 else 0)
    }

    val firstDay: LocalDate get() = dayAt(list.firstVisibleItemIndex)

    val isResting: Boolean by derivedStateOf { !list.isScrollInProgress && isAligned }

    val isSpinning: Boolean get() = list.isScrollInProgress && !isFollowing

    /** A button was pressed: the spinner goes where that leads, even in the middle of a spin. */
    var takeOvers by mutableIntStateOf(0)
        private set

    private var isFollowing by mutableStateOf(false)

    private val isAligned: Boolean get() = list.firstVisibleItemScrollOffset == 0

    /** How many days [day] is from the middle, with the fraction of a step under way. */
    fun distanceOf(day: LocalDate): Float = abs(firstDay.daysUntil(day) - JournalWeek.DAYS_BESIDE_CENTRE - startOffset())

    fun takeOver() {
        isFollowing = true
        takeOvers++
    }

    fun onDragged() {
        isFollowing = false
    }

    /** Leaves a spinning spinner alone: where it stops is asked for next. */
    suspend fun follow(
        target: LocalDate,
        animated: Boolean,
    ) {
        if (isSpinning) return
        val to = firstIndexFor(target)
        val steps = to - list.firstVisibleItemIndex
        if (steps != 0 || !isResting) {
            isFollowing = true
            if (animated) {
                if (abs(steps) > MAX_ROLLED_DAYS) list.scrollToItem(to - steps.sign * JournalWeek.DAYS_IN_WEEK)
                list.animateScrollToItem(to)
            } else {
                list.scrollToItem(to)
            }
        }
        isFollowing = false
    }

    /** The day a spin by the user ended on; null when it was not theirs. */
    suspend fun settle(): LocalDate? {
        if (isFollowing) return null
        // Letting go ends the drag a moment before the roll begins; the caller drops this wait when it does.
        repeat(FRAMES_BEFORE_A_ROLL) { withFrameNanos {} }
        val day = centre
        if (!isAligned) list.scrollToItem(firstIndexFor(day))
        return day.takeUnless { isFollowing }
    }

    /** The part of the first day already past the start edge, 0 to 1. */
    private fun startOffset(): Float {
        val offset = list.firstVisibleItemScrollOffset
        if (offset == 0) return 0f
        val cell =
            list.layoutInfo.visibleItemsInfo
                .firstOrNull()
                ?.size ?: return 0f
        return offset / cell.toFloat()
    }

    companion object {
        /** Far enough back that no entry is before it. */
        private val FirstDay = LocalDate(1900, 1, 1)
        private const val HALF = 0.5f
        private const val MAX_ROLLED_DAYS = 14
        private const val FRAMES_BEFORE_A_ROLL = 2

        fun dayAt(index: Int): LocalDate = FirstDay.plus(index, DateTimeUnit.DAY)

        /** Ends three days after today, so the last day that reaches the middle is today. */
        fun count(today: LocalDate): Int = FirstDay.daysUntil(today) + JournalWeek.DAYS_BESIDE_CENTRE + 1

        private fun firstIndexFor(centre: LocalDate): Int = (FirstDay.daysUntil(centre) - JournalWeek.DAYS_BESIDE_CENTRE).coerceAtLeast(0)
    }
}

/** Not saveable: the Journal's state keeps the day, and a saved position could disagree with it. */
@Composable
internal fun rememberJournalDaySpinnerState(centre: LocalDate) = remember { JournalDaySpinnerState(centre) }

/**
 * Every day up to today, seven in view, spun by finger with momentum (REQ-HIS-2 R14). It always stops with
 * one day in the middle, over the fixed pill, and reports it to [onStop] unless it is already [target].
 * [returns] counts the times [target] went back to a day the spinner had left.
 */
@Composable
internal fun JournalDaySpinner(
    state: JournalDaySpinnerState,
    target: LocalDate,
    today: LocalDate,
    pillColor: Color,
    onStop: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    returns: Int = 0,
    dayCell: @Composable (LocalDate, Modifier) -> Unit,
) {
    val reduceMotion = rememberProReduceMotion()
    val haptics = LocalHapticFeedback.current
    val currentTarget by rememberUpdatedState(target)
    val currentOnStop by rememberUpdatedState(onStop)
    LaunchedEffect(state) {
        state.list.interactionSource.interactions
            .collect { if (it is DragInteraction.Start) state.onDragged() }
    }
    LaunchedEffect(state, haptics) {
        snapshotFlow { state.centre }.drop(1).collect {
            if (state.isSpinning) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.list.isScrollInProgress }.drop(1).collectLatest { isMoving ->
            val stoppedOn = if (isMoving) null else state.settle()
            if (stoppedOn != null && stoppedOn != currentTarget) currentOnStop(stoppedOn)
        }
    }
    LaunchedEffect(state, target, returns, state.takeOvers) { state.follow(target, animated = !reduceMotion) }

    LazyRow(
        state = state.list,
        flingBehavior = rememberSnapFlingBehavior(state.list, SnapPosition.Center),
        modifier =
            modifier
                .fillMaxWidth()
                .wholeCells()
                .centrePill(pillColor)
                // At rest seven whole days fit; only a moving spinner has a day cut at its edge.
                .horizontalFadingEdge(
                    moreAtStart = { !state.isResting },
                    moreAtEnd = { !state.isResting },
                ),
    ) {
        items(count = JournalDaySpinnerState.count(today), key = { it }) { index ->
            dayCell(
                JournalDaySpinnerState.dayAt(index),
                Modifier.fillParentMaxWidth(1f / JournalWeek.DAYS_IN_WEEK),
            )
        }
    }
}

@Composable
private fun Modifier.centrePill(color: Color): Modifier {
    val shape = ProExpenseTheme.shapes.chip
    val inset = ProExpenseTheme.dimensions.space2
    return drawBehind {
        val pill = Size(size.width / JournalWeek.DAYS_IN_WEEK - 2 * inset.toPx(), size.height)
        val outline = shape.createOutline(pill, layoutDirection, this)
        translate(left = (size.width - pill.width) / 2) { drawOutline(outline, color) }
    }
}

/** Takes a width that seven cells divide exactly, so a resting spinner never shows part of a day. */
private fun Modifier.wholeCells(): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth - constraints.maxWidth % JournalWeek.DAYS_IN_WEEK
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.place((constraints.maxWidth - width) / 2, 0) }
    }

@Preview(name = "Journal day spinner", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalDaySpinnerPreview() {
    val centre = LocalDate(2026, 5, 14)
    val state = rememberJournalDaySpinnerState(centre)
    ProExpenseTheme {
        JournalDaySpinner(
            state = state,
            target = centre,
            today = LocalDate(2026, 5, 21),
            pillColor = ProExpenseTheme.colors.primaryTint,
            onStop = {},
        ) { day, cellModifier ->
            JournalSpinnerDay(
                day = day,
                today = LocalDate(2026, 5, 21),
                spinner = state,
                isChosen = false,
                hasEntries = day.dayOfMonth == 15,
                onClick = {},
                onLongClick = {},
                onHeld = {},
                modifier = cellModifier,
            )
        }
    }
}
