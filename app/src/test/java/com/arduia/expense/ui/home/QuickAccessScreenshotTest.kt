package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import com.arduia.expense.R
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Traces to REQ-HOME-3 R4–R8 and the states of spec 03a.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class QuickAccessScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val three = listOf(QuickAccessTileType.Split, QuickAccessTileType.Reports, QuickAccessTileType.Events)

    private fun capture(
        order: List<QuickAccessTileType>,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    SheetOverPaper(order)
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun SheetOverPaper(order: List<QuickAccessTileType>) {
        Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
            ProBottomSheetHost(
                visible = true,
                title = stringResource(R.string.quick_access_customize_title),
                onClose = {},
            ) {
                QuickAccessPickerSheetContent(
                    order = order,
                    onToggle = {},
                    onReorder = { _, _ -> },
                    onReorderFinished = {},
                )
            }
        }
    }

    @Test
    fun sheet_dragging() {
        var order by mutableStateOf(three)
        composeTestRule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                    ProBottomSheetHost(visible = true, title = "Customize quick access", onClose = {}) {
                        QuickAccessPickerSheetContent(
                            order = order,
                            onToggle = {},
                            onReorder = { from, to -> order = QuickAccessOrder.move(order, from, to) },
                            onReorderFinished = {},
                        )
                    }
                }
            }
        }
        composeTestRule
            .onNodeWithTag(reorderHandleTag(QuickAccessTileType.Reports), useUnmergedTree = true)
            .performTouchInput {
                down(center)
                moveBy(Offset(0f, 20f))
            }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun sheet_resting() = capture(three)

    @Test
    fun sheet_resting_dark() = capture(three, darkTheme = true)

    @Test
    fun sheet_one_left() = capture(listOf(QuickAccessTileType.Reports))

    @Test
    fun sheet_all_on_home() = capture(QuickAccessTileType.entries)

    @Test
    fun sheet_font200() = capture(three, fontScale = 2f)
}
