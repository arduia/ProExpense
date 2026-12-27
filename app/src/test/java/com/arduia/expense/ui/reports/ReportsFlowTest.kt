package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.feature.reports.PreparingDates
import com.arduia.expense.feature.reports.ReportBuilder
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportInputs
import com.arduia.expense.feature.reports.ReportMaker
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsPlace
import com.arduia.expense.feature.reports.ReportsSource
import com.arduia.expense.feature.reports.entry.ReportsLinks
import com.arduia.expense.feature.reports.entry.ReportsPlaceWords
import com.arduia.expense.feature.reports.entry.ReportsSession
import com.arduia.expense.feature.reports.ui.ReportEvent
import com.arduia.expense.feature.reports.ui.ReportsFlow
import com.arduia.expense.feature.reports.ui.ReportsFlowContent
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Where each tap on Reports leads and the way back from it (REQ-REP-2 R1, R2, R5–R7, R23). */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w400dp-h1600dp")
@Category(ComposeUiTests::class)
class ReportsFlowTest {
    private val clock = TestCoroutineScheduler()

    // The session gets its own dispatcher on this clock: on the rule's unconfined one it would go on in the worker
    // thread after building and race the loading timer, which the app's main thread cannot do.
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>(UnconfinedTestDispatcher(clock))

    private val choices =
        object : ReportChoicesStore {
            override var lastTab = ReportTab.Spending
            override var download = ReportOptions()
        }
    private val sources = MutableStateFlow(ReportSample.sources)
    private val opened = mutableListOf<String>()
    private var isOpen by mutableStateOf(true)
    private lateinit var session: ReportsSession

    // US-REP-2 scenario 7
    @Test
    fun whileDatesArePrepared_nothingBehindReacts_andCancelOrBackStops() {
        val events = mutableListOf<ReportEvent>()
        val state = ReportSample.state().copy(preparing = PreparingDates(period = ReportSample.Year))
        rule.setContent {
            ProExpenseTheme {
                ReportsFlowContent(state, ReportsPageSetup(), isChoosing = false, onChosen = {}, onEvent = events::add)
            }
        }
        rule.onNodeWithText("Loading your report").assertIsDisplayed()
        rule.onNodeWithText("2026").assertIsDisplayed()
        rule.onNodeWithText("Money").performTouchInput { click() }
        rule.onNodeWithText("Last month").performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(emptyList<ReportEvent>(), events)
        rule.onNodeWithText("Cancel").performClick()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals(listOf(ReportEvent.StopPreparing, ReportEvent.StopPreparing), events)
    }

    private fun open(from: ReportSources = ReportSample.sources) {
        sources.value = from
        val source =
            ReportsSource(
                inputs = { sources.map { Result.Success(ReportInputs(it, ReportSample.Today, TimeZone.UTC)) } },
                refresh = {},
                build = { inputs, period -> ReportBuilder.build(inputs, period) },
            )
        val links =
            ReportsLinks(
                onBack = { opened += "back" },
                onOpenEntry = { opened += "entry $it" },
                onOpenBudget = { opened += "budget" },
                onLogFirst = { opened += "log" },
            )
        rule.setContent {
            val scope = rememberCoroutineScope() + StandardTestDispatcher(clock)
            if (!::session.isInitialized) {
                val maker = ReportMaker(mockk(), mockk())
                session = ReportsSession(scope, { source }, { flowOf(ReportCategoryLook()) }, choices, { maker })
            }
            ProExpenseTheme {
                if (isOpen) {
                    val visit = session.visit(ReportSample.SundayFirst)
                    val holder = visit.holder
                    LaunchedEffect(holder) { holder.start() }
                    val state by holder.state.collectAsState()
                    ReportsFlow(state, ReportsPageSetup(), holder, visit.download, links)
                }
            }
        }
        rule.waitUntil(WAIT) { state().page != null }
    }

