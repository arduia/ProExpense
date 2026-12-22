package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.feature.onboarding.ui.OnboardingScreenContent
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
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
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class OnboardingScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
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

    private fun slide(
        page: Int,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(darkTheme, fontScale) {
        OnboardingScreenContent(onGetStarted = {}, onSkip = {}, initialPage = page)
    }

    @Test
    fun onboarding_welcome() = slide(0)

    @Test
    fun onboarding_quick_log() = slide(1)

    @Test
    fun onboarding_friends() = slide(2)

    @Test
    fun onboarding_event_budget() = slide(3)

    @Test
    fun onboarding_reports() = slide(4)

    @Test
    fun onboarding_journal() = slide(5)

    @Test
    fun onboarding_welcome_dark() = slide(0, darkTheme = true)

    @Test
    fun onboarding_quick_log_dark() = slide(1, darkTheme = true)

    @Test
    fun onboarding_friends_dark() = slide(2, darkTheme = true)

    @Test
    fun onboarding_event_budget_dark() = slide(3, darkTheme = true)

    @Test
    fun onboarding_reports_dark() = slide(4, darkTheme = true)

    @Test
    fun onboarding_journal_dark() = slide(5, darkTheme = true)

    @Test
    fun onboarding_friends_font200() = slide(2, fontScale = 2f)

    @Test
    fun onboarding_event_budget_font200() = slide(3, fontScale = 2f)

    private fun openCard(
        darkTheme: Boolean = false,
        themeMode: ThemeMode = ThemeMode.SYSTEM,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                    OnboardingScreenContent(onGetStarted = {}, onSkip = {}, themeMode = themeMode)
                }
            }
        }
        composeTestRule.onNodeWithContentDescription("Language English, theme ${themeMode.label()}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImageWithTolerance(roots = composeTestRule.onAllNodes(isRoot()))
    }

    private fun ThemeMode.label() = name.lowercase().replaceFirstChar { it.uppercase() }

    @Test
    fun onboarding_choice_open() = openCard()

    @Test
    fun onboarding_choice_open_dark() = openCard(darkTheme = true, themeMode = ThemeMode.DARK)

    @Test
    @Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp-h${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp")
    fun onboarding_choice_open_landscape() = openCard()
}
