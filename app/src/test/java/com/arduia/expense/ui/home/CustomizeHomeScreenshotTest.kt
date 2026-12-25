package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeMainCardChoice
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.selectRowHandleTag
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val DRAG_STEPS = 20

/** REQ-HOME-4 C24–C30: Customize Home and Quick access (spec 27). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class CustomizeHomeScreenshotTest {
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
    private fun Customize(
        layout: HomeLayout = HomeLayout(),
        reset: Boolean = false,
    ) = CustomizeHomeScreen(layout, onChange = {}, onEditShortcuts = {}, onBack = {}, initialResetVisible = reset)

    @Composable
    private fun Shortcuts(
        layout: HomeLayout = HomeLayout(),
        message: String? = null,
    ) = QuickAccessScreen(layout, onChange = {}, onBack = {}, initialMessage = message)

    private val oneLeft = HomeLayout(shortcuts = listOf(HomeShortcut.Reports))
    private val full = "Up to 4 shortcuts fit on Home"

    /** The row stays lifted: the finger is still down when the picture is taken. */
    private fun liftQuickAccess() {
        composeTestRule.onNodeWithTag(selectRowHandleTag("QuickAccess"), useUnmergedTree = true).performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(0f, 1f)) }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun customize() {
        capture { Customize() }
    }

    @Test
    fun customize_dark() {
        capture(dark = true) { Customize() }
    }

    private val onPlan = HomeLayout(mainCard = HomeMainCardChoice.CurrentPlan)

    @Test
    fun customize_plan() {
        capture { Customize(onPlan) }
    }

    @Test
    fun customize_plan_dark() {
        capture(dark = true) { Customize(onPlan) }
    }

    @Test
    fun customize_changed() {
        capture(before = ::liftQuickAccess) { Customize(previewChangedLayout) }
    }

    @Test
    fun customize_changed_dark() {
        capture(dark = true, before = ::liftQuickAccess) { Customize(previewChangedLayout) }
    }

    @Test
    fun customize_reset() {
        capture { Customize(HomeLayout(), reset = true) }
    }

    @Test
    fun customize_reset_dark() {
        capture(dark = true) { Customize(HomeLayout(), reset = true) }
    }

    @Test
    fun customize_only_card() {
        capture { Customize(HomeLayout(sections = emptyList())) }
    }

    @Test
    fun customize_only_card_dark() {
        capture(dark = true) { Customize(HomeLayout(sections = emptyList())) }
    }

    @Test
    fun quick_access() {
        capture { Shortcuts() }
    }

    @Test
    fun quick_access_dark() {
        capture(dark = true) { Shortcuts() }
    }

    @Test
    fun quick_access_full() {
        capture { Shortcuts(message = full) }
    }

    @Test
    fun quick_access_full_dark() {
        capture(dark = true) { Shortcuts(message = full) }
    }

    @Test
    fun quick_access_one_left() {
        capture { Shortcuts(oneLeft) }
    }

    @Test
    fun quick_access_one_left_dark() {
        capture(dark = true) { Shortcuts(oneLeft) }
    }

    @Test
    fun customize_font200() {
        capture(fontScale = 2f) { Customize() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun customize_compact() {
        capture { Customize() }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun customize_landscape() {
        capture { Customize() }
    }

    @Test
    fun customize_reset_font200() {
        capture(fontScale = 2f) { Customize(previewChangedLayout, reset = true) }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun customize_reset_compact() {
        capture { Customize(HomeLayout(), reset = true) }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun customize_reset_landscape() {
        capture { Customize(HomeLayout(), reset = true) }
    }

    @Test
    fun quick_access_font200() {
        capture(fontScale = 2f) { Shortcuts() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun quick_access_compact() {
        capture { Shortcuts() }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun quick_access_landscape() {
        capture { Shortcuts() }
    }

    @Test
    fun customize_rtl() {
        capture(direction = LayoutDirection.Rtl) { Customize() }
    }
}
