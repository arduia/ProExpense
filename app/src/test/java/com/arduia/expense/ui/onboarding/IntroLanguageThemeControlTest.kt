package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.espresso.Espresso
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.feature.onboarding.ui.IntroLanguageThemeControl
import com.arduia.expense.feature.onboarding.ui.OnboardingScreenContent
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** US-ONB-1 Scenarios 5–8 (REQ-ONB-1 R16–R24, C12–C20). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class IntroLanguageThemeControlTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val pillLabel = "Language English, theme System"

    private fun host(
        onTheme: (ThemeMode) -> Unit = {},
        onLanguage: (AppLanguage) -> Unit = {},
    ) {
        rule.setContent {
            ProExpenseTheme {
                var mode by remember { mutableStateOf(ThemeMode.SYSTEM) }
                var language by remember { mutableStateOf(AppLanguage.ENGLISH) }
                var open by remember { mutableStateOf(false) }
                IntroLanguageThemeControl(
                    language = language,
                    themeMode = mode,
                    open = open,
                    onOpenChange = { open = it },
                    onThemeModeChange = {
                        mode = it
                        onTheme(it)
                    },
                    onLanguageChange = {
                        language = it
                        onLanguage(it)
                    },
                )
            }
        }
    }

    @Test
    fun c12_closed_pillSpeaksBothChoices_andHasA48dpTarget() {
        host()
        rule.onNodeWithContentDescription(pillLabel).assertIsDisplayed()
        val bounds = rule.onNodeWithContentDescription(pillLabel).getUnclippedBoundsInRoot()
        assertTrue("touch target ${bounds.height}", bounds.height >= 48.dp)
        rule.onAllNodesWithText("THEME").assertCountEquals0()
    }

    @Test
    fun c19_open_themeFirst_defaultsMarked() {
        host()
        rule.onNodeWithContentDescription(pillLabel).performClick()
        rule.onNodeWithText("System").assertIsSelected()
        rule.onNodeWithText("English").assertIsSelected()
        val themeTop = rule.onNodeWithText("THEME").getUnclippedBoundsInRoot().top
        val languageTop = rule.onNodeWithText("LANGUAGE").getUnclippedBoundsInRoot().top
        assertTrue("Theme above Language", themeTop < languageTop)
    }

    @Test
    fun r21_languageRowsAndThemeToggle_haveA48dpTarget() {
        host()
        rule.onNodeWithContentDescription(pillLabel).performClick()
        listOf("English", "ไทย", "Dark").forEach {
            val h = rule.onNodeWithText(it).getUnclippedBoundsInRoot().height
            assertTrue("$it target $h", h >= 48.dp)
        }
    }

    @Test
    fun c14_pickTheme_appliesAndKeepsTheCardOpen() {
        var picked: ThemeMode? = null
        host(onTheme = { picked = it })
        rule.onNodeWithContentDescription(pillLabel).performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Dark").performClick()
        repeat(FRAMES) {
            rule.onNodeWithText("LANGUAGE").assertIsDisplayed()
            rule.mainClock.advanceTimeByFrame()
        }
        assertEquals(ThemeMode.DARK, picked)
        rule.onNodeWithContentDescription("Language English, theme Dark").assertIsDisplayed()
    }

    @Test
    fun c13_pickLanguage_reportsItAndClosesTheCard() {
        var picked: AppLanguage? = null
        host(onLanguage = { picked = it })
        rule.onNodeWithContentDescription(pillLabel).performClick()
        rule.onNodeWithText("ไทย").performClick()
        rule.waitForIdle()
        assertEquals(AppLanguage.THAI, picked)
        rule.onAllNodesWithText("LANGUAGE").assertCountEquals0()
    }

    @Test
    fun c16_systemBack_closesTheCard() {
        host()
        rule.onNodeWithContentDescription(pillLabel).performClick()
        rule.onNodeWithText("LANGUAGE").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitForIdle()
        rule.onAllNodesWithText("LANGUAGE").assertCountEquals0()
    }

    @Test
    fun c16_backWithCardOpen_closesTheCardAndKeepsTheSlide() {
        rule.setContent { ProExpenseTheme { OnboardingScreenContent(onGetStarted = {}, onSkip = {}, initialPage = 3) } }
        rule.waitForIdle()
        rule.onNodeWithText("Event Budget").assertIsDisplayed()
        rule.onNodeWithContentDescription(pillLabel).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("LANGUAGE").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitForIdle()
        rule.onAllNodesWithText("LANGUAGE").assertCountEquals0()
        rule.onNodeWithText("Event Budget").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitForIdle()
        rule.onNodeWithText("Money with friends").assertIsDisplayed()
    }

    @Test
    fun c12_pill_isOnEverySlide() {
        rule.setContent { ProExpenseTheme { OnboardingScreenContent(onGetStarted = {}, onSkip = {}) } }
        repeat(5) {
            rule.onNodeWithContentDescription(pillLabel).assertIsDisplayed()
            rule.onNodeWithText("Next").performClick()
            rule.waitForIdle()
        }
        rule.onNodeWithContentDescription(pillLabel).assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEquals0() =
        assertEquals(0, fetchSemanticsNodes().size)

    private companion object {
        const val FRAMES = 20
    }
}
