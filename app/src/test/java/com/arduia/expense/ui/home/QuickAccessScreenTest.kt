package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.selectRowHandleTag
import com.arduia.expense.ui.design.selectRowToggleTag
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

/** REQ-HOME-4 C22, C23, R23: up to four shortcuts, never none, in the order the user gives them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class QuickAccessScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var layout by mutableStateOf(HomeLayout())
    private val saved = mutableListOf<HomeLayout>()

    private fun render() {
        rule.setContent {
            ProExpenseTheme {
                QuickAccessScreen(
                    layout = layout,
                    onChange = {
                        saved += it
                        layout = it
                    },
                    onBack = {},
                )
            }
        }
    }

    private fun toggle(shortcut: HomeShortcut) {
        rule.onNodeWithTag(selectRowToggleTag(shortcut.name), useUnmergedTree = true).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test
    fun c22_aFifthShortcut_isExplainedAndChangesNothing() {
        render()
        toggle(HomeShortcut.RecordLoan)
        rule.onNodeWithText("Up to 4 shortcuts fit on Home").assertExists()
        assertEquals(HomeLayout(), layout)
    }

    @Test
    fun c23_theLastShortcutStays_andSaysWhy() {
        layout = HomeLayout(shortcuts = listOf(HomeShortcut.Reports))
        render()
        rule.onNodeWithTag(selectRowToggleTag("Reports"), useUnmergedTree = true).assertIsNotEnabled()
        rule.onNodeWithText("At least one shortcut stays on Home").assertExists()
        toggle(HomeShortcut.Reports)
        assertEquals(emptyList<HomeLayout>(), saved)
    }

    @Test
    fun swappingOneShortcut_addsTheNewOneLast() {
        render()
        toggle(HomeShortcut.Friends)
        toggle(HomeShortcut.Categories)
        assertEquals(
            listOf(HomeShortcut.Reports, HomeShortcut.Debt, HomeShortcut.Split, HomeShortcut.Categories),
            layout.shortcuts,
        )
    }

    @Test
    fun draggingTheHandle_savesTheNewOrder() {
        render()
        val node = rule.onNodeWithTag(selectRowHandleTag("Friends"), useUnmergedTree = true)
        val step = -1.2f * node.fetchSemanticsNode().size.height / DRAG_STEPS
        node.performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(0f, step)) }
            up()
        }
        rule.waitForIdle()
        assertEquals(1, saved.size)
        assertEquals(listOf(HomeShortcut.Friends, HomeShortcut.Split), layout.shortcuts.takeLast(2))
    }

    private companion object {
        const val DRAG_STEPS = 8
    }
}
