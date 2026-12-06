package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.home.HomeWeekActions
import com.arduia.expense.ui.home.HomeWeekCard
import com.arduia.expense.ui.preview.previewHomeWeekPast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-2 R14, R21: Home's week card and Journal's week strip share one week stepper
 * ([ProWeekStepperHeader]). Its previous / next controls measure the same on both screens and are
 * 48dp touch targets: a tap well outside the 16dp glyph still lands.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class WeekStepperHeaderBoundsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val shifts = mutableListOf<String>()

    private fun render() {
        rule.setContent {
            ProExpenseTheme {
                Column {
                    HomeWeekCard(
                        week = previewHomeWeekPast,
                        selectedIndex = 2,
                        onSelectDay = {},
                        whyExpanded = false,
                        onToggleWhy = {},
                        actions = HomeWeekActions(onShiftWeek = { shifts += "home $it" }),
                    )
                    // Journal's week strip draws this header with these arguments (JournalWeekStrip).
                    ProWeekStepperHeader(
                        label = "May 18 – May 24",
                        previousContentDescription = "Previous week",
                        nextContentDescription = "Next week",
                        onPrevious = { shifts += "journal -1" },
                        onNext = { shifts += "journal 1" },
                    )
                }
            }
        }
    }

    @Test
    fun weekControls_measureTheSameOnHomeAndJournal() {
        render()

        listOf("Previous week", "Next week").forEach { label ->
            val nodes = rule.onAllNodesWithContentDescription(label)
            assertEquals("$label on Home and Journal", 2, nodes.fetchSemanticsNodes().size)
            val home = nodes[0].getUnclippedBoundsInRoot()
            val journal = nodes[1].getUnclippedBoundsInRoot()
            assertEquals("$label width", home.width.value, journal.width.value, TOLERANCE_DP)
            assertEquals("$label height", home.height.value, journal.height.value, TOLERANCE_DP)
        }
    }

    @Test
    fun weekControls_acceptATapOutsideTheGlyph_on48dpTargets() {
        render()

        listOf("Previous week" to "-1", "Next week" to "1").forEach { (label, delta) ->
            val nodes = rule.onAllNodesWithContentDescription(label)
            (0..1).forEach { index ->
                nodes[index].performTouchInput {
                    // 20dp from the centre: outside the 16dp glyph, inside the 48dp target.
                    click(Offset(center.x, center.y + OUTSIDE_GLYPH_DP.dp.toPx()))
                }
            }
            assertEquals(listOf("home $delta", "journal $delta"), shifts.takeLast(2))
        }
    }

    private companion object {
        const val TOLERANCE_DP = 0.5f
        const val OUTSIDE_GLYPH_DP = 20
    }
}
