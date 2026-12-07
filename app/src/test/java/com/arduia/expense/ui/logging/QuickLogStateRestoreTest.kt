package com.arduia.expense.ui.logging

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.logging.ui.QuickLogFlow
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-UI-2 R7 / C11 (spec 17 annotation 4): a typed amount survives Add expense leaving
 * composition — covered by Categories on the Nav3 back stack, or recreated on rotation.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class QuickLogStateRestoreTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun c11_typedAmount_survivesSaveAndRestore() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent { ProExpenseTheme { QuickLogFlow(onDismiss = {}) } }
        rule.onNodeWithText("7").performClick()
        rule.onNodeWithText("3").performClick()

        restoration.emulateSavedInstanceStateRestore()

        val shown = rule.onAllNodesWithText("73", substring = true).fetchSemanticsNodes()
        assertTrue("typed amount 73 should be shown after restore", shown.isNotEmpty())
    }
}
