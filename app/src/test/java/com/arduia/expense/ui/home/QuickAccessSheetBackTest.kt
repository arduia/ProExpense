package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.QuickAccessTile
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

// Traces to REQ-HOME-3 navigation rule (sheet closes to Home on system back) and R8 (Home tile size).
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class QuickAccessSheetBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun systemBack_onCustomizeSheet_closesItOnce() {
        var closed = 0
        rule.setContent {
            ProExpenseTheme {
                ProBottomSheetHost(visible = true, title = "Customize", onClose = { closed++ }) {
                    QuickAccessPickerSheetContent(
                        order = listOf(QuickAccessTileType.Reports),
                        onToggle = {},
                        onReorder = { _, _ -> },
                        onReorderFinished = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals(1, closed)
    }

    @Test
    fun homeTiles_haveEqualSize() {
        val labels = listOf("Reports", "Debt", "Split", "Events")
        rule.setContent {
            ProExpenseTheme {
                Row {
                    labels.forEach {
                        QuickAccessTile(
                            label = it,
                            icon = ProIconGlyph.DragHandle,
                            onClick = {},
                            modifier = Modifier.width(90.dp),
                        )
                    }
                }
            }
        }
        val sizes = labels.map { rule.onNodeWithText(it).getUnclippedBoundsInRoot().let { r -> r.right - r.left } }
        assertEquals(1, sizes.distinct().size)
    }
}
