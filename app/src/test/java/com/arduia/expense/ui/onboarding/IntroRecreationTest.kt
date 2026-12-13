package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.feature.onboarding.ui.FirstLaunchFlow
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

/** US-ONB-1 Scenario 7 (REQ-ONB-1 R19, C15): a language change recreates the screen; slide and typed name survive. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class IntroRecreationTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun recreation_keepsTheSlide_neverJumpsToSlideOne() {
        val tester = StateRestorationTester(rule)
        tester.setContent { ProExpenseTheme { FirstLaunchFlow(onComplete = { _, _ -> }) } }
        repeat(3) {
            rule.onNodeWithText("Next").performClick()
            rule.waitForIdle()
        }
        rule.onNodeWithText("Event Budget").assertIsDisplayed()
        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithText("Event Budget").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("Welcome").fetchSemanticsNodes().size)
    }

    @Test
    fun recreation_keepsTheTypedProfileName() {
        val tester = StateRestorationTester(rule)
        tester.setContent { ProExpenseTheme { FirstLaunchFlow(onComplete = { _, _ -> }) } }
        rule.onNodeWithText("Skip").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Your name").performTextInput("Maya")
        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithText("Maya").assertIsDisplayed()
    }
}