    private fun state() =
        session
            .visit(ReportSample.SundayFirst)
            .holder.state.value

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun tap(text: String) {
        rule.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun waitForDates(start: LocalDate) =
        rule.waitUntil(WAIT) {
            state()
                .page
                ?.report
                ?.period
                ?.start == start
        }

    // R6 / C8
    @Test
    fun day_tappedAgain_returnsToTheDetails() {
        open()
        rule.onNodeWithContentDescription("May 11, \$118").performClick()
        rule.onNodeWithText("Monday · May 11").assertIsDisplayed()
        rule.onNodeWithText("Running shoes").assertExists()

        rule.onNodeWithContentDescription("May 11, \$118").performClick()

        rule.onNodeWithText("Monday · May 11").assertDoesNotExist()
        rule.onNodeWithText("Highest day").assertExists()
    }

    @Test
    fun back_leavesTheDayFirst_thenTheScreen() {
        open()
        rule.onNodeWithContentDescription("May 11, \$118").performClick()

        systemBack()
        assertNull(state().selectedDay)
        assertEquals(emptyList<String>(), opened)

        systemBack()
        assertEquals(listOf("back"), opened)
    }

    // R7 / C9
    @Test
    fun categoryFromTheFullList_goesBackToTheListAndThenThePage() {
        open()
        tap("All 5 categories")
        rule.onNodeWithText("Categories").assertIsDisplayed()

        tap("Food")
        rule.onNodeWithText("19 entries").assertIsDisplayed()

        systemBack()
        assertEquals(ReportFigure.Categories, state().figure)
        systemBack()
        assertNull(state().figure)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun headerBack_reachesTheSamePlaceAsSystemBack() {
        open()
        tap("Food")
        assertEquals(ReportFigure.Category("food"), state().figure)

        rule.onNodeWithContentDescription("Back").performClick()

        rule.waitForIdle()
        assertNull(state().figure)
        assertEquals(emptyList<String>(), opened)
    }

    // R3: the same way as on the week cards of Home and Journal.
    @Test
    fun swipingTheCard_movesTheDates_butNotPastToday() {
        open()
        rule.onNodeWithContentDescription("May 11, \$118").performTouchInput { swipeRight(endX = right * SWIPE) }
        rule.onNodeWithText("Spent in May").assertIsDisplayed()

        rule.onNodeWithContentDescription("May 11, \$118").performTouchInput { swipeLeft(endX = -right * SWIPE) }
        waitForDates(LocalDate(2026, 4, 1))

        rule.onNodeWithText("Spent in April").performTouchInput { swipeRight() }
        waitForDates(LocalDate(2026, 5, 1))
    }

    // R2
    @Test
    fun chooseDates_closed_changesNothing() {
        open()
        rule.onNodeWithContentDescription("Choose dates").performClick()
        tap("Apr")

        systemBack()

        assertEquals(ReportSample.May, state().page?.report?.period)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun chooseDates_aMonth_isShownAfterTheButton() {
        open()
        rule.onNodeWithContentDescription("Choose dates").performClick()
        tap("Mar")
        rule.onNodeWithText("Show March 2026").performClick()

        waitForDates(LocalDate(2026, 3, 1))
        rule.onNodeWithText("Spent in March").assertExists()
    }

    // R7: covered by the entry and shown again as it was.
    @Test
    fun entryOpenedFromADay_comesBackToThatDay() {
        open()
        tap("Money")
        tap("Spending")
        rule.onNodeWithContentDescription("May 11, \$118").performClick()
        tap("Running shoes")
        assertEquals(1, opened.size)

        isOpen = false
        rule.waitForIdle()
        isOpen = true
        rule.waitForIdle()

        rule.onNodeWithText("Monday · May 11").assertIsDisplayed()
    }

    // R1
    @Test
    fun aNewVisit_startsWithThisMonth_andTheLastTab() {
        open()
        tap("Last month")
        waitForDates(LocalDate(2026, 4, 1))
        tap("Plans")

        isOpen = false
        rule.waitForIdle()
        rule.runOnUiThread { session.leave() }
        isOpen = true
        rule.waitForIdle()
        rule.waitUntil(WAIT) { state().page != null }

        assertEquals(ReportSample.May, state().page?.report?.period)
        assertEquals(ReportTab.Plans, state().tab)
    }

    // R5 / C27
    @Test
    fun firstUse_offersTheFirstEntry_andNoDownload() {
        open(ReportSources())

        rule.onNodeWithText("Download").assertDoesNotExist()
        tap("Log your first expense")

        assertEquals(listOf("log"), opened)
    }

    // R7 / C10: the list follows the records it shows.
    @Test
    fun deletedEntries_leaveTheOpenList() {
        open()
        tap("Food")

        val food = CategoryId("food")
        val all = ReportSample.sources
        sources.value = all.copy(records = all.records.filterNot { it.categoryId == food })

        rule.waitUntil(WAIT) {
            state()
                .page
                ?.report
                ?.spending
                ?.categories
                ?.none { it.key == "food" } == true
        }
        rule.onNodeWithText("Nothing here any more").assertIsDisplayed()
    }

    @Test
    fun place_survivesARestartOfTheApp() {
        val may11 = LocalDate(2026, 5, 11)
        val places =
            listOf(
                ReportsPlace(ReportSample.May, ReportTab.Spending, may11, ReportFigure.Category("food")),
                ReportsPlace(ReportSample.Custom, ReportTab.People, null, null),
                ReportsPlace(ReportSample.Year, ReportTab.Money, null, ReportFigure.Bills),
            )

        assertEquals(places, places.map { ReportsPlaceWords.restore(ReportsPlaceWords.save(it)) })
        assertNull(ReportsPlaceWords.restore(ReportsPlaceWords.save(null)))
    }

    private companion object {
        const val WAIT = 5_000L

        /** Far enough past a day to be a swipe. */
        const val SWIPE = 3
    }
}
