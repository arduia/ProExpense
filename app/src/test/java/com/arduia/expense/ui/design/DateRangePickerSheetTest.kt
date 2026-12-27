package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FAKE_KEYBOARD_DP
import com.arduia.expense.testing.drawBehindSystemBars
import com.arduia.expense.testing.openFakeKeyboard
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-UI-4: what a tap, the keyboard, back and Clear do in the shared date range picker.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class DateRangePickerSheetTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private var saved by mutableStateOf<DateSpan?>(null)
    private var used: DateSpan? = null
    private var formBacks = 0

    private val junRange = DateSpan(LocalDate(2024, 6, 12), LocalDate(2024, 6, 18))

    @androidx.compose.runtime.Composable
    private fun Host(kind: DateRangeKind) {
        ProExpenseTheme {
            Box(Modifier.fillMaxSize()) {
                BasicTextField(value = "Beach", onValueChange = {}, modifier = Modifier.testTag("name"))
                // The form's own handler, as a plan form registers one once something is typed.
                BackHandler { formBacks++ }
                DateRangePickerSheet(
                    visible = visible,
                    title = "Trip dates",
                    initial = saved,
                    kind = kind,
                    onUse = {
                        used = it
                        saved = it
                    },
                    onClear = { saved = null },
                    onDismiss = { visible = false },
                    today = LocalDate(2024, 5, 25),
                    calendarStart = CalendarStart(firstDayOfWeek = 7),
                )
            }
        }
    }

    private fun open(
        initial: DateSpan? = null,
        kind: DateRangeKind = DateRangeKind.Plan,
    ) {
        saved = initial
        rule.runOnUiThread { rule.activity.drawBehindSystemBars() }
        rule.setContent { Host(kind) }
        rule.waitForIdle()
    }

    private fun day(description: String) = rule.onNodeWithContentDescription(description)

    private fun use() = rule.onNodeWithTag(DATE_RANGE_USE_TAG)

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun r2_c12_opensOnTodayReadyToUse() {
        open()

        rule.onNodeWithTag(DATE_RANGE_START_TAG).assertIsSelected().assertTextContains("Sat, May 25")
        rule.onNodeWithTag(DATE_RANGE_END_TAG).assertIsNotSelected().assertTextContains("Same day")
        rule.onNodeWithText("Clear").assertDoesNotExist()
        use().assertIsEnabled().assertTextContains("Use May 25 · 1 day").performClick()
        rule.waitForIdle()

        assertEquals(DateSpan(LocalDate(2024, 5, 25), LocalDate(2024, 5, 25)), used)
        assertTrue(!visible)
    }

    @Test
    fun c1_startThenEndThenUse() {
        open()
        rule.onNodeWithContentDescription("Next month").performClick()
        rule.waitForIdle()
        day("Wednesday, June 12, 2024").performClick()
        rule.onNodeWithTag(DATE_RANGE_END_TAG).assertIsSelected()
        day("Tuesday, June 18, 2024").performClick()

        use().assertTextContains("Use Jun 12 – Jun 18 · 7 days").performClick()
        assertEquals(junRange, used)
    }

    @Test
    fun c2_tappingEndClearsNothingAndMovesOnlyTheEnd() {
        open(junRange)
        rule.onNodeWithTag(DATE_RANGE_END_TAG).performClick()
        use().assertTextContains("Use Jun 12 – Jun 18 · 7 days")
        day("Thursday, June 20, 2024").performClick()

        use().assertTextContains("Use Jun 12 – Jun 20 · 9 days")
    }

    @Test
    fun c7_theOtherYearIsWritten() {
        open(DateSpan(LocalDate(2024, 12, 30), LocalDate(2025, 1, 2)))

        use().assertTextContains("Use Dec 30 – Jan 2, 2025 · 4 days")
        rule.onNodeWithTag(DATE_RANGE_END_TAG).assertTextContains("Thu, Jan 2, 2025")
    }

    @Test
    fun r6_aQuickChoiceSetsBothDatesAndStaysOpen() {
        open()
        rule.onNodeWithText("Next weekend").performClick()

        rule.onNodeWithText("Next weekend").assertIsSelected()
        rule.onNodeWithText("June 2024").assertIsDisplayed()
        use().assertTextContains("Use Jun 1 – Jun 2 · 2 days")
        assertNull(used)
        assertTrue(visible)
    }

    @Test
    fun c6_theJournalReopensOnLastMonth() {
        open(DateSpan(LocalDate(2024, 4, 1), LocalDate(2024, 4, 30)), DateRangeKind.History)

        rule.onNodeWithText("Last month").assertIsSelected()
        rule.onNodeWithText("April 2024").assertIsDisplayed()
    }

    @Test
    fun r7_swipingChangesTheMonthAndKeepsTheDates() {
        open(junRange)
        day("Wednesday, June 12, 2024").performTouchInput { swipeLeft(startX = 0f, endX = -150f) }
        rule.waitForIdle()
        rule.onNodeWithText("July 2024").assertIsDisplayed()
        day("Friday, July 12, 2024").performTouchInput { swipeRight(startX = 0f, endX = 150f) }
        rule.waitForIdle()

        rule.onNodeWithText("June 2024").assertIsDisplayed()
        use().assertTextContains("Use Jun 12 – Jun 18 · 7 days")
    }

    @Test
    fun r8_c8_openingDropsTheFieldAndTheButtonStaysAboveTheKeyboard() {
        // A phone is in touch mode; without it Android hands focus straight back to the only field.
        rule.runOnUiThread { rule.activity.window.setLocalFocus(true, true) }
        visible = false
        open(junRange)
        rule.onNodeWithTag("name").performClick()
        rule.onNodeWithTag("name").assertIsFocused()
        visible = true
        rule.waitForIdle()
        rule.onNodeWithTag("name").assertIsNotFocused()

        rule.runOnUiThread { rule.activity.openFakeKeyboard() }
        rule.waitForIdle()

        val bottom = use().getBoundsInRoot().bottom
        val limit = (ProArtboard.PIXEL_9_PRO_HEIGHT_DP - FAKE_KEYBOARD_DP).dp
        assertTrue("Button ends at $bottom, keyboard starts at $limit", bottom <= limit)
        assertTrue(rule.onNodeWithText("Trip dates").getBoundsInRoot().top >= 0.dp)
    }

    @Test
    fun c9_systemBackClosesOnlyThePickerAndKeepsTheDates() {
        visible = false
        open(junRange)
        visible = true
        rule.waitForIdle()
        day("Thursday, June 20, 2024").performClick()
        systemBack()

        assertTrue(!visible)
        assertEquals(junRange, saved)
        assertEquals(0, formBacks)
        systemBack()
        assertEquals(1, formBacks)
    }

    @Test
    fun r10_closeKeepsTheDates() {
        open(junRange)
        day("Thursday, June 20, 2024").performClick()
        rule.onNodeWithContentDescription("Close").performClick()

        assertTrue(!visible)
        assertEquals(junRange, saved)
        assertNull(used)
    }

    @Test
    fun r10_reopeningStartsFromTheSavedDates() {
        open(junRange)
        day("Thursday, June 20, 2024").performClick()
        rule.onNodeWithContentDescription("Close").performClick()
        rule.waitForIdle()
        visible = true
        rule.waitForIdle()

        use().assertTextContains("Use Jun 12 – Jun 18 · 7 days")
    }

    @Test
    fun r9_clearRemovesTheDatesAndCloses() {
        open(junRange)
        rule.onNodeWithText("Clear").performClick()

        assertNull(saved)
        assertTrue(!visible)
    }

    @Test
    fun r9_clearNeverAppearsWhileTheSheetLeavesAfterUse() {
        open()
        rule.mainClock.autoAdvance = false
        use().performClick()
        repeat(FRAMES_OF_THE_EXIT) {
            rule.mainClock.advanceTimeByFrame()
            rule.onNodeWithText("Clear").assertDoesNotExist()
        }
    }

    @Test
    fun r12_daysAreReadOutWithTheirPartInTheRange() {
        open(junRange)

        day("Wednesday, June 12, 2024").assertState("Start date").assertIsSelected()
        day("Friday, June 14, 2024").assertState("In range").assertIsSelected()
        day("Tuesday, June 18, 2024").assertState("End date").assertIsSelected()
        day("Wednesday, June 19, 2024").assertIsNotSelected()
    }

    @Test
    fun r12_todayIsNamed() {
        open()
        day("Today, Saturday, May 25, 2024").assertState("Start and end date")
    }

    @Test
    fun r1_plansAndTheJournalDrawTheSameSizes() {
        var kind by mutableStateOf(DateRangeKind.Plan)
        saved = junRange
        rule.setContent { Host(kind) }
        rule.waitForIdle()

        fun sizes() =
            listOf(
                rule.onNodeWithTag(DATE_RANGE_START_TAG),
                rule.onNodeWithTag(DATE_RANGE_END_TAG),
                rule.onNodeWithText("Today"),
                use(),
            ).map { it.getBoundsInRoot().size }

        val plan = sizes()
        assertEquals("Start and End differ in height", plan[0].height, plan[1].height)
        // An odd width leaves one field a pixel wider.
        assertEquals("Start and End differ in width", plan[0].width.value, plan[1].width.value, 1f)
        kind = DateRangeKind.History
        rule.waitForIdle()
        assertEquals(plan, sizes())
    }

    @Test
    fun rotationKeepsTheUnsavedChoice() {
        saved = junRange
        val restoration = StateRestorationTester(rule)
        restoration.setContent { Host(DateRangeKind.Plan) }
        day("Thursday, June 13, 2024").performClick()
        restoration.emulateSavedInstanceStateRestore()

        use().assertTextContains("Use Jun 13 – Jun 18 · 6 days")
        rule.onNodeWithTag(DATE_RANGE_END_TAG).assertIsSelected()
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertState(value: String) =
        assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value))

    private companion object {
        const val FRAMES_OF_THE_EXIT = 40
    }
}
