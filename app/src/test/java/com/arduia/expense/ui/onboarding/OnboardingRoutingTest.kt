package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.onboarding.ui.OnboardingScreenContent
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

/** US-ONB-2 (REQ-ONB-1 R4, R27; C3, C25): `Get started` is the one way on, on every slide; there is no `Skip`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class OnboardingRoutingTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun render(
        initialPage: Int = 0,
        onGetStarted: () -> Unit = {},
    ) {
        rule.setContent {
            ProExpenseTheme { OnboardingScreenContent(onGetStarted = onGetStarted, initialPage = initialPage) }
        }
    }

    @Test
    fun c25_everySlide_hasGetStartedAndNoSkip() {
        render()
        repeat(SLIDES) { page ->
            rule.onNodeWithText("Skip").assertDoesNotExist()
            rule.onNodeWithText("Get started").assertIsDisplayed()
            if (page < SLIDES - 1) rule.onNodeWithText("Next").performClick()
            rule.waitForIdle()
        }
    }

    @Test
    fun firstSlide_hasNextButNoBack() {
        render(initialPage = 0)
        rule.onNodeWithText("Next").assertIsDisplayed()
        rule.onNodeWithText("Back").assertDoesNotExist()
    }

    @Test
    fun lastSlide_hasBackButNoNext() {
        render(initialPage = 5)
        rule.onNodeWithText("Next").assertDoesNotExist()
        rule.onNodeWithText("Back").assertIsDisplayed()
    }

    @Test
    fun tappingGetStarted_invokesOnGetStarted_fromAnySlide() {
        var getStartedCalls = 0
        render(initialPage = 2, onGetStarted = { getStartedCalls++ })
        rule.onNodeWithText("Get started").performClick()
        assertEquals(1, getStartedCalls)
    }

    private companion object {
        const val SLIDES = 6
    }
}
