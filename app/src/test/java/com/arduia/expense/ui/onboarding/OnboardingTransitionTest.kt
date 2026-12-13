package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.onboarding.ui.OnboardingScreenContent
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** State matrix (TD-ONB-1): swiping Next never shows a blank page and Skip never shows on the last slide. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class OnboardingTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun nextFromFirstSlide_neverShowsBlankPage() {
        rule.setContent { ProExpenseTheme { OnboardingScreenContent(onGetStarted = {}, onSkip = {}) } }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Next").performClick()
        repeat(FRAMES) {
            val visible =
                rule.onAllNodesWithText("Welcome").fetchSemanticsNodes().size +
                    rule.onAllNodesWithText("Quick Log").fetchSemanticsNodes().size
            assert(visible > 0) { "Blank page between slides" }
            rule.mainClock.advanceTimeByFrame()
        }
    }

    @Test
    fun nextIntoLastSlide_skipNeverShowsOnLastSlideOnceSettled() {
        rule.setContent { ProExpenseTheme { OnboardingScreenContent(onGetStarted = {}, onSkip = {}, initialPage = 4) } }
        rule.onNodeWithText("Next").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Skip").fetchSemanticsNodes().let { assert(it.isEmpty()) { "Skip on last slide" } }
    }

    private companion object {
        const val FRAMES = 30
    }
}
