package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.testing.ComposeUiTests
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
 * ([ProWeekStepperHeader]); its previous / next controls are 48dp targets and measure the same on
 * both screens, so the role cannot drift apart again.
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

    @Test
    fun weekControls_are48dp_andEqualOnHomeAndJournal() {
        rule.setContent {
            ProExpenseTheme {
                Column {
                    HomeWeekCard(
                        week = previewHomeWeekPast,
                        selectedIndex = 2,
                        onSelectDay = {},
                        whyExpanded = false,
                        onToggleWhy = {},
                    )
                    // Journal's week strip draws this header with these arguments (JournalWeekStrip).
                    ProWeekStepperHeader(
                        label = "May 18 – May 24",
                        previousContentDescription = "Previous week",
                        nextContentDescription = "Next week",
                        onPrevious = {},
                        onNext = {},
                    )
                }
            }
        }

        listOf("Previous week", "Next week").forEach { label ->
            // The click target, not the 16dp glyph inside it.
            val control = hasClickAction() and (hasContentDescription(label) or hasAnyDescendant(hasContentDescription(label)))
            val controls = rule.onAllNodes(control, useUnmergedTree = true).fetchSemanticsNodes()
            assertEquals("$label on Home and Journal", 2, controls.size)
            val sizes =
                controls.indices.map { index ->
                    rule.onAllNodes(control, useUnmergedTree = true)[index].getUnclippedBoundsInRoot()
                }
            sizes.forEach { bounds ->
                assertEquals("$label width", TARGET_DP, bounds.width.value, TOLERANCE_DP)
                assertEquals("$label height", TARGET_DP, bounds.height.value, TOLERANCE_DP)
            }
        }
    }

    private companion object {
        const val TARGET_DP = 48f
        const val TOLERANCE_DP = 0.5f
    }
}
