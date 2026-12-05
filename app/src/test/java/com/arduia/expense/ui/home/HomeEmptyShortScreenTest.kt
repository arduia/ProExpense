package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.preview.previewHomeEmpty
import com.arduia.expense.ui.theme.ProDefaultDimens
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Bugfix guard: Home's empty state sat in a fixed Column, so on a short screen or with larger
 * text the "Log your first expense" pill was squeezed below its own text (cut mid-glyph) and the
 * "or tap + below" hint got zero height. The pill must keep its full height and the hint must be
 * reachable by scrolling.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp")
@Category(ComposeUiTests::class)
class HomeEmptyShortScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun setHomeEmpty(fontScale: Float) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme {
                    HomeShell(
                        state = previewHomeEmpty,
                        selectedTab = HomeNavTab.Home,
                        onTabSelected = {},
                        onAddClick = {},
                    )
                }
            }
        }
    }

    private fun assertActionAndHintIntact() {
        rule
            .onNodeWithText("Log your first expense")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(ProDefaultDimens.buttonLg.height)
        rule.onNodeWithText("or tap", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun shortScreen_largerText_buttonKeepsFullHeightAndHintIsReachable() {
        setHomeEmpty(fontScale = 1.3f)
        assertActionAndHintIntact()
    }

    @Test
    fun shortScreen_doubleText_buttonKeepsFullHeightAndHintIsReachable() {
        setHomeEmpty(fontScale = 2f)
        assertActionAndHintIntact()
    }
}
