package com.arduia.expense.ui.home

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.preview.previewHomeWeekOldestEmpty
import com.arduia.expense.ui.preview.previewHomeWeekPast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-2 R13–R21 (C12–C17, C19–C25): the week card turns gestures into the right actions —
 * swipe steps a day (mirrored in RTL), long-press adds for that day, the caption opens Journal, a
 * held day shows its value, the header steps weeks — and days after today stay inert.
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

    private val steps = mutableListOf<Int>()
    private val weekShifts = mutableListOf<Int>()
    private val added = mutableListOf<Int>()
    private val opened = mutableListOf<Int>()
    private val selected = mutableListOf<Int>()
    private var backToThisWeek = 0

    private val actions =
        HomeWeekActions(
            onStepDay = { steps += it },
            onShiftWeek = { weekShifts += it },
            onBackToThisWeek = { backToThisWeek++ },
            onAddForDay = { added += it },
            onOpenDay = { opened += it },
        )

    private fun render(
        week: HomeWeekState = previewHomeWeek,
        selectedIndex: Int = previewHomeWeek.todayIndex,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                ProExpenseTheme {
                    Box(Modifier.padding(16.dp)) {
                        HomeWeekCard(
                            week = week,
                            selectedIndex = selectedIndex,
                            onSelectDay = { selected += it },
                            whyExpanded = false,
                            onToggleWhy = {},
                            actions = actions,
                        )
                    }
                }
            }
        }
    }

    private fun bar(index: Int) =
        previewHomeWeek.days[index].let { day ->
            rule.onNodeWithContentDescription(if (day.isFuture) day.caption else "${day.caption}, ${day.totalLabel}")
        }

    @Test
    fun swipeTowardStart_stepsToPreviousDay_C12() {
        render()

        bar(1).performTouchInput { swipeLeft() }

        assertEquals(listOf(-1), steps)
    }

    @Test
    fun swipeTowardEndFromToday_doesNothing_C13() {
        render()

        bar(1).performTouchInput { swipeRight() }

        assertTrue("Thu is after today, so no step: $steps", steps.isEmpty())
    }

    @Test
    fun swipeFromMonday_stillStepsIntoThePreviousWeek_C14() {
        render(selectedIndex = 0)

        bar(1).performTouchInput { swipeLeft() }

        assertEquals(listOf(-1), steps)
    }

    @Test
    fun rtl_mirrorsTheSwipe_C25() {
        render(layoutDirection = LayoutDirection.Rtl)

        bar(1).performTouchInput { swipeRight() }

        assertEquals(listOf(-1), steps)
    }

    @Test
    fun longPressPastDay_addsForThatDay_C19() {
        render()

        bar(1).performTouchInput { longClick() }

        assertEquals(listOf(1), added)
    }

    @Test
    fun futureDay_ignoresTapAndLongPress_C20() {
        render()

        bar(4).assertIsNotEnabled()
        bar(4).performTouchInput { longClick() }
        bar(4).performClick()

        assertTrue("future day added: $added", added.isEmpty())
        assertTrue("future day selected: $selected", selected.isEmpty())
    }

    @Test
    fun tapCaption_opensSelectedDayInJournal_C21() {
        render(selectedIndex = 1)

        rule.onNodeWithContentDescription("Open Tue · May 24 in Journal").performClick()

        assertEquals(listOf(1), opened)
    }

    @Test
    fun holdingADay_showsItsValueAndHint_afterTheDelay_C22() {
        val tuesday = previewHomeWeek.days[1]
        val hint = "${tuesday.totalLabel} · hold to add"
        render()
        rule.mainClock.autoAdvance = false

        bar(1).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(HOLD_BEFORE_LABEL_MILLIS)
        rule.onNodeWithText(hint).assertDoesNotExist()
        rule.mainClock.advanceTimeBy(HOLD_PAST_LABEL_MILLIS)
        rule.onNodeWithText(hint).assertExists()

        bar(1).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(HOLD_PAST_LABEL_MILLIS)
        rule.onNodeWithText(hint).assertDoesNotExist()
        assertTrue("a hold released before the long-press time only selects: $added", added.isEmpty())
    }

    @Test
    fun accessibility_offersStepAndAddActions_C24() {
        render()

        val today = bar(previewHomeWeek.todayIndex).fetchSemanticsNode()
        val customActions =
            today.config
                .getOrNull(SemanticsActions.CustomActions)
                .orEmpty()
                .map { it.label }
        // Wed is today: a previous day exists, the next one (Thu) is in the future.
        assertEquals(listOf("Previous day"), customActions)
        val longClick = today.config.getOrNull(SemanticsActions.OnLongClick)
        assertNotNull(longClick)
        assertEquals("Add entry on Wed · May 25", longClick?.label)

        rule.onNodeWithContentDescription("Open Wed · May 25 in Journal").assertExists()
    }

    @Test
    fun accessibilityPreviousDay_stepsLikeASwipe_C24() {
        render()

        val today = bar(previewHomeWeek.todayIndex).fetchSemanticsNode()
        val previous = today.config[SemanticsActions.CustomActions].single { it.label == "Previous day" }
        rule.runOnUiThread { previous.action() }

        assertEquals(listOf(-1), steps)
    }

    @Test
    fun currentWeek_nextIsDisabled_previousShiftsBack_noThisWeekPill_C15() {
        render()

        rule.onNodeWithContentDescription("Next week").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Previous week").assertIsEnabled().performClick()
        rule.onNodeWithText("THIS WEEK").assertExists()
        rule.onNodeWithText("This week").assertDoesNotExist()

        assertEquals(listOf(-1), weekShifts)
    }

    @Test
    fun pastWeek_showsRange_andThisWeekPillReturns_C16() {
        render(week = previewHomeWeekPast, selectedIndex = 2)

        rule.onNodeWithText(previewHomeWeekPast.rangeLabel.uppercase()).assertExists()
        rule.onNodeWithContentDescription("Next week").assertIsEnabled().performClick()
        rule.onNodeWithText("This week").performClick()

        assertEquals(listOf(1), weekShifts)
        assertEquals(1, backToThisWeek)
    }

    @Test
    fun oldestWeek_previousIsDisabled_C17() {
        render(week = previewHomeWeekOldestEmpty, selectedIndex = 6)

        rule.onNodeWithContentDescription("Previous week").assertIsNotEnabled()
    }

    @Test
    fun reduceMotion_barsAppearAtFullHeightImmediately_C23() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.mainClock.autoAdvance = false
        render()
        rule.mainClock.advanceTimeByFrame()

        val first = bar(0).captureToImage().asAndroidBitmap()
        rule.mainClock.advanceTimeBy(ANIMATION_DONE_MILLIS)
        val settled = bar(0).captureToImage().asAndroidBitmap()

        assertTrue("bar was still growing with reduce motion on", first.sameAs(settled))
    }

    @Test
    fun withMotion_barsGrowFromTheBaseline_R19() {
        rule.mainClock.autoAdvance = false
        render()
        rule.mainClock.advanceTimeByFrame()

        val first = bar(0).captureToImage().asAndroidBitmap()
        rule.mainClock.advanceTimeBy(ANIMATION_DONE_MILLIS)
        val settled = bar(0).captureToImage().asAndroidBitmap()

        assertFalse("bar did not grow", first.sameAs(settled))
    }

    private companion object {
        const val HOLD_BEFORE_LABEL_MILLIS = 60L
        const val HOLD_PAST_LABEL_MILLIS = 120L
        const val ANIMATION_DONE_MILLIS = 1_000L
    }
}
