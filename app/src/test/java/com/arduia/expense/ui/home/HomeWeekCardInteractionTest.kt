package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.WEEK_CHART_TAG
import com.arduia.expense.ui.design.initialBarGrowth
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-5 (C8–C21) and US-HOME-5: the week card turns touches into the right state and actions, and no
 * in-between state ever shows an empty week or another week's filter.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeWeekCardInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var selected by mutableStateOf(FRIDAY)
    private var category by mutableStateOf<String?>(null)
    private var menuOpen by mutableStateOf(false)
    private var week by mutableStateOf<HomeWeekState>(WeekFixtures.past)

    private val openedDays = mutableListOf<Int>()
    private val openedEntries = mutableListOf<String>()
    private val shownWeeks = mutableListOf<Int>()
    private val frames = mutableListOf<Pair<Int, String?>>()

    private val actions =
        HomeWeekActions(
            onShowWeek = { offset ->
                shownWeeks += offset
                week = WeekFixtures.week(offset = offset)
            },
            onOpenDay = { openedDays += it },
            onOpenEntry = { openedEntries += it },
        )

    private val ticks = mutableListOf<HapticFeedbackType>()
    private val recorder =
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                ticks += hapticFeedbackType
            }
        }

    private fun render(layoutDirection: LayoutDirection = LayoutDirection.Ltr) {
        rule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalHapticFeedback provides recorder,
            ) {
                ProExpenseTheme {
                    Box(Modifier.padding(16.dp)) {
                        HomeWeekCard(
                            week = week,
                            selectedIndex = selected,
                            onSelectDay = { selected = it },
                            actions = actions,
                            selectedCategory = category,
                            onSelectCategory = { category = it },
                            isMenuOpen = menuOpen,
                            onMenuOpenChange = { menuOpen = it },
                        )
                    }
                    SideEffect { frames += week.weekOffset to category }
                }
            }
        }
    }

    private fun chart() = rule.onNodeWithTag(WEEK_CHART_TAG)

    /** The centre of cell [index], counting from the left edge. */
    private fun TouchInjectionScope.cell(index: Int) = Offset(width / 7f * (index + 0.5f), height / 2f)

    private fun assertText(text: String) {
        rule.onNodeWithText(text).assertIsDisplayed()
    }

    @Test
    fun atRest_averageTotalAndChangeAreShown_C1() {
        render()

        assertText("$25.35")
        assertText("$177.50 spent · $18.20 more than the week before")
    }

    @Test
    fun currentWeek_comparesTheSameDays_C2() {
        week = WeekFixtures.current
        selected = 3
        render()

        assertText("$19.20")
        assertText("$76.80 spent · $12.20 less than by Thu last week")
    }

    @Test
    fun sliding_readsEachDay_andLiftingKeepsTheLast_C8() {
        render()

        chart().performTouchInput {
            down(cell(4))
            moveTo(cell(5))
        }
        assertText("$35.50")
        assertText("$10.15 above the average")
        chart().performTouchInput { up() }

        assertEquals(SATURDAY, selected)
        assertText("$25.35")
        assertText("$35.50 · 4 entries")
    }

    // R19: one light tick for each change of day, none for a scroll of the page.
    @Test
    fun sliding_ticksOncePerDay_andAScrollNotAtAll_C5() {
        render()

        chart().performTouchInput {
            down(cell(1))
            listOf(2, 3, 4, 5).forEach { moveTo(cell(it)) }
            up()
        }
        rule.waitForIdle()
        val afterSlide = ticks.size
        chart().performTouchInput {
            down(cell(0))
            moveBy(Offset(0f, 200f))
            up()
        }

        // Four changes of day after the finger starts moving, four ticks.
        assertEquals(4, afterSlide)
        assertEquals(afterSlide, ticks.size)
    }

    @Test
    fun rtl_mirrorsTheBars_C24() {
        render(LayoutDirection.Rtl)

        chart().performTouchInput { click(cell(0)) }

        assertEquals("the leftmost bar is Sunday", SUNDAY, selected)
    }

    @Test
    fun aVerticalDrag_selectsNothing_C10() {
        render()

        chart().performTouchInput {
            down(cell(1))
            moveTo(cell(1) + Offset(0f, DRAG_PX))
            up()
        }

        assertEquals(FRIDAY, selected)
        assertText("$25.35")
    }

    // REQ-HOME-5 R11: holding only reads the day; the card adds nothing.
    @Test
    fun holdingADay_onlyShowsIt_andLiftingSelectsIt_C8() {
        render()
        rule.mainClock.autoAdvance = false

        chart().performTouchInput { down(cell(2)) }
        rule.mainClock.advanceTimeBy(PAST_REST_MILLIS * 2)
        rule.mainClock.advanceTimeBy(PAST_LONG_PRESS_MILLIS)
        assertText("$4.65 above the average")
        chart().performTouchInput { up() }
        rule.mainClock.advanceTimeBy(PAST_REST_MILLIS)

        assertEquals(WEDNESDAY, selected)
    }

    @Test
    fun aFutureDay_ignoresTapAndHold() {
        week = WeekFixtures.current
        selected = 3
        render()

        chart().performTouchInput {
            down(cell(5))
            advanceEventTime(LONG_HOLD_MILLIS)
            up()
        }

        assertEquals(3, selected)
    }

    // REQ-HOME-5 R5: one category has nothing to compare or filter, so no strip, and no filter stays on it.
    @Test
    fun aWeekWithOneCategory_showsNoStrip_andKeepsNoFilter_C3() {
        week = WeekFixtures.oneCategory
        category = "food"
        render()
        rule.waitForIdle()

        assertEquals(null, category)
        rule.onNodeWithContentDescription("of the week", substring = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("Show all categories").assertDoesNotExist()
    }

    @Test
    fun choosingACategory_filtersTheWeek_andTheCrossClearsIt_C9() {
        render()

        rule.onNodeWithContentDescription("Fun, $46, 26% of the week").performClick()
        assertText("$46")
        assertText("26% of the week · $6.57 a day")
        rule.onNodeWithContentDescription("Biggest: Concert ticket").assertIsDisplayed()
        rule.onNodeWithContentDescription("Fri · May 20, $28, 3 entries").assertExists()

        rule.onNodeWithContentDescription("Show all categories").performClick()

        assertEquals(null, category)
        assertText("$25.35")
    }

    @Test
    fun categoryAndSlide_showsThatDaysShare_C14() {
        category = "entertainment"
        render()

        chart().performTouchInput { down(cell(4)) }
        rule.mainClock.advanceTimeBy(PAST_REST_MILLIS)
        chart().performTouchInput { moveTo(cell(5)) }

        assertText("$18")
        assertText("of $35.50 that day")
    }

    @Test
    fun theBiggestExpense_opensThatEntry_C15() {
        category = "entertainment"
        render()

        rule.onNodeWithContentDescription("Biggest: Concert ticket").performClick()

        assertEquals(listOf("20-entertainment-2800-Concert ticket"), openedEntries)
    }

    @Test
    fun theDayLink_opensJournal_C15() {
        render()

        rule.onNodeWithContentDescription("Open Fri · May 20 in Journal").performClick()

        assertEquals(listOf(FRIDAY), openedDays)
    }

    @Test
    fun aWeekWithoutTheChosenCategory_forgetsIt_C11() {
        category = "entertainment"
        render()

        week = WeekFixtures.oneCategory
        rule.waitForIdle()

        assertEquals(null, category)
    }

    @Test
    fun back_closesTheMenu_andShowsNoOtherWeek_C17() {
        menuOpen = true
        render()

        Espresso.pressBack()
        rule.waitForIdle()

        assertFalse(menuOpen)
        assertEquals(emptyList<Int>(), shownWeeks)
    }

    @Test
    fun theMenu_listsEveryWeek_andAChoiceShowsIt_C16() {
        render()

        rule.onNodeWithContentDescription("Last week, May 16–22, choose week").performClick()
        rule.onNodeWithContentDescription("May 2–8, $171.90").assertExists()
        rule.onNodeWithContentDescription("This week, May 23–29, $76.80").performScrollTo().performClick()

        assertEquals(listOf(0), shownWeeks)
        assertFalse(menuOpen)
        rule.onNodeWithContentDescription("This week, May 23–29, choose week").assertIsDisplayed()
    }

    @Test
    fun changingWeek_neverShowsAnotherWeeksFilter_C16() {
        category = "entertainment"
        menuOpen = true
        render()
        frames.clear()

        rule.onNodeWithContentDescription("May 9–15, $159.30").performClick()
        rule.waitForIdle()

        // May 9–15 has no Fun: the card shows its whole week, never an empty filtered one.
        rule.onNodeWithText("$159.30 spent · $12.60 less than the week before").assertIsDisplayed()
        rule.onNodeWithContentDescription("Show all categories").assertDoesNotExist()
        assertTrue("frames: $frames", frames.all { it.first == -2 })
    }

    @Test
    fun screenReader_getsStepActionsOnly_C21() {
        render()

        val friday =
            rule.onNodeWithContentDescription("Fri · May 20, $41, 3 entries").fetchSemanticsNode()
        val labels =
            friday.config
                .getOrNull(SemanticsActions.CustomActions)
                .orEmpty()
                .map { it.label }

        assertEquals(listOf("Previous day", "Next day"), labels)
    }

    // A paused test clock draws no frame, so the growth rule is checked where it is decided.
    @Test
    fun reduceMotion_barsStartAtFullHeight_C20() {
        assertEquals(1f, initialBarGrowth(reduceMotion = true))
        assertEquals(0f, initialBarGrowth(reduceMotion = false))
    }

    private companion object {
        const val WEDNESDAY = 2
        const val FRIDAY = 4
        const val SATURDAY = 5
        const val SUNDAY = 6
        const val DRAG_PX = 300f
        const val BEFORE_REST_MILLIS = 60L
        const val PAST_REST_MILLIS = 120L
        const val PAST_LONG_PRESS_MILLIS = 600L
        const val LONG_HOLD_MILLIS = 800L
    }
}
