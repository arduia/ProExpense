package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HOME-4 C21–C23: the Debt and Split sheets over Home (spec 27). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class MoneySheetScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        dark: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        before: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        before()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Home(state: HomeUiState) =
        HomeShell(
            state = state,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            actions = HomeActions(),
        )

    /** The sheet as it opens: over Home. */
    @Composable
    private fun Sheet(state: MoneySheetState) {
        Home(previewHomeBudget)
        MoneySheet(visible = true, state = state, actions = object : MoneySheetActions {})
    }

    @Test
    fun debt() {
        capture { Sheet(previewDebtSheet) }
    }

    @Test
    fun debt_dark() {
        capture(dark = true) { Sheet(previewDebtSheet) }
    }

    @Test
    fun debt_both_ways() {
        capture { Sheet(previewDebtSheetBothWays) }
    }

    @Test
    fun debt_both_ways_dark() {
        capture(dark = true) { Sheet(previewDebtSheetBothWays) }
    }

    @Test
    fun debt_empty() {
        capture { Sheet(previewDebtSheetEmpty) }
    }

    @Test
    fun debt_empty_dark() {
        capture(dark = true) { Sheet(previewDebtSheetEmpty) }
    }

    @Test
    fun split() {
        capture { Sheet(previewSplitSheet) }
    }

    @Test
    fun split_dark() {
        capture(dark = true) { Sheet(previewSplitSheet) }
    }

    @Test
    fun split_empty() {
        capture { Sheet(previewSplitSheetEmpty) }
    }

    @Test
    fun split_empty_dark() {
        capture(dark = true) { Sheet(previewSplitSheetEmpty) }
    }

    @Test
    fun debt_loading() {
        capture { Sheet(previewDebtSheet.copy(summary = null)) }
    }

    @Test
    fun debt_font200() {
        capture(fontScale = 2f) { Sheet(previewDebtSheet) }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun debt_both_ways_compact() {
        capture { Sheet(previewDebtSheetBothWays) }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun debt_landscape() {
        capture { Sheet(previewDebtSheet) }
    }

    @Test
    fun split_rtl() {
        capture(direction = LayoutDirection.Rtl) { Sheet(previewSplitSheet) }
    }
}
