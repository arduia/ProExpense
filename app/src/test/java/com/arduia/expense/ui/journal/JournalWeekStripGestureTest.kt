package com.arduia.expense.ui.journal

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.ui.JournalListActions
import com.arduia.expense.feature.history.ui.JournalWeekStrip
import com.arduia.expense.feature.history.ui.JournalWeekUi
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HIS-2 R14–R18 (C16–C25) and REQ-UI-3 R2, R3: the day spinner by finger, tap and button. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class JournalWeekStripGestureTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate(2026, 5, 21)
    private var week by mutableStateOf(wholeWeek(today))
    private val calls = mutableListOf<String>()
    private val ticks = mutableListOf<HapticFeedbackType>()

    /** False leaves the card waiting, as while another week is read. */
    private var answers = true

    private fun wholeWeek(centre: LocalDate) =
        JournalWeekUi(
            weekStart = JournalWeek.weekStart(centre, firstDayOfWeek = 1),
            centre = centre,
            today = today,
            total = "$10.00",
        )

    private fun oneDay(day: LocalDate) = wholeWeek(day).copy(selectedDay = day)

    private val actions =
        JournalListActions(
            onDay = {
                calls += "day $it"
                week = if (answers) oneDay(it) else week.copy(centre = it)
            },
            onToggleWeek = {
                calls += "toggle"
                week = week.copy(selectedDay = if (week.selectedDay == null) week.centre else null)
            },
            onWeekShift = {
                calls += "week $it"
                week = wholeWeek(JournalWeek.stepWeek(week.centre, it, today, firstDayOfWeek = 1))
            },
            onThisWeek = {
                calls += "this week"
                week = wholeWeek(today)
            },
            onHoldDay = { calls += "hold $it" },
        )

    private fun render(
        initial: JournalWeekUi = wholeWeek(today),
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        week = initial
        val haptics =
            object : HapticFeedback {
                override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                    ticks += hapticFeedbackType
                }
            }
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction, LocalHapticFeedback provides haptics) {
                ProExpenseTheme {
                    Box(Modifier.testTag("strip")) { JournalWeekStrip(week = week, actions = actions) }
                }
            }
        }
    }

    private val spinner get() = rule.onNode(isDaySpinner)

    private fun day(label: String) = rule.onNodeWithContentDescription(label)

    /** Slow enough that letting go adds no roll. */
    private fun dragDays(
        days: Float,
        millis: Long = 2_000,
    ) {
        spinner.performTouchInput {
            val distance = width / 7f * days
            swipe(center, center + Offset(distance, 0f), durationMillis = millis)
        }
        rule.waitForIdle()
    }

    private fun assertCentred(label: String) {
        val row = spinner.getUnclippedBoundsInRoot()
        val cell = day(label).getUnclippedBoundsInRoot()
        assertEquals((row.left + row.right).value / 2, (cell.left + cell.right).value / 2, 1f)
    }

    // C16
    @Test
    fun draggingTwoDays_stopsOnThatDay_withATickEach() {
        render()

        dragDays(2f)

        assertEquals(listOf("day 2026-05-19"), calls)
        assertEquals(2, ticks.size)
        assertCentred("May 19")
        day("May 19").assertIsSelected()
    }

    // R14: phones may leave out the text cursor's tick, so the days use the ones meant for stepping.
    @Test
    @Config(sdk = [30])
    fun theTick_isOneOlderPhonesPlay() {
        render()
        dragDays(2f)
        assertEquals(List(2) { HapticFeedbackType.ContextClick }, ticks)
    }

    @Test
    @Config(sdk = [36])
    fun theTick_isThePickersOwn_onNewPhones() {
        render()
        dragDays(2f)
        assertEquals(List(2) { HapticFeedbackType.SegmentTick }, ticks)
    }

    // R14: never between two days, and a drag that goes nowhere chooses nothing.
    @Test
    fun aDragThatEndsBetweenDays_stillStopsOnOne() {
        render()
        dragDays(1.4f)
        assertEquals(listOf("day 2026-05-20"), calls)
        assertCentred("May 20")

        dragDays(0.6f, millis = 500)
        assertEquals(1, calls.size)
        assertCentred("May 20")
    }

    // C17
    @Test
    fun flicking_rollsBackThroughMonthsAndYears_andReadsOnlyWhereItStops() {
        render(wholeWeek(LocalDate(2026, 1, 20)))

        repeat(4) { spinner.performTouchInput { swipeRight(durationMillis = 60) } }
        rule.waitForIdle()

        assertTrue("Stopped at $calls", week.centre < LocalDate(2025, 12, 29))
        assertTrue("$calls", calls.size <= 4)
        rule.onNodeWithText(", ${week.centre.year}", substring = true).assertExists()
    }

    // C18
    @Test
    fun daysAfterToday_neverReachTheMiddle() {
        render()

        spinner.performTouchInput { swipeLeft(durationMillis = 60) }
        rule.waitForIdle()

        assertCentred("May 21")
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun rightToLeft_theDaysMoveTheOtherWay() {
        render(direction = LayoutDirection.Rtl)
        dragDays(-2f)
        assertEquals(listOf("day 2026-05-19"), calls)
    }

    // C19, C21: waiting for one week, the next spin starts from where the spinner stands.
    @Test
    fun whileADayIsRead_theTotalIsUnread_andTheSpinnerIsNotPulledBack() {
        render()
        answers = false

        dragDays(5f)
        assertCentred("May 16")
        rule.onNodeWithText("–").assertExists()
        dragDays(3f)

        assertCentred("May 13")
        assertEquals(listOf("day 2026-05-16", "day 2026-05-13"), calls)
    }

    // C20: the day asked for may never reach the screen when the read fails at once.
    @Test
    fun afterAFailedRead_theSpinnerReturnsToTheListedDay() {
        val failing =
            JournalListActions(onDay = { week = week.copy(centreReturns = week.centreReturns + 1) })
        week = wholeWeek(today)
        rule.setContent { ProExpenseTheme { JournalWeekStrip(week = week, actions = failing) } }

        repeat(2) {
            dragDays(3f)
            rule.waitForIdle()
            assertCentred("May 21")
        }
    }

    // C22
    @Test
    fun thisWeek_inTheMiddleOfASpin_returnsToToday() {
        render()
        rule.mainClock.autoAdvance = false
        spinner.performTouchInput { swipeRight(durationMillis = 60) }
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithText("This week").performClick()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertCentred("May 21")
        assertEquals(listOf("this week"), calls)
        rule.onAllNodesWithText("This week").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
    }

    @Test
    fun thisWeek_isOffered_wheneverTheWholeCurrentWeekIsNotListed() {
        render(oneDay(today))
        rule.onNodeWithText("This week").performClick()
        rule.onNodeWithText("This week").assertDoesNotExist()

        week = wholeWeek(LocalDate(2024, 2, 7))
        rule.waitForIdle()
        assertCentred("Feb 7, 2024")
        rule.onNodeWithText("This week").performClick()
        rule.waitForIdle()
        assertCentred("May 21")
    }

    // R18
    @Test
    fun withReduceMotion_thisWeekAppliesAtOnce() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        render(wholeWeek(LocalDate(2026, 5, 14)))
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("This week").performClick()
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        assertCentred("May 21")
    }

    // C23
    @Test
    fun tappingADayBesideTheMiddle_centresIt_andTappingTheMiddle_switchesWithItsWeek() {
        render()

        day("May 19").performClick()
        assertCentred("May 19")
        day("May 19").performClick()
        day("May 19").performClick()

        assertEquals(listOf("day 2026-05-19", "toggle", "toggle"), calls)
        assertCentred("May 19")
    }

    // C25
    @Test
    fun anArrow_rollsToTheSameWeekdayInTheWeekBefore() {
        render()
        rule.onNodeWithContentDescription("Previous week").performClick()
        assertEquals(listOf("week -1"), calls)
        assertCentred("May 14")
        rule.onNodeWithText("May 11 – 17").assertExists()
    }

    @Test
    fun anArrow_inTheMiddleOfASpin_countsFromTheDaysInView() {
        render()
        rule.mainClock.autoAdvance = false
        spinner.performTouchInput { swipeRight(durationMillis = 60) }
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithContentDescription("Previous week").performClick()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        val passed = LocalDate.parse(calls.first().removePrefix("day "))
        assertEquals(listOf("day $passed", "week -1"), calls)
        assertEquals(JournalWeek.shiftWeeks(passed, -1), week.centre)
    }

    // REQ-UI-3 R3
    @Test
    fun holdingADay_reportsIt_butNotADayAfterToday() {
        render()
        day("May 20").performTouchInput { longClick() }
        day("May 23").performTouchInput { longClick() }
        day("May 23").performClick()
        assertEquals(listOf("hold 2026-05-20"), calls)
    }

    // C24: the longest dates, the return button and a very large total, in the room the page leaves.
    private fun assertOneHeight(fontScale: Float) {
        week = wholeWeek(today)
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme {
                    Box(Modifier.padding(horizontal = ProExpenseTheme.dimensions.screenPadding).testTag("strip")) {
                        JournalWeekStrip(week = week, actions = actions)
                    }
                }
            }
        }

        fun height() = rule.onNodeWithTag("strip").getUnclippedBoundsInRoot().height
        val resting = height()
        listOf(LocalDate(2025, 12, 31), LocalDate(2024, 9, 28), LocalDate(2026, 4, 30)).forEach {
            week = wholeWeek(today).copy(centre = it)
            rule.waitForIdle()
            assertEquals("Being read at $it", resting, height())
            week = oneDay(it)
            rule.waitForIdle()
            assertEquals("At $it", resting, height())
        }
        week = oneDay(today).copy(total = "MMK 999,999,999.99")
        rule.waitForIdle()
        val tall = height()
        week = week.copy(centre = LocalDate(2025, 12, 31))
        rule.waitForIdle()
        assertEquals(tall, height())
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun theCardKeepsItsHeight_whateverTheDates() = assertOneHeight(fontScale = 1f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun theCardKeepsItsHeight_withVeryLargeText() = assertOneHeight(fontScale = 2f)

    @Test
    fun everyDay_hasTheSameTapArea() {
        render()
        val sizes = (18..24).map { day("May $it").getUnclippedBoundsInRoot() }.map { it.width to it.height }
        assertEquals("$sizes", 1, sizes.toSet().size)
        assertTrue("$sizes", sizes.first().second.value >= 48f)
    }
}
