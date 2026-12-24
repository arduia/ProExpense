package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h760dp")
@Category(ScreenshotTests::class)
class CalendarAndCardsScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(content: @Composable () -> Unit) {
        composeTestRule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Everything() {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProCard(padding = 0.dp) {
                Column {
                    ProCalendarTilesSample(Modifier.padding(14.dp))
                    ProTopicTabs(listOf("Spending", "Money", "People", "Plans"), 0, {})
                }
            }
            ProFoldCardSample()
        }
    }

    @Test
    fun calendar_tabs_and_cards() = capture { Everything() }

    @Test
    @Config(qualifiers = "w360dp-h760dp-night")
    fun calendar_tabs_and_cards_dark() = capture { Everything() }

    @Test
    fun loading_overlay() = capture { ProLoadingOverlay(true, "Making your report…", "May 2026 report · PDF", "Cancel", {}) }

    @Test
    @Config(qualifiers = "w360dp-h760dp-night")
    fun loading_overlay_dark() = capture { ProLoadingOverlay(true, "Making your report…", "May 2026 report · PDF", "Cancel", {}) }
}
