package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.data.FoundProfile
import com.arduia.expense.feature.onboarding.ui.FirstLaunchFlow
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.feature.onboarding.ui.ProfileSetupDraft
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.more.FakeProfileRepository
import com.arduia.expense.ui.more.ProfileEditor
import com.arduia.expense.ui.more.ProfileEditorState
import com.arduia.expense.ui.more.toSetupDraft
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
        tester.setContent { ProExpenseTheme { FirstLaunchFlow(profile = ProfileSetupDraft(), onComplete = {}) } }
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
    fun recreation_keepsTheTypedNameAndTheChosenAvatarAndCurrency() {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            val scope = rememberCoroutineScope()
            val create = { state: ProfileEditorState ->
                ProfileEditor(scope, FakeProfileRepository(""), { null }, state)
            }
            val editor =
                rememberSaveable(saver = ProfileEditor.saver(create)) {
                    create(ProfileEditorState(isOpen = true))
                }
            val state by editor.state.collectAsState()
            ProExpenseTheme {
                FirstLaunchFlow(
                    profile = editor.toSetupDraft(state, GoogleProfileUi(), FoundProfile()),
                    onComplete = {},
                )
            }
        }
        rule.onNodeWithText("Get started").performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextInput("Maya")
        rule.onNodeWithContentDescription("Add your picture").performClick()
        rule.onNodeWithTag("picker-avatar-4").performClick()
        rule.onNodeWithText("EUR").performClick()
        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithText("Hi, Maya").assertIsDisplayed()
        rule.onNodeWithContentDescription("Change your picture").assertIsDisplayed()
        rule.onNodeWithText("Tracking in Euro · EUR").assertIsDisplayed()
    }
}
