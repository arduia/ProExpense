package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.JournalFilterSheetContent
import com.arduia.expense.feature.history.ui.JournalListActions
import com.arduia.expense.feature.history.ui.JournalListScreen
import com.arduia.expense.feature.history.ui.JournalListUi
import com.arduia.expense.feature.history.ui.JournalQuickNoteSheetContent
import com.arduia.expense.feature.history.ui.JournalRowActions
import com.arduia.expense.feature.history.ui.JournalSearchActions
import com.arduia.expense.feature.history.ui.JournalSearchScreen
import com.arduia.expense.feature.history.ui.JournalSearchUi
import com.arduia.expense.feature.history.ui.JournalWeekStrip
import com.arduia.expense.feature.history.ui.JournalWeekUi
import com.arduia.expense.feature.history.ui.journalSwipeKey
import com.arduia.expense.feature.history.ui.preview.journalFilters
import com.arduia.expense.feature.history.ui.preview.previewJournalEmptyDay
import com.arduia.expense.feature.history.ui.preview.previewJournalEmptyWeek
import com.arduia.expense.feature.history.ui.preview.previewJournalError
import com.arduia.expense.feature.history.ui.preview.previewJournalFilterEmpty
import com.arduia.expense.feature.history.ui.preview.previewJournalFiltered
import com.arduia.expense.feature.history.ui.preview.previewJournalFirstUse
import com.arduia.expense.feature.history.ui.preview.previewJournalLoading
import com.arduia.expense.feature.history.ui.preview.previewJournalMixedKinds
import com.arduia.expense.feature.history.ui.preview.previewJournalOneDay
import com.arduia.expense.feature.history.ui.preview.previewJournalPastWeek
import com.arduia.expense.feature.history.ui.preview.previewJournalQuickNote
import com.arduia.expense.feature.history.ui.preview.previewJournalRange
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchFailed
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchNone
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchResults
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchStart
import com.arduia.expense.feature.history.ui.preview.previewJournalWaiting
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.DateRangeKind
import com.arduia.expense.ui.design.DateRangePickerSheet
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProSwipeRowValue
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.home.HomeDeleteRecordDialog
import com.arduia.expense.ui.home.HomeDeleteTarget
import com.arduia.expense.ui.home.HomeDeletedEntry
import com.arduia.expense.ui.home.HomeDeletedToast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class JournalScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(ProExpenseTheme.colors.paper),
                ) {
                    content()
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Journal(
        state: JournalListUi,
        swipeGroup: ProSwipeGroupState = ProSwipeGroupState(),
    ) = JournalListScreen(
        state = state,
        actions = JournalListActions(),
        rowActions = JournalRowActions(),
        selectedTab = HomeNavTab.Journal,
        onTabSelected = {},
        onAddClick = {},
        swipeGroup = swipeGroup,
    )

    @Composable
    private fun Search(state: JournalSearchUi) =
        JournalSearchScreen(state = state, actions = JournalSearchActions(), rowActions = JournalRowActions())

    private fun captureScrolled(darkTheme: Boolean = false) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) { Journal(previewJournalWeek) }
        }
        composeTestRule.onNode(isJournalPage).performScrollToIndex(LAST_ITEMS)
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Swiped(value: ProSwipeRowValue) =
        Journal(
            previewJournalWeek,
            ProSwipeGroupState(initialOpenKey = journalSwipeKey("t2"), initialOpenValue = value),
        )

    @Composable
    private fun Deleted() {
        val today = previewJournalWeek.days.first()
        Journal(
            previewJournalWeek.copy(
                eyebrow = "May · $482.70 spent",
                week = previewJournalWeek.week?.copy(total = "$124.00"),
                days =
                    listOf(today.copy(total = "$54.40", rows = today.rows.dropLast(1))) +
                        previewJournalWeek.days.drop(1),
            ),
        )
        HomeDeletedToast(
            deleted = HomeDeletedEntry(journalRecord("t3", "Bus to office"), "Bus to office"),
            onUndo = {},
            onDismiss = {},
        )
    }

    @Composable
    private fun AsksFirst() {
        Journal(previewJournalPastWeek)
        HomeDeleteRecordDialog(
            target = HomeDeleteTarget("p3", "Phone plan", repeats = true),
            onConfirm = {},
            onDismiss = {},
        )
    }

    @Composable
    private fun FilterSheet() {
        Journal(previewJournalWeek)
        ProBottomSheetHost(
            visible = true,
            title = "Filter",
            onClose = {},
            allowTall = true,
            headerAction = {
                ProTextAction(
                    text = "Clear",
                    onClick = {},
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = ProExpenseTheme.colors.primaryText,
                )
            },
        ) {
            JournalFilterSheetContent(
                filter = JournalFilter(categoryIds = setOf("food", "transport")),
                categories = journalFilters,
                currencies = listOf("USD", "THB"),
                matchCount = 3,
                inWeek = true,
                onFilterChange = {},
                onShow = {},
            )
        }
    }

    @Test
    fun journal_week() = capture { Journal(previewJournalWeek) }

    // REQ-HIS-2 R17: under the finger, on a week that has not been read.
    private fun captureSpinning(darkTheme: Boolean = false) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) { Journal(previewJournalWaiting) }
        }
        composeTestRule.onNode(isDaySpinner).performTouchInput {
            down(center)
            repeat(SMALL_MOVES) { moveBy(Offset(-width / DAYS_IN_VIEW * SPUN_DAYS / SMALL_MOVES, 0f)) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun journal_spinning() = captureSpinning()

    @Test
    fun journal_spinning_dark() = captureSpinning(darkTheme = true)

    @Test
    fun journal_waiting() = capture { Journal(previewJournalWaiting) }

    @Test
    fun edge_journal_week_rtl() =
        capture {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Journal(previewJournalOneDay)
            }
        }

    private fun captureScaled(fontScale: Float) =
        capture {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                Journal(previewJournalWaiting)
            }
        }

    @Test
    fun edge_journal_week_font130() = captureScaled(1.3f)

    @Test
    fun edge_journal_week_font200() = captureScaled(2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun edge_journal_week_compact() =
        capture {
            val week = previewJournalWaiting.week
            Journal(previewJournalWaiting.copy(week = week?.copy(centre = LocalDate(2025, 12, 31))))
        }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun edge_journal_week_landscape() = capture { Journal(previewJournalWaiting) }

    @Test
    fun journal_week_dark() = capture(darkTheme = true) { Journal(previewJournalWeek) }

    @Test
    fun journal_past_week() = capture { Journal(previewJournalPastWeek) }

    @Test
    fun journal_past_week_dark() = capture(darkTheme = true) { Journal(previewJournalPastWeek) }

    @Test
    fun journal_one_day() = capture { Journal(previewJournalOneDay) }

    @Test
    fun journal_one_day_dark() = capture(darkTheme = true) { Journal(previewJournalOneDay) }

    @Test
    fun journal_empty_day() = capture { Journal(previewJournalEmptyDay) }

    @Test
    fun journal_empty_day_dark() = capture(darkTheme = true) { Journal(previewJournalEmptyDay) }

    @Test
    fun journal_empty_week() = capture { Journal(previewJournalEmptyWeek) }

    @Test
    fun journal_empty_week_dark() = capture(darkTheme = true) { Journal(previewJournalEmptyWeek) }

    @Test
    fun journal_first_use() = capture { Journal(previewJournalFirstUse) }

    @Test
    fun journal_first_use_dark() = capture(darkTheme = true) { Journal(previewJournalFirstUse) }

    @Test
    fun journal_filtered() = capture { Journal(previewJournalFiltered) }

    @Test
    fun journal_filtered_dark() = capture(darkTheme = true) { Journal(previewJournalFiltered) }

    @Test
    fun journal_filter_empty() = capture { Journal(previewJournalFilterEmpty) }

    @Test
    fun journal_filter_empty_dark() = capture(darkTheme = true) { Journal(previewJournalFilterEmpty) }

    @Test
    fun journal_range() = capture { Journal(previewJournalRange) }

    @Test
    fun journal_range_dark() = capture(darkTheme = true) { Journal(previewJournalRange) }

    @Test
    fun journal_error() = capture { Journal(previewJournalError) }

    @Test
    fun journal_error_dark() = capture(darkTheme = true) { Journal(previewJournalError) }

    @Test
    fun journal_loading() = capture { Journal(previewJournalLoading) }

    @Test
    fun journal_loading_dark() = capture(darkTheme = true) { Journal(previewJournalLoading) }

    @Test
    fun journal_scrolled() = captureScrolled()

    @Test
    fun journal_scrolled_dark() = captureScrolled(darkTheme = true)

    @Test
    fun journal_swipe_left() = capture { Swiped(ProSwipeRowValue.EndRevealed) }

    @Test
    fun journal_swipe_left_dark() = capture(darkTheme = true) { Swiped(ProSwipeRowValue.EndRevealed) }

    @Test
    fun journal_swipe_right() = capture { Swiped(ProSwipeRowValue.StartRevealed) }

    @Test
    fun journal_swipe_right_dark() = capture(darkTheme = true) { Swiped(ProSwipeRowValue.StartRevealed) }

    @Test
    fun journal_undo() = capture { Deleted() }

    @Test
    fun journal_undo_dark() = capture(darkTheme = true) { Deleted() }

    @Test
    fun journal_ask() = capture { AsksFirst() }

    @Test
    fun journal_ask_dark() = capture(darkTheme = true) { AsksFirst() }

    @Test
    fun journal_filter_sheet() = capture { FilterSheet() }

    @Test
    fun journal_filter_sheet_dark() = capture(darkTheme = true) { FilterSheet() }

    @Test
    fun journal_search_start() = capture { Search(previewJournalSearchStart) }

    @Test
    fun journal_search_start_dark() = capture(darkTheme = true) { Search(previewJournalSearchStart) }

    @Test
    fun journal_search_results() = capture { Search(previewJournalSearchResults) }

    @Test
    fun journal_search_results_dark() = capture(darkTheme = true) { Search(previewJournalSearchResults) }

    @Test
    fun journal_search_none() = capture { Search(previewJournalSearchNone) }

    @Test
    fun journal_search_none_dark() = capture(darkTheme = true) { Search(previewJournalSearchNone) }

    @Test
    fun journal_search_failed() = capture { Search(previewJournalSearchFailed) }

    @Test
    fun journal_search_failed_dark() = capture(darkTheme = true) { Search(previewJournalSearchFailed) }

    @Test
    fun journal_search_with_dates() = capture { Search(previewJournalSearchResults.copy(rangeLabel = "May 04 – May 17")) }

    @Test
    fun journal_mixed_kinds() = capture { Journal(previewJournalMixedKinds) }

    @Test
    fun edge_quicknote() =
        capture {
            Box(Modifier.fillMaxSize()) {
                Journal(previewJournalWeek)
                ProBottomSheetHost(
                    visible = true,
                    title = stringResource(R.string.journal_quick_note_title),
                    onClose = {},
                ) {
                    JournalQuickNoteSheetContent(
                        state = previewJournalQuickNote,
                        onNoteChange = {},
                        onSave = {},
                    )
                }
            }
        }

    @Test
    fun edge_date_range_sheet() =
        capture {
            Box(Modifier.fillMaxSize()) {
                Journal(previewJournalWeek)
                DateRangePickerSheet(
                    visible = true,
                    title = "Filter by date",
                    initial = DateSpan(LocalDate(2024, 5, 19), LocalDate(2024, 5, 25)),
                    kind = DateRangeKind.History,
                    onUse = {},
                    onClear = {},
                    onDismiss = {},
                    today = LocalDate(2024, 5, 25),
                    calendarStart = CalendarStart(firstDayOfWeek = 7),
                )
            }
        }

    // REQ-UI-3 R2/R3: the week strip away from the current week (This week pill) and while a day is held.
    @Composable
    private fun strip(
        held: LocalDate? = null,
        fontScale: Float = 1f,
    ) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            JournalWeekStrip(
                week =
                    JournalWeekUi(
                        weekStart = LocalDate(2026, 5, 18),
                        centre = LocalDate(2026, 5, 19),
                        today = LocalDate(2026, 5, 27),
                        selectedDay = LocalDate(2026, 5, 19),
                    ),
                actions = JournalListActions(),
                previewHeldDay = held,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    @Test
    fun journal_week_strip_past() = capture { strip() }

    @Test
    fun journal_week_strip_past_dark() = capture(darkTheme = true) { strip() }

    @Test
    fun journal_week_strip_held() = capture { strip(held = LocalDate(2026, 5, 20)) }

    @Test
    fun journal_week_strip_held_dark() = capture(darkTheme = true) { strip(held = LocalDate(2026, 5, 20)) }

    @Test
    fun edge_journal_week_strip_font200() = capture { strip(fontScale = 2f) }

    private companion object {
        /** Any index past the last item stops at the end of the list. */
        const val LAST_ITEMS = 10
        const val DAYS_IN_VIEW = 7f
        const val SMALL_MOVES = 8

        /** Includes the touch slop, which moves nothing. */
        const val SPUN_DAYS = 0.75f
    }
}
