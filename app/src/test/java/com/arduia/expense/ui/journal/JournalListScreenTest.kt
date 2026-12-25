package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.height
import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.ui.JournalListActions
import com.arduia.expense.feature.history.ui.JournalListScreen
import com.arduia.expense.feature.history.ui.JournalListUi
import com.arduia.expense.feature.history.ui.JournalRowActions
import com.arduia.expense.feature.history.ui.preview.journalFilters
import com.arduia.expense.feature.history.ui.preview.previewJournalMixedKinds
import com.arduia.expense.feature.history.ui.preview.previewJournalPastWeek
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Layout and gesture rules of the Journal list (US-HIS-1, US-HIS-2, US-HIS-7). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class JournalListScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(JournalListUi())
    private val calls = mutableListOf<String>()

    private fun render(initial: JournalListUi) {
        state = initial
        rule.setContent {
            ProExpenseTheme {
                JournalListScreen(
                    state = state,
                    actions =
                        JournalListActions(
                            onWeekShift = {
                                calls += "week $it"
                                state = if (it < 0) previewJournalPastWeek else previewJournalWeek
                            },
                        ),
                    rowActions =
                        JournalRowActions(
                            onOpen = { calls += "open ${it.id}" },
                            onLogAgain = { calls += "again $it" },
                            onEdit = { calls += "edit $it" },
                            onDelete = { calls += "delete ${it.id}" },
                        ),
                    selectedTab = HomeNavTab.Journal,
                    onTabSelected = {},
                    onAddClick = {},
                )
            }
        }
    }

    private fun scrollToEnd() {
        rule.onNode(isJournalPage).performScrollToIndex(10)
        rule.waitForIdle()
    }

    private fun rowNode(note: String) =
        rule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions) and
                (hasText(note) or hasAnyDescendant(hasText(note))),
            useUnmergedTree = true,
        )

    private fun swipeActions(note: String) =
        rowNode(note)
            .fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
            .associateBy { it.label }

    // The bar takes the card's place: one week label at a time, at the very top.
    @Test
    fun scrollingPastTheHeader_keepsTheWeekAtTheTop() {
        render(previewJournalWeek)
        val resting = rule.onNodeWithText("May 18 – 24").getUnclippedBoundsInRoot().top

        scrollToEnd()

        val pinned = rule.onNodeWithText("May 18 – 24").getUnclippedBoundsInRoot().top
        assertTrue("Week card at $pinned, was $resting", pinned.value < 40f && pinned < resting)
        rule.onNodeWithContentDescription("Previous week").performClick()
        assertEquals(listOf("week -1"), calls)
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun onAShortWindow_theWholePageScrolls() {
        render(previewJournalWeek)
        scrollToEnd()
        rule.onAllNodesWithText("May 18 – 24").assertCountEquals(0)
    }

    // REQ-HIS-2 R14: the spinner takes sideways drags only.
    @Test
    fun aDragUpOnTheDays_scrollsThePage() {
        render(previewJournalWeek)
        rule.onNode(isDaySpinner).performTouchInput { swipe(center, center - Offset(0f, 600f)) }
        rule.waitForIdle()
        val top = rule.onNodeWithText("May 18 – 24").getUnclippedBoundsInRoot().top
        assertTrue("Dates at $top", top.value < 40f)
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun previousWeekCard_opensThatWeekFromItsTop() {
        render(previewJournalWeek)
        scrollToEnd()

        rule.onNodeWithText("Previous week").performClick()
        rule.waitForIdle()

        assertEquals(listOf("week -1"), calls)
        rule.onNodeWithText("Haircut").assertIsDisplayed()
        rule.onNodeWithText("May 11 – 17").assertIsDisplayed()
        rule.onAllNodesWithText("Journal")[0].assertIsDisplayed()
    }

    // TalkBack offers what a swipe reveals; splits and loans have no such actions.
    @Test
    fun onlyPlainEntriesCanBeSwiped() {
        render(previewJournalMixedKinds)
        val actions = swipeActions("Lunch with M.")
        assertEquals(setOf("Log again", "Edit", "Delete"), actions.keys)
        rule.runOnUiThread { actions.values.forEach { it.action() } }
        assertEquals(setOf("again x1", "edit x1", "delete x1"), calls.toSet())
        listOf("Split · Dinner", "Lent to John", "Owe Priya").forEach { rowNode(it).assertDoesNotExist() }
    }

    // Retrospective guard (2026-07): the chip row once stopped short of the screen edge.
    @Test
    fun lastChip_scrollsToTheScreensEdge() {
        render(previewJournalWeek)
        val chip = rule.onNodeWithText(journalFilters.last().label)
        chip.performScrollTo()
        val gap = rule.onRoot().getUnclippedBoundsInRoot().right - chip.getUnclippedBoundsInRoot().right
        assertTrue("Last chip stops ${gap}short of the edge", gap.value in 0f..24f)
    }

    // Retrospective guard (2026-07): a 48dp floor inside a chip once doubled its height.
    @Test
    fun chips_shareOneHeight() {
        render(previewJournalWeek)
        val heights =
            listOf("All", "Food", "Transport", "Bills").map {
                rule
                    .onNodeWithText(it)
                    .getUnclippedBoundsInRoot()
                    .height.value
            }
        assertEquals("Chip heights $heights", heights.min(), heights.max(), 0.5f)
        assertTrue("Chip heights $heights", heights.max() <= 40f)
    }

    @Test
    fun aChosenChipOutOfSight_isScrolledIntoView() {
        render(previewJournalWeek.copy(filter = JournalFilter(categoryIds = setOf("entertainment"))))
        rule.waitForIdle()
        rule.onNodeWithText("Entertainment").assertIsDisplayed()
        val right = rule.onNodeWithText("Entertainment").getUnclippedBoundsInRoot().right
        assertTrue("Chosen chip ends at $right", right <= rule.onRoot().getUnclippedBoundsInRoot().right)
    }
}
