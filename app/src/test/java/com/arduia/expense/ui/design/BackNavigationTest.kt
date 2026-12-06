package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-NAV-1 R1-R4 (C2-C4): system back runs the same action as the on-screen back control. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h900dp")
@Category(ComposeUiTests::class)
class BackNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun systemBack_onHeaderScreen_runsHeaderBack() {
        var calls = 0
        rule.setContent { ProExpenseTheme { ProFlatHeader(title = "T", onBack = { calls++ }) } }
        rule.waitForIdle()
        systemBack()
        assertEquals(1, calls)
    }

    @Test
    fun systemBack_whenHeaderDefers_flowHandlerOwnsBack() {
        var header = 0
        var flow = 0
        rule.setContent {
            ProExpenseTheme {
                BackHandler { flow++ }
                ProFlatHeader(title = "T", onBack = { header++ }, systemBack = false)
            }
        }
        rule.waitForIdle()
        systemBack()
        assertEquals(0, header)
        assertEquals(1, flow)
    }

    @Test
    fun nestedStep_backGoesToParent_thenTab_thenHome() {
        var tab by mutableStateOf("Journal")
        var step by mutableStateOf("Detail")
        rule.setContent {
            ProExpenseTheme {
                BackHandler(enabled = tab != "Home") { tab = "Home" }
                if (tab == "Journal") {
                    BackHandler(enabled = step != "List") { step = "List" }
                }
            }
        }
        rule.waitForIdle()
        systemBack()
        rule.waitForIdle()
        assertEquals("List", step)
        assertEquals("Journal", tab)
        systemBack()
        rule.waitForIdle()
        assertEquals("Home", tab)
    }
}
