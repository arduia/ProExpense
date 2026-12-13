package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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

/** REQ-ONB-1 A1: R10 (six slides in order), R11/R12 copy, C8, and the annotated back/indicator behaviour. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class OnboardingSlidesTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val titles =
        listOf("Welcome", "Quick Log", "Money with friends", "Event Budget", "Reports", "Journal")

    private fun render(initialPage: Int = 0) {
        rule.setContent {
            ProExpenseTheme {
                OnboardingScreenContent(onGetStarted = {}, onSkip = {}, initialPage = initialPage)
            }
        }
    }

    @Test
    fun nextWalksSixSlidesInOrder_C8() {
        render()
        titles.forEachIndexed { index, title ->
            rule.onNodeWithText(title).assertIsDisplayed()
            if (index < titles.lastIndex) {
                rule.onNodeWithText("Next").performClick()
                rule.waitForIdle()
            }
        }
        rule.onNodeWithText("Next").assertDoesNotExist()
    }

    @Test
    fun friendsSlideShowsItsCopy_R11() {
        render(initialPage = 2)
        rule.onNodeWithText("Money with friends").assertIsDisplayed()
        rule.onNodeWithText("One balance per person across splits and loans — then settle up.").assertIsDisplayed()
    }

    @Test
    fun reportsSlideShowsItsCopy_R12() {
        render(initialPage = 4)
        rule.onNodeWithText("Reports").assertIsDisplayed()
        rule.onNodeWithText("See where the month went.").assertIsDisplayed()
    }

    @Test
    fun sharedCostsSlideIsGone_R11() {
        render(initialPage = 2)
        rule.onNodeWithText("Shared Costs").assertDoesNotExist()
    }

    @Test
    fun lastSlideIsJournalWithoutSkip_R4() {
        render(initialPage = 5)
        rule.onNodeWithText("Journal").assertIsDisplayed()
        rule.onNodeWithText("Skip").assertDoesNotExist()
        rule.onNodeWithText("Get started").assertIsDisplayed()
    }

    @Test
    fun indicatorAnnouncesPageOfSix_annotation4() {
        render(initialPage = 2)
        rule.onNodeWithContentDescription("Page 3 of 6").assertExists()
    }

    @Test
    fun systemBackMovesToPreviousSlide_annotation3() {
        render(initialPage = 2)
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithText("Quick Log").assertIsDisplayed()
    }
}
