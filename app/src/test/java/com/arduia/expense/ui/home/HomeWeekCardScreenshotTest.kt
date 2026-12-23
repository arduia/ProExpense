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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.barValueLabels
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.preview.previewHomeWeekOldestEmpty
import com.arduia.expense.ui.preview.previewHomeWeekPast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HOME-2 R13–R21: the week card held, in a past week, empty, right to left and with the largest amount. */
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
        selectedIndex: Int,
        pressedIndex: Int? = null,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        captureHome(layoutDirection = layoutDirection, darkTheme = darkTheme, fontScale = fontScale) {
            HomeWeekCard(
                week = week,
                selectedIndex = selectedIndex,
                onSelectDay = {},
                previewPressedIndex = pressedIndex,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    @Test
    fun home_weekCard_held() = captureWeekCard(previewHomeWeek, previewHomeWeek.todayIndex, pressedIndex = 1)

    @Test
    fun home_weekCard_held_dark() {
        captureWeekCard(previewHomeWeek, previewHomeWeek.todayIndex, pressedIndex = 1, darkTheme = true)
    }

    @Test
    fun home_weekCard_oldestEmpty() = captureWeekCard(previewHomeWeekOldestEmpty, selectedIndex = 6)

    @Test
    fun home_weekCard_pastWeek_font200() = captureWeekCard(previewHomeWeekPast, selectedIndex = 2, fontScale = 2f)

    @Test
    fun home_weekCard_pastWeek_rtl() {
        captureWeekCard(previewHomeWeekPast, selectedIndex = 2, layoutDirection = LayoutDirection.Rtl)
    }

    // C28: the largest amount is shortened to "$999.9M" over its bar, the caption keeps it in full.
    @Test
    fun home_weekCard_maxAmount() {
        val maxCents = 99_999_999_999L
        val week =
            previewHomeWeek.copy(
                days =
                    previewHomeWeek.days.mapIndexed { index, day ->
                        if (index == 0) {
                            day.copy(
                                totalCents = maxCents,
                                totalLabel = "$999,999,999.99",
                                valueLabels = barValueLabels(maxCents, "$"),
                                barFraction = 1f,
                            )
                        } else {
                            day
                        }
                    },
            )
        captureWeekCard(week, selectedIndex = 0)
    }
}
