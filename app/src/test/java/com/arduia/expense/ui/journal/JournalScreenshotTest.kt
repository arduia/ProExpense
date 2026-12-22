package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.JournalActionsSheetContent
import com.arduia.expense.feature.history.ui.JournalDetailScreen
import com.arduia.expense.feature.history.ui.JournalListScreen
import com.arduia.expense.feature.history.ui.JournalQuickNoteSheetContent
import com.arduia.expense.feature.history.ui.JournalWeekStrip
import com.arduia.expense.feature.history.ui.preview.previewJournalDetail
import com.arduia.expense.feature.history.ui.preview.previewJournalEmpty
import com.arduia.expense.feature.history.ui.preview.previewJournalList
import com.arduia.expense.feature.history.ui.preview.previewJournalLoading
import com.arduia.expense.feature.history.ui.preview.previewJournalMixedKinds
import com.arduia.expense.feature.history.ui.preview.previewJournalQuickNote
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchEmpty
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.feature.history.ui.preview.previewJournalWeekEmptyDay
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.DateRangeKind
import com.arduia.expense.ui.design.DateRangePickerSheet
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProBottomSheetHost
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

    @Test
    fun journal_list() =
        capture {
            JournalListScreen(
                state = previewJournalList,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
                week = previewJournalWeek,
            )
        }

    @Test
    fun journal_empty_day() =
        capture {
            JournalListScreen(
                state = previewJournalList.copy(days = emptyList()),
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
                dateRangeLabel = "May 22 – May 22",
                week = previewJournalWeekEmptyDay,
            )
        }

    @Test
    fun journal_list_dark() =
        capture(darkTheme = true) {
            JournalListScreen(
                state = previewJournalList,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
                week = previewJournalWeek,
            )
        }

    @Test
    fun journal_list_date_range_active() =
        capture {
            JournalListScreen(
                state = previewJournalList,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
                dateRangeLabel = "May 1 – May 15",
            )
        }

    @Test
    fun journal_empty() =
        capture {
            JournalListScreen(
                state = previewJournalEmpty,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun journal_mixed_kinds() =
        capture {
            JournalListScreen(
                state = previewJournalMixedKinds,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun journal_loading() =
        capture {
            JournalListScreen(
                state = previewJournalLoading,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun edge_filtered_empty() =
        capture {
            // Zero results from an active date-range filter must not read as "no records ever" —
            // it needs its own copy and a way to clear the filter, not the first-run empty state.
            JournalListScreen(
                state = previewJournalEmpty,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
                dateRangeLabel = "May 1 – May 15",
            )
        }

    @Test
    fun edge_search() =
        capture {
            JournalListScreen(
                state = previewJournalSearchEmpty,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun edge_search_with_date_range_active() =
        capture {
            // The date-range chip must stay visible during search — a "no matches" result while an
            // unseen date filter is still narrowing results would otherwise be misleading.
            JournalListScreen(
                state = previewJournalSearchEmpty,
                onQueryChange = {},
                onFilterSelected = {},
                onRowClick = {},
                onRowLongPress = {},
                selectedTab = HomeNavTab.Journal,
                onTabSelected = {},
                onAddClick = {},
                dateRangeLabel = "May 1 – May 15",
            )
        }

    @Test
    fun journal_detail() =
        capture {
            JournalDetailScreen(
                state = previewJournalDetail,
                onBack = {},
                onActions = {},
                onLinkedTagClick = {},
                onEdit = {},
                onDelete = {},
            )
        }

    @Test
    fun journal_detail_dark() =
        capture(darkTheme = true) {
            JournalDetailScreen(
                state = previewJournalDetail,
                onBack = {},
                onActions = {},
                onLinkedTagClick = {},
                onEdit = {},
                onDelete = {},
            )
        }

    @Test
    fun edge_quicknote() =
        capture {
            Box(Modifier.fillMaxSize()) {
                JournalListScreen(
                    state = previewJournalList,
                    onQueryChange = {},
                    onFilterSelected = {},
                    onRowClick = {},
                    onRowLongPress = {},
                    selectedTab = HomeNavTab.Journal,
                    onTabSelected = {},
                    onAddClick = {},
                )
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
                JournalListScreen(
                    state = previewJournalList,
                    onQueryChange = {},
                    onFilterSelected = {},
                    onRowClick = {},
                    onRowLongPress = {},
                    selectedTab = HomeNavTab.Journal,
                    onTabSelected = {},
                    onAddClick = {},
                )
                DateRangePickerSheet(
                    visible = true,
                    title = "Filter by date",
                    initial = DateSpan(LocalDate(2024, 5, 19), LocalDate(2024, 5, 25)),
                    kind = DateRangeKind.History,
                    onUse = {},
                    onClear = {},
                    onDismiss = {},
                    today = LocalDate(2024, 5, 25),
                    firstDayOfWeek = 7,
                )
            }
        }

    @Test
    fun journal_actions() =
        capture {
            Box(Modifier.fillMaxSize()) {
                JournalDetailScreen(
                    state = previewJournalDetail,
                    onBack = {},
                    onActions = {},
                    onLinkedTagClick = {},
                    onEdit = {},
                    onDelete = {},
                )
                ProBottomSheetHost(
                    visible = true,
                    title = null,
                    onClose = {},
                ) {
                    JournalActionsSheetContent(
                        onEdit = {},
                        onDelete = {},
                        onCancel = {},
                    )
                }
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
                weekStart = LocalDate(2026, 5, 18),
                today = LocalDate(2026, 5, 27),
                selectedDay = LocalDate(2026, 5, 19),
                onDayClick = {},
                onWeekShift = {},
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
}
