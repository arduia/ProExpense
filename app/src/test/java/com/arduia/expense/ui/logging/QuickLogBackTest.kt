package com.arduia.expense.ui.logging

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.logging.ui.QuickLogFlow
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-NAV-1 R3/R4: system back steps Details -> Amount, then leaves the flow. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class QuickLogBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun back_fromDetails_returnsToAmount_thenSecondBackDismisses() {
        var dismissed = 0
        rule.setContent { ProExpenseTheme { QuickLogFlow(onDismiss = { dismissed++ }) } }
        rule.onNodeWithText("5").performClick()
        rule.onNodeWithText("Next >").performClick()
        rule.onNodeWithText("Details").assertIsDisplayed()

        systemBack()
        rule.waitForIdle()
        rule.onNodeWithText("Next >").assertIsDisplayed()
        assertEquals(0, dismissed)

        systemBack()
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }
}
