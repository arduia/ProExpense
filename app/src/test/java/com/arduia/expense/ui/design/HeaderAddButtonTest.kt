package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.feature.loan.ui.LoanListScreen
import com.arduia.expense.feature.loan.ui.preview.previewLoanLent
import com.arduia.expense.feature.loan.ui.preview.previewLoanOwe
import com.arduia.expense.feature.sharedcost.ui.SharedCostsHistoryScreen
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedHistoryItems
import com.arduia.expense.testing.ComposeUiTests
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

/** REQ-UI-6 R7 / C11: New loan and New split are one button, in one place. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w400dp-h1700dp")
@Category(ComposeUiTests::class)
class HeaderAddButtonTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    @Composable
    private fun Screens() {
        Column {
            Box(Modifier.weight(1f)) {
                LoanListScreen(previewLoanLent, {}, onAddRecord = { calls += "lent" }, onRecordClick = {}, onBack = {})
            }
            Box(Modifier.weight(1f)) {
                LoanListScreen(previewLoanOwe, {}, onAddRecord = { calls += "owe" }, onRecordClick = {}, onBack = {})
            }
            Box(Modifier.weight(1f)) {
                SharedCostsHistoryScreen(previewSharedHistoryItems, { calls += "split" }, onItemClick = {}, onBack = {})
            }
        }
    }

    private fun render(fontScale: Float) =
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme { Screens() }
            }
        }

    private fun assertOneShape(buttons: List<DpRect>) {
        assertTrue(buttons.first().height.value >= TILE - TOLERANCE)
        buttons.forEach {
            assertEquals(buttons.first().height.value, it.height.value, TOLERANCE)
            assertEquals(buttons.first().right.value, it.right.value, TOLERANCE)
        }
        // Level with the back control of its own header.
        val backs = rule.onAllNodesWithContentDescription("Back")
        buttons.forEachIndexed { index, button ->
            assertEquals(backs[index].getUnclippedBoundsInRoot().middle, button.middle, TOLERANCE)
        }
    }

    @Test
    fun c11_sameHeightAndPlace_onLoansAndSharedCosts() {
        render(fontScale = 1f)
        val loans = rule.onAllNodes(hasText("New loan") and hasClickAction())
        val split = rule.onNode(hasText("New split") and hasClickAction())
        assertOneShape(listOf(loans[0], loans[1], split).map { it.getUnclippedBoundsInRoot() })
        loans[0].performClick()
        loans[1].performClick()
        split.performClick()
        assertEquals(listOf("lent", "owe", "split"), calls)
    }

    @Test
    fun atVeryLargeText_onlyThePlusShows_andTheWordsAreReadAloud() {
        render(fontScale = 2f)
        rule.onNode(hasText("New loan")).assertDoesNotExist()
        rule.onNode(hasText("New split")).assertDoesNotExist()
        val loans = rule.onAllNodes(hasContentDescription("New loan") and hasClickAction())
        val split = rule.onNode(hasContentDescription("New split") and hasClickAction())
        val bounds = listOf(loans[0], loans[1], split).map { it.getUnclippedBoundsInRoot() }
        assertOneShape(bounds)
        assertEquals(bounds[0].width.value, bounds[2].width.value, TOLERANCE)
    }

    private val DpRect.middle get() = (top.value + bottom.value) / 2

    private companion object {
        const val TILE = 44f
        const val TOLERANCE = 0.5f
    }
}
