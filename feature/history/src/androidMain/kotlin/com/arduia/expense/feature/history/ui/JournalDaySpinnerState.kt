package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.arduia.expense.feature.history.JournalWeek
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
    fun distanceOf(day: LocalDate): Float {
        val fromStart = firstDay.daysUntil(day) - startOffset()
        return abs(fromStart - JournalWeek.DAYS_BESIDE_CENTRE)
    }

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
        val cell =
            list.layoutInfo.visibleItemsInfo
                .firstOrNull()
                ?.size ?: 0
        return if (cell == 0) 0f else list.firstVisibleItemScrollOffset / cell.toFloat()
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

        private fun firstIndexFor(centre: LocalDate): Int {
            val index = FirstDay.daysUntil(centre) - JournalWeek.DAYS_BESIDE_CENTRE
            return index.coerceAtLeast(0)
        }
    }
}
