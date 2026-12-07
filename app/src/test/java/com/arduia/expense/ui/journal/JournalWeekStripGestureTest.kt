package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.arduia.expense.feature.history.ui.JournalWeekStrip
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-UI-3 R1 (C1–C3), R2 (C4), R3 (C5, C6): the Journal week strip's swipe, This-week pill and
 * hold-a-day gestures, as callbacks.
 */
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

    private val shifts = mutableListOf<Int>()
    private val held = mutableListOf<LocalDate>()
    private val clicked = mutableListOf<LocalDate>()
    private var thisWeekTaps = 0

    private fun render(
        weekStart: LocalDate,
        today: LocalDate = LocalDate(2026, 5, 27),
    ) {
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.testTag("strip")) {
                    JournalWeekStrip(
                        weekStart = weekStart,
                        today = today,
                        selectedDay = null,
                        onDayClick = { clicked += it },
                        onWeekShift = { shifts += it },
                        onDayLongClick = { held += it },
                        onThisWeek = { thisWeekTaps++ },
                    )
                }
            }
        }
    }

    @Test
    fun swipeTowardTheStart_onAPastWeek_stepsBack_andTowardTheEnd_stepsForward() {
        render(weekStart = LocalDate(2026, 5, 18))

        rule.onNodeWithTag("strip").performTouchInput { swipeLeft() }
        rule.onNodeWithTag("strip").performTouchInput { swipeRight() }

        assertEquals(listOf(-1, 1), shifts)
    }

    @Test
    fun swipeTowardTheEnd_onTheCurrentWeek_doesNothing() {
        render(weekStart = LocalDate(2026, 5, 25))

        rule.onNodeWithTag("strip").performTouchInput { swipeRight() }

        assertEquals(emptyList<Int>(), shifts)
    }

    @Test
    fun thisWeekPill_isShownOnlyAwayFromTheCurrentWeek_andJumpsBack() {
        render(weekStart = LocalDate(2026, 5, 18))

        rule.onNodeWithText("This week").performClick()

        assertEquals(1, thisWeekTaps)
    }

    @Test
    fun thisWeekPill_isAbsentOnTheCurrentWeek() {
        render(weekStart = LocalDate(2026, 5, 25))

        rule.onNodeWithText("This week").assertDoesNotExist()
    }

    @Test
    fun holdingAPastDay_reportsThatDay_andATapStillSelectsIt() {
        render(weekStart = LocalDate(2026, 5, 18))

        rule.onNodeWithContentDescription("May 20").performTouchInput { longClick() }
        rule.onNodeWithContentDescription("May 21").performClick()

        assertEquals(listOf(LocalDate(2026, 5, 20)), held)
        assertEquals(listOf(LocalDate(2026, 5, 21)), clicked)
    }

    @Test
    fun holdingADayAfterToday_doesNothing() {
        render(weekStart = LocalDate(2026, 5, 25))

        rule.onNodeWithContentDescription("May 29").performTouchInput { longClick() }

        assertEquals(emptyList<LocalDate>(), held)
    }
}
