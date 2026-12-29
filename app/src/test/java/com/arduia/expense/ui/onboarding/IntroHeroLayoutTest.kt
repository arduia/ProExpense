package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.onboarding.ui.OnboardingScreenContent
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.IntroHeroMetrics
import com.arduia.expense.ui.splash.SplashScreen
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

/** US-ONB-1 Scenarios 9 and 11 (REQ-ONB-1 R28, R33, R34; C26, C30): one place for picture and title. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class IntroHeroLayoutTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val titles =
        listOf("Welcome", "Quick Log", "Money with friends", "Event Budget", "Reports", "Journal")

    @Test
    fun c30_titlesOfAllSlidesAndTheSplash_startAtOneHeight() = assertTitlesAreLevel()

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h728dp")
    fun c30_titlesAreLevel_whereTheListTakesRoomFromThePicture() = assertTitlesAreLevel()

    private fun assertTitlesAreLevel() {
        val showSplash = mutableStateOf(false)
        rule.setContent {
            ProExpenseTheme {
                if (showSplash.value) SplashScreen() else OnboardingScreenContent(onGetStarted = {})
            }
        }
        val tops =
            titles.associateWith { title ->
                val top =
                    rule
                        .onNodeWithText(title)
                        .getUnclippedBoundsInRoot()
                        .top.value
                if (title != titles.last()) rule.onNodeWithText("Next").performClick()
                rule.waitForIdle()
                top
            }
        showSplash.value = true
        rule.waitForIdle()
        val splash =
            rule
                .onNodeWithText("Pro Expense")
                .getUnclippedBoundsInRoot()
                .top.value
        assertEquals("$tops, splash $splash", 1, (tops.values + splash).map { Math.round(it) }.toSet().size)
    }

    @Test
    fun c26_lifetimeFree_isOnWelcomeOnly() {
        rule.setContent { ProExpenseTheme { OnboardingScreenContent(onGetStarted = {}) } }
        rule.onNodeWithText("Core features are lifetime free. No ads.").assertIsDisplayed()
        rule.onNodeWithText("Next").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Core features are lifetime free. No ads.").assertDoesNotExist()
    }

    @Test
    fun metrics_fullSizeOnAnUsualPhone() {
        assertEquals(IntroHeroMetrics(128.dp, 280.dp), IntroHeroMetrics.of(390.dp, 844.dp, 1f))
    }

    @Test
    fun metrics_leaveRoomForTheFreeList_butNotAtAnyPrice() {
        assertEquals(IntroHeroMetrics(64.dp, 252.dp), IntroHeroMetrics.of(360.dp, 728.dp, 1f))
        assertEquals(160.dp, IntroHeroMetrics.of(320.dp, 568.dp, 1f).pictureSize)
    }

    @Test
    fun metrics_pictureGivesWayFirst_andNeverDisappears() {
        val compact = IntroHeroMetrics.of(360.dp, 640.dp, 1f)
        assertTrue("$compact", compact.pictureSize < 280.dp && compact.pictureSize > 96.dp)
        assertEquals(96.dp, IntroHeroMetrics.of(844.dp, 390.dp, 1f).pictureSize)
        assertEquals(96.dp, IntroHeroMetrics.of(360.dp, 640.dp, 2f).pictureSize)
        listOf(1f, 2f).forEach { assertEquals(64.dp, IntroHeroMetrics.of(844.dp, 390.dp, it).pictureTop) }
    }
}
