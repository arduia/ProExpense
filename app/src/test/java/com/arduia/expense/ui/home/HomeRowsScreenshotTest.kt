package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProSwipeRowValue
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-4 R17, R19 and REQ-PRD-1 R3, R3a: Home's bills and today's rows, their swipe actions and the delete
 * question.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class HomeRowsScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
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
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Today(value: ProSwipeRowValue) =
        HomeTodaySection(
            today = previewTodayFull,
            group = ProSwipeGroupState("record:lunch", value),
            actions = object : HomeRowActions {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
        )

    @Composable
    private fun Bills(group: ProSwipeGroupState = ProSwipeGroupState()) =
        HomeBillsSection(
            items = previewDueItems,
            group = group,
            actions = object : HomeRowActions {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
        )

    private val skipShown = ProSwipeGroupState("due:rent", ProSwipeRowValue.EndRevealed)

    @Test
    fun bills_font200() = capture(fontScale = 2f) { Bills() }

    @Test
    fun bills_skip_revealed() = capture { Bills(skipShown) }

    @Test
    fun bills_skip_revealed_dark() = capture(darkTheme = true) { Bills(skipShown) }

    @Test
    fun today_all_kinds() = capture { Today(ProSwipeRowValue.Closed) }

    @Test
    fun today_all_kinds_dark() = capture(darkTheme = true) { Today(ProSwipeRowValue.Closed) }

    @Test
    fun today_log_again() = capture { Today(ProSwipeRowValue.StartRevealed) }

    @Test
    fun today_edit_delete() = capture { Today(ProSwipeRowValue.EndRevealed) }

    @Test
    fun today_edit_delete_dark() = capture(darkTheme = true) { Today(ProSwipeRowValue.EndRevealed) }

    @Test
    fun today_edit_delete_font200() = capture(fontScale = 2f) { Today(ProSwipeRowValue.EndRevealed) }

    @Composable
    private fun DeleteQuestion(
        title: String,
        repeats: Boolean,
    ) {
        HomeScreenContent(previewHomeBudget, HomeActions())
        HomeDeleteRecordDialog(HomeDeleteTarget("w1", title, repeats), onConfirm = {}, onDismiss = {})
    }

    @Test
    fun delete_confirm_repeating() = capture { DeleteQuestion("Rent", repeats = true) }

    @Test
    fun delete_confirm_plain_dark() = capture(darkTheme = true) { DeleteQuestion("Groceries", repeats = false) }
}
