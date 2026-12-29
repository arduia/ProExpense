package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import com.arduia.expense.feature.onboarding.ui.FirstLaunchFlow
import com.arduia.expense.feature.onboarding.ui.ProfileSetupActions
import com.arduia.expense.feature.onboarding.ui.ProfileSetupDraft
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

/** US-ONB-3 Scenarios 4–6 (REQ-ONB-1 R36, R37; C32, C33): Back returns to the slide and keeps what was entered. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ProfileBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun openProfileFromSlide4() {
        rule.setContent {
            var name by remember { mutableStateOf("") }
            ProExpenseTheme {
                FirstLaunchFlow(
                    profile =
                        ProfileSetupDraft(name = name, actions = ProfileSetupActions(onNameChange = { name = it })),
                    onComplete = {},
                )
            }
        }
        repeat(3) {
            rule.onNodeWithText("Next").performClick()
            rule.waitForIdle()
        }
        rule.onNodeWithText("Get started").performClick()
        rule.waitForIdle()
    }

    private fun assertKeptAfterReturning() {
        rule.onNodeWithText("Event Budget").assertIsDisplayed()
        rule.onNodeWithText("Get started").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Hi, Maya").assertIsDisplayed()
        rule.onNodeWithText("Tracking in Euro · EUR").assertIsDisplayed()
    }

    private fun fillIn() {
        rule.onNode(hasSetTextAction()).performTextInput("Maya")
        rule.onNodeWithText("EUR").performClick()
        rule.waitForIdle()
    }

    @Test
    fun c32_backTile_returnsToTheSameSlide_andKeepsEverything() {
        openProfileFromSlide4()
        fillIn()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        assertKeptAfterReturning()
    }

    @Test
    fun c32_systemBack_doesTheSame_andNeverShowsSlideOne() {
        openProfileFromSlide4()
        fillIn()
        rule.mainClock.autoAdvance = false
        Espresso.pressBackUnconditionally()
        repeat(FRAMES) {
            assertEquals(0, rule.onAllNodesWithText("Welcome").fetchSemanticsNodes().size)
            rule.mainClock.advanceTimeByFrame()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertKeptAfterReturning()
    }

    @Test
    fun c33_openSheet_closesFirst() {
        openProfileFromSlide4()
        rule.onNodeWithText("More currencies").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("All currencies").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodesWithText("All currencies").fetchSemanticsNodes().size)
        rule.onNodeWithText("Make it yours").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitForIdle()
        rule.onNodeWithText("Event Budget").assertIsDisplayed()
    }

    @Test
    fun r37_saysItCanBeChangedLater_withoutAStepLine() {
        openProfileFromSlide4()
        rule.onNodeWithText("You can change all of this later in More.").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("ONE STEP", substring = true).fetchSemanticsNodes().size)
    }

    private companion object {
        const val FRAMES = 30
    }
}
