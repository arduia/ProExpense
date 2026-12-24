package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HOME-5: every designed state of the week card, on the data of the approved mockups. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class HomeWeekCardScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun captureHome(
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ProExpenseTheme(darkTheme = darkTheme) {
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

    @Suppress("LongParameterList")
    private fun captureWeekCard(
        week: HomeWeekState,
        selectedIndex: Int = FRIDAY,
        category: String? = null,
        activeIndex: Int? = null,
        held: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        captureHome(layoutDirection = layoutDirection, darkTheme = darkTheme, fontScale = fontScale) {
            HomeWeekCard(
                week = week,
                selectedIndex = selectedIndex,
                onSelectDay = {},
                selectedCategory = category,
                previewActiveIndex = activeIndex,
                previewHeld = held,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    /** The menu floats in its own window; the screenshot is that window. */
    private fun captureMenu(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        // A popup window takes the system's text size, not a composition override.
        RuntimeEnvironment.setFontScale(fontScale)
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper).padding(16.dp)) {
                    HomeWeekCard(week = WeekFixtures.past, selectedIndex = FRIDAY, onSelectDay = {}, isMenuOpen = true)
                }
            }
        }
        val roots = composeTestRule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().lastIndex].captureRoboImageWithTolerance()
    }

    @Test
    fun home_weekCard_now() = captureWeekCard(WeekFixtures.current, selectedIndex = THURSDAY)

    @Test
    fun home_weekCard_now_dark() = captureWeekCard(WeekFixtures.current, selectedIndex = THURSDAY, darkTheme = true)

    @Test
    fun home_weekCard_past() = captureWeekCard(WeekFixtures.past)

    @Test
    fun home_weekCard_past_dark() = captureWeekCard(WeekFixtures.past, darkTheme = true)

    @Test
    fun home_weekCard_slide() = captureWeekCard(WeekFixtures.past, activeIndex = SATURDAY)

    @Test
    fun home_weekCard_slide_dark() = captureWeekCard(WeekFixtures.past, activeIndex = SATURDAY, darkTheme = true)

    @Test
    fun home_weekCard_hold() = captureWeekCard(WeekFixtures.past, activeIndex = WEDNESDAY, held = true)

    @Test
    fun home_weekCard_hold_dark() {
        captureWeekCard(WeekFixtures.past, activeIndex = WEDNESDAY, held = true, darkTheme = true)
    }

    @Test
    fun home_weekCard_category() = captureWeekCard(WeekFixtures.past, category = FUN)

    @Test
    fun home_weekCard_category_dark() = captureWeekCard(WeekFixtures.past, category = FUN, darkTheme = true)

    @Test
    fun home_weekCard_categoryDay() = captureWeekCard(WeekFixtures.past, category = FUN, activeIndex = FRIDAY)

    @Test
    fun home_weekCard_categoryDay_dark() {
        captureWeekCard(WeekFixtures.past, category = FUN, activeIndex = FRIDAY, darkTheme = true)
    }

    @Test
    fun home_weekCard_menu() = captureMenu()

    @Test
    fun home_weekCard_menu_dark() = captureMenu(darkTheme = true)

    @Test
    fun home_weekCard_menu_font200() = captureMenu(fontScale = 2f)

    @Test
    fun home_weekCard_empty() = captureWeekCard(WeekFixtures.empty, selectedIndex = SUNDAY)

    @Test
    fun home_weekCard_empty_dark() = captureWeekCard(WeekFixtures.empty, selectedIndex = SUNDAY, darkTheme = true)

    @Test
    fun home_weekCard_firstDay() = captureWeekCard(WeekFixtures.first, selectedIndex = 0)

    @Test
    fun home_weekCard_oneCategory() = captureWeekCard(WeekFixtures.oneCategory, selectedIndex = WEDNESDAY)

    @Test
    fun home_weekCard_largeDay() = captureWeekCard(WeekFixtures.largeDay, selectedIndex = 1)

    // C15: the largest amounts and long names.
    @Test
    fun home_weekCard_maxAmount() = captureWeekCard(WeekFixtures.huge)

    @Test
    fun home_weekCard_pastWeek_font200() = captureWeekCard(WeekFixtures.past, fontScale = 2f)

    @Test
    fun home_weekCard_pastWeek_rtl() = captureWeekCard(WeekFixtures.past, layoutDirection = LayoutDirection.Rtl)

    private companion object {
        const val WEDNESDAY = 2
        const val THURSDAY = 3
        const val FRIDAY = 4
        const val SATURDAY = 5
        const val SUNDAY = 6
        const val FUN = "entertainment"
    }
}
