package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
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
 * The week stepper Journal uses ([ProWeekStepperHeader]): its previous / next controls are 48dp touch
 * targets, so a tap well outside the 16dp glyph still lands.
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

    private val shifts = mutableListOf<Int>()

    private fun render() {
        rule.setContent {
            ProExpenseTheme {
                // Journal's week strip draws this header with these arguments (JournalWeekStrip).
                ProWeekStepperHeader(
                    label = "May 18 – May 24",
                    previousContentDescription = "Previous week",
                    nextContentDescription = "Next week",
                    onPrevious = { shifts += -1 },
                    onNext = { shifts += 1 },
                )
            }
        }
    }

    @Test
    fun weekControls_acceptATapOutsideTheGlyph_on48dpTargets() {
        render()

        listOf("Previous week" to -1, "Next week" to 1).forEach { (label, delta) ->
            rule.onNodeWithContentDescription(label).performTouchInput {
                // 20dp from the centre: outside the 16dp glyph, inside the 48dp target.
                click(Offset(center.x, center.y + OUTSIDE_GLYPH_DP.dp.toPx()))
            }
            assertEquals(delta, shifts.last())
        }
    }

    private companion object {
        const val OUTSIDE_GLYPH_DP = 20
    }
}
