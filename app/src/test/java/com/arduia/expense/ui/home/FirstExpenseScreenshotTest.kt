package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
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

/** US-HOME-3, REQ-HOME-6 C1, C9, C16, C19: the popup and the first-save toast on Home, light, dark and under stress. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class FirstExpenseScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        state: HomeUiState,
        toast: ProToastData? = null,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) {
        // The toast would leave on its own if the clock ran until idle.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                        HomeShell(state, HomeNavTab.Home, onTabSelected = {}, onAddClick = {}, actions = HomeActions())
                        FirstExpenseDialog(toast == null, remember { TouchWatch() }, onTry = {}, onDismiss = {})
                        ProToastHost(remember { toast }, onDismiss = {})
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(if (toast == null) QUIET_MILLIS + SETTLE_MILLIS else SETTLE_MILLIS)
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private fun capturePopup(
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(previewHomeFirstDay, dark = dark, fontScale = fontScale)

    private fun captureSaved(
        dark: Boolean = false,
        fontScale: Float = 1f,
        text: String = "First expense saved",
        amount: String = "$12.50",
        detail: String = "Food",
    ) = capture(
        previewHomeNoBudget,
        ProToastData(ProToastKind.Done, text, amount, detail, celebrates = true),
        dark,
        fontScale,
    )

    @Test
    fun popup() = capturePopup()

    @Test
    fun popup_dark() = capturePopup(dark = true)

    @Test
    fun popup_font200() = capturePopup(fontScale = 2f)

    @Test
    @Config(qualifiers = "w320dp-h568dp")
    fun popup_narrow_font200() = capturePopup(fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun popup_compact() = capturePopup()

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun popup_landscape() = capturePopup()

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun popup_landscape_font200() = capturePopup(fontScale = 2f)

    @Test
    @Config(qualifiers = "th-w360dp-h640dp")
    fun popup_thai() = capturePopup()

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun popup_burmese() = capturePopup(fontScale = 1.3f)

    @Test
    fun first_saved() = captureSaved()

    @Test
    fun first_saved_dark() = captureSaved(dark = true)

    @Test
    fun first_income_saved() = captureSaved(text = "First income saved", amount = "$900", detail = "Salary")

    @Test
    fun first_saved_font200() = captureSaved(fontScale = 2f, amount = "$999,999,999.99", detail = "Household care")

    private companion object {
        const val SETTLE_MILLIS = 1_200L
        const val QUIET_MILLIS = 3_000L
    }
}
