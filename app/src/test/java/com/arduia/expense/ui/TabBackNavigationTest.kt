package com.arduia.expense.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.arduia.expense.feature.auth.PinEntryUiState
import com.arduia.expense.feature.auth.ui.PinEntryScreen
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-NAV-1 C4, C5, C7: tab back goes to Home then exits; an overlay wins; PIN entry has no back. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h900dp")
@Category(ComposeUiTests::class)
class TabBackNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun c5_budgetTab_backGoesHome_thenSecondBackExits() {
        var tab by mutableStateOf(HomeNavTab.Budget)
        rule.setContent { HomeTabBackHandler(selectedTab = tab, onHome = { tab = HomeNavTab.Home }) }
        rule.waitForIdle()

        systemBack()
        rule.waitForIdle()
        assertEquals(HomeNavTab.Home, tab)
        assertFalse(rule.activity.isFinishing)

        systemBack()
        rule.waitForIdle()
        assertTrue(rule.activity.isFinishing)
    }

    @Test
    fun c4_overlayOnTab_backClosesOverlay_andKeepsTheTab() {
        var tab by mutableStateOf(HomeNavTab.Journal)
        var overlay by mutableStateOf(true)
        rule.setContent {
            ProExpenseTheme {
                HomeTabBackHandler(selectedTab = tab, onHome = { tab = HomeNavTab.Home })
                if (overlay) ProFlatHeader(title = "Reports", onBack = { overlay = false })
            }
        }
        rule.waitForIdle()

        systemBack()
        rule.waitForIdle()
        assertFalse(overlay)
        assertEquals(HomeNavTab.Journal, tab)
    }

    @Test
    fun c7_pinEntry_hasNoBackControl() {
        rule.setContent {
            ProExpenseTheme {
                PinEntryScreen(
                    state = PinEntryUiState(filledDots = 0),
                    onDigit = {},
                    onBackspace = {},
                    onBiometric = {},
                    onForgot = {},
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Back").assertDoesNotExist()
        systemBack()
        rule.waitForIdle()
        assertTrue(rule.activity.isFinishing)
    }
}
