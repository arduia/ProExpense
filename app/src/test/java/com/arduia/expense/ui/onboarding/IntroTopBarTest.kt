package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.espresso.Espresso
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.feature.onboarding.ui.IntroTopBar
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

/** US-ONB-1 Scenarios 5–8 (REQ-ONB-1 R18, R20, R22, R25, R26, R31; C12, C14, C16, C18, C20–C24). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class IntroTopBarTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val languageButton = "Language English"
    private val themes = listOf("System theme", "Light theme", "Dark theme")

    private fun host(
        onTheme: (ThemeMode) -> Unit = {},
        onLanguage: (AppLanguage) -> Unit = {},
    ) {
        rule.setContent {
            var mode by remember { mutableStateOf(ThemeMode.SYSTEM) }
            var language by remember { mutableStateOf(AppLanguage.ENGLISH) }
            var open by remember { mutableStateOf(false) }
            ProExpenseTheme(darkTheme = mode == ThemeMode.DARK) {
                IntroTopBar(
                    language = language,
                    themeMode = mode,
                    onThemeModeChange = {
                        mode = it
                        onTheme(it)
                    },
                    onLanguageChange = {
                        language = it
                        onLanguage(it)
                    },
                    languageOpen = open,
                    onLanguageOpenChange = { open = it },
                )
            }
        }
    }

    private fun assertPopupClosed() = assertEquals(0, rule.onAllNodesWithText("ไทย").fetchSemanticsNodes().size)

    @Test
    fun c12_languageLeft_themeRight_systemSelected_nothingOpen() {
        host()
        rule.onNodeWithText("English", useUnmergedTree = true).assertExists()
        rule.onNodeWithContentDescription("System theme").assertIsSelected()
        rule.onNodeWithContentDescription("Light theme").assertIsNotSelected()
        rule.onNodeWithContentDescription("Dark theme").assertIsNotSelected()
        val language = rule.onNodeWithContentDescription(languageButton).getUnclippedBoundsInRoot()
        val theme = rule.onNodeWithContentDescription("System theme").getUnclippedBoundsInRoot()
        assertTrue("language ends ${language.right}, theme starts ${theme.left}", language.right <= theme.left)
        assertPopupClosed()
    }

    @Test
    fun c21_themeBlocks_areEqualAndTouchEachOther() {
        host()
        val blocks = themes.map { rule.onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
        blocks.forEach {
            assertEquals(36f, it.width.value, 0.5f)
            assertEquals(36f, it.height.value, 0.5f)
        }
        blocks.zipWithNext { a, b -> assertEquals(a.right.value, b.left.value, 0.5f) }
    }

    @Test
    fun languageButton_hasA48dpTarget() {
        host()
        val height = rule.onNodeWithContentDescription(languageButton).getUnclippedBoundsInRoot().height
        assertTrue("target $height", height >= 48.dp)
    }

    @Test
    fun c14_pickTheme_appliesAtOnce_andNothingOpens() {
        var picked: ThemeMode? = null
        host(onTheme = { picked = it })
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Dark theme").performClick()
        repeat(FRAMES) {
            assertPopupClosed()
            rule.mainClock.advanceTimeByFrame()
        }
        assertEquals(ThemeMode.DARK, picked)
        rule.onNodeWithContentDescription("Dark theme").assertIsSelected()
        rule.onNodeWithContentDescription("System theme").assertIsNotSelected()
    }

    @Test
    fun c22_popup_listsTheLanguagesOnly_currentMarked_belowTheButton() {
        host()
        rule.onNodeWithContentDescription(languageButton).performClick()
        rule.waitForIdle()
        AppLanguage.entries.forEach { entry ->
            val row = rule.onNodeWithText(entry.displayName).assertIsDisplayed()
            assertTrue(row.getUnclippedBoundsInRoot().height >= 48.dp)
        }
        rule.onNodeWithText("English").assertIsSelected()
        rule.onNodeWithText("ไทย").assertIsNotSelected()
    }

    @Test
    fun c13_pickLanguage_reportsItAndClosesThePopup() {
        var picked: AppLanguage? = null
        host(onLanguage = { picked = it })
        rule.onNodeWithContentDescription(languageButton).performClick()
        rule.onNodeWithText("ไทย").performClick()
        rule.waitForIdle()
        assertEquals(AppLanguage.THAI, picked)
        rule.onNodeWithContentDescription("Language ไทย").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("English").fetchSemanticsNodes().size)
    }

    @Test
    fun c16_back_closesThePopupFirst_thenMovesToThePreviousSlide() {
        rule.setContent { ProExpenseTheme { OnboardingScreenContent(onGetStarted = {}, initialPage = 3) } }
        rule.waitForIdle()
        rule.onNodeWithContentDescription(languageButton).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("ไทย").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitForIdle()
        assertPopupClosed()
        rule.onNodeWithText("Event Budget").assertIsDisplayed()
        Espresso.pressBack()
        rule.waitForIdle()
        rule.onNodeWithText("Money with friends").assertIsDisplayed()
    }

    @Test
    fun c12_topRow_staysInPlaceOnEverySlide() {
        rule.setContent { ProExpenseTheme { OnboardingScreenContent(onGetStarted = {}) } }
        val tops = mutableSetOf<Float>()
        repeat(SLIDES) { page ->
            (themes + languageButton).forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
            tops +=
                rule
                    .onNodeWithContentDescription(languageButton)
                    .getUnclippedBoundsInRoot()
                    .top.value
            if (page < SLIDES - 1) rule.onNodeWithText("Next").performClick()
            rule.waitForIdle()
        }
        assertEquals(1, tops.size)
    }

    private companion object {
        const val FRAMES = 20
        const val SLIDES = 6
    }
}
