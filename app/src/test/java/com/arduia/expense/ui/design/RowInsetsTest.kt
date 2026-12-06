package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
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

/** REQ-UI-1 R2 (C2, C3): row insets come from the shared modifiers, not the call site. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h900dp")
@Category(ComposeUiTests::class)
class RowInsetsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun optionRow_insets14Horizontal12Vertical() {
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxWidth().testTag("row").proOptionRowPadding()) {
                    Box(Modifier.size(20.dp).testTag("content"))
                }
            }
        }
        val row = rule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        assertEquals(20f + 24f, row.height.value, 0.5f)
    }

    @Test
    fun listRow_insets16Horizontal() {
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.testTag("row").proListRowPadding()) {
                    Box(Modifier.size(20.dp))
                }
            }
        }
        val row = rule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        assertEquals(20f + 32f, row.width.value, 0.5f)
    }
}
