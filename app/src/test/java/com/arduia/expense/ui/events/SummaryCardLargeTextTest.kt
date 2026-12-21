package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.EventBudgetSummaryCard
import com.arduia.expense.ui.design.EventBudgetSummaryState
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

// Accessibility (large text): the plan summary never breaks an amount or runs its captions together.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp")
@Category(ComposeUiTests::class)
class SummaryCardLargeTextTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var cardWidth = 312.dp

    private fun show(fontScale: Float) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme {
                    EventBudgetSummaryCard(
                        EventBudgetSummaryState(
                            eyebrow = "REMAINING",
                            remainingLabel = "$1,240",
                            spentLabel = "$760",
                            budgetLabel = "$2,000",
                            spentCaption = "Spent",
                            budgetCaption = "Budget",
                            progress = 0.38f,
                            footerStartLabel = "38% spent",
                            footerEndLabel = "$88/day pace",
                        ),
                        modifier = Modifier.width(cardWidth),
                    )
                }
            }
        }
    }

    private fun lineCount(text: String): Int {
        val results = mutableListOf<TextLayoutResult>()
        rule
            .onNodeWithText(text)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(results)
        return results.single().lineCount
    }

    @Test
    fun atDoubleTextTheAmountStaysOnOneLineBesideOrUnderTheRing() {
        show(fontScale = 2f)
        assertEquals(1, lineCount("$1,240"))
        assertEquals(1, lineCount("REMAINING"))
        val ring = rule.onNodeWithText("38%").getBoundsInRoot()
        val amount = rule.onNodeWithText("$1,240").getBoundsInRoot()
        assertTrue(
            "amount clears the ring: ring=$ring amount=$amount",
            amount.left >= ring.right || amount.top >= ring.bottom,
        )
    }

    @Test
    fun onANarrowCardAtDoubleTextTheAmountMovesUnderTheRing() {
        cardWidth = 260.dp
        show(fontScale = 2f)
        assertEquals(1, lineCount("$1,240"))
        val ring = rule.onNodeWithText("38%").getBoundsInRoot()
        val amount = rule.onNodeWithText("$1,240").getBoundsInRoot()
        assertTrue("amount sits below the ring: ring=$ring amount=$amount", amount.top >= ring.bottom)
    }

    @Test
    fun atDoubleTextTheFooterCaptionsDoNotTouch() {
        show(fontScale = 2f)
        val start = rule.onNodeWithText("38% spent").getBoundsInRoot()
        val end = rule.onNodeWithText("$88/day pace").getBoundsInRoot()
        assertTrue("captions either have a gap or stack", end.left > start.right || end.top >= start.bottom)
        assertEquals(1, lineCount("$88/day pace"))
    }

    @Test
    fun atNormalTextTheAmountSitsBesideTheRing() {
        show(fontScale = 1f)
        val ring = rule.onNodeWithText("38%").getBoundsInRoot()
        val amount = rule.onNodeWithText("$1,240").getBoundsInRoot()
        assertTrue("amount is to the right of the ring", amount.left >= ring.right)
    }
}
