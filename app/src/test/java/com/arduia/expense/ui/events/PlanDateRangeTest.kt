package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.feature.plan.ui.EventsFlow
import com.arduia.expense.feature.plan.ui.PlanPageState
import com.arduia.expense.feature.plan.ui.detail.previewEventPage
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.DATE_RANGE_END_TAG
import com.arduia.expense.ui.design.DATE_RANGE_USE_TAG
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

// REQ-UI-4 R1, R9, R10, R13 (C9, C11, C12): the day picked for a plan is the day saved, in every zone.
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class PlanDateRangeTest(
    private val zoneId: String,
) {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val systemZone = TimeZone.getDefault()
    private val zone = kotlinx.datetime.TimeZone.of(zoneId)
    private var saved: Pair<Long?, Long?>? = null

    @Before
    fun moveToZone() = TimeZone.setDefault(TimeZone.getTimeZone(zoneId))

    @After
    fun restoreZone() = TimeZone.setDefault(systemZone)

    private fun Long.localDay() = Instant.fromEpochMilliseconds(this).toLocalDateTime(zone).date

    private fun editPlan(
        start: LocalDate?,
        end: LocalDate? = start,
    ) {
        val form =
            EventCreateFormState(
                isEdit = true,
                name = "Wedding",
                budgetRaw = "500",
                hasDates = start != null,
                startEpochMillis = start?.atStartOfDayIn(zone)?.toEpochMilliseconds() ?: 0L,
                endEpochMillis = end?.atStartOfDayIn(zone)?.toEpochMilliseconds() ?: 0L,
                startLabel = "Jun 12",
                endLabel = "Jun 18",
            )
        rule.setContent {
            ProExpenseTheme {
                EventsFlow(
                    onTabSelected = {},
                    onAddClick = {},
                    events = previewEventList,
                    planPage = { PlanPageState(previewEventPage) },
                    initialSelectedEventId = "bali",
                    eventEditForms = mapOf("bali" to form),
                    onUpdateEvent = { _, _, _, from, to, _, _, onSaved ->
                        saved = from to to
                        onSaved(true)
                    },
                )
            }
        }
        rule.onNodeWithContentDescription("More options").performClick()
        rule.onNodeWithText("Edit plan").performClick()
        rule.waitForIdle()
    }

    private fun savedDays(): Pair<LocalDate?, LocalDate?> {
        rule.onNodeWithText("Save changes").performClick()
        return rule.runOnIdle { saved?.first?.localDay() to saved?.second?.localDay() }
    }

    @Test
    fun c11_theSavedDaysAreTheDaysPicked() {
        editPlan(LocalDate(2024, 6, 12), LocalDate(2024, 6, 18))
        rule.onNodeWithText("Jun 12 – Jun 18").performScrollTo().performClick()
        rule.onNodeWithTag(DATE_RANGE_END_TAG).performClick()
        rule.onNodeWithContentDescription("Thursday, June 20, 2024").performClick()
        rule.onNodeWithTag(DATE_RANGE_USE_TAG).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Jun 12 – Jun 20").assertExists()
        assertEquals(LocalDate(2024, 6, 12) to LocalDate(2024, 6, 20), savedDays())
    }

    @Test
    fun r13_openingAndUsingWithoutAChangeMovesNothing() {
        editPlan(LocalDate(2024, 6, 12), LocalDate(2024, 6, 18))
        rule.onNodeWithText("Jun 12 – Jun 18").performScrollTo().performClick()
        rule.onNodeWithTag(DATE_RANGE_USE_TAG).performClick()
        rule.waitForIdle()

        assertEquals(LocalDate(2024, 6, 12) to LocalDate(2024, 6, 18), savedDays())
    }

    @Test
    fun c12_usingRightAwayGivesAOneDayPlanToday() {
        editPlan(start = null)
        rule.onNodeWithText("Add dates").performScrollTo().performClick()
        rule.onNodeWithTag(DATE_RANGE_USE_TAG).performClick()
        rule.waitForIdle()

        val today = Clock.System.todayIn(zone)
        assertEquals(today to today, savedDays())
    }

    @Test
    fun r9_clearInThePickerSavesNoDates() {
        editPlan(LocalDate(2024, 6, 12), LocalDate(2024, 6, 18))
        rule.onNodeWithText("Jun 12 – Jun 18").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Clear")[1].performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Add dates").assertExists()
        assertEquals(null to null, savedDays())
    }

    @Test
    fun c9_backOverAChangedFormClosesThePickerWithoutAskingToDiscard() {
        editPlan(LocalDate(2024, 6, 12), LocalDate(2024, 6, 18))
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Our ")
        rule.onNodeWithText("Jun 12 – Jun 18").performScrollTo().performClick()
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        rule.onNodeWithTag(DATE_RANGE_USE_TAG).assertDoesNotExist()
        rule.onNodeWithText("Discard", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Wedding", substring = true).assertExists()
        rule.onNodeWithText("Jun 12 – Jun 18").assertExists()
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun zones() = listOf("America/New_York", "UTC", "Asia/Bangkok", "Pacific/Kiritimati")
    }
}
