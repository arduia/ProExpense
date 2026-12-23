package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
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
 * text around it got zero height. The pill must keep its full height and all of it must be reachable by
 * scrolling (REQ-HOME-4 C17).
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
                        state = previewHomeFirstDay,
                        selectedTab = HomeNavTab.Home,
                        onTabSelected = {},
                        onAddClick = {},
                        actions = HomeActions(),
                    )
                }
            }
        }
    }

    private fun assertActionAndTextIntact() {
        val text = hasText("Start by logging", substring = true)
        rule.onNodeWithTag("home_list").performScrollToNode(text)
        rule.onNode(text).assertIsDisplayed()
        rule.onNodeWithTag("home_list").performScrollToNode(hasText("Log your first expense"))
        rule
            .onNodeWithText("Log your first expense")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(ProDefaultDimens.buttonLg.height)
    }

    @Test
    fun shortScreen_largerText_buttonKeepsFullHeightAndTextIsReachable() {
        setHomeEmpty(fontScale = 1.3f)
        assertActionAndTextIntact()
    }

    @Test
    fun shortScreen_doubleText_buttonKeepsFullHeightAndTextIsReachable() {
        setHomeEmpty(fontScale = 2f)
        assertActionAndTextIntact()
    }
}
