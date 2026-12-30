package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeMainCardChoice
import com.arduia.expense.domain.HomeSection
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.selectRowHandleTag
import com.arduia.expense.ui.design.selectRowTag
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

/** REQ-HOME-4 C20, C24, C32 and the Customize row of the state matrix: every layout it saves is recorded. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class CustomizeHomeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var layout by mutableStateOf(HomeLayout())
    private val saved = mutableListOf<HomeLayout>()
    private var editing = 0

    private fun render() {
        rule.setContent {
            ProExpenseTheme {
                CustomizeHomeScreen(
                    layout = layout,
                    onChange = {
                        saved += it
                        layout = it
                    },
                    onEditShortcuts = { editing++ },
                    onBack = {},
                )
            }
        }
    }

    private fun toggle(section: HomeSection) {
        rule.onNodeWithTag(selectRowToggleTag(section.name), useUnmergedTree = true).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun drag(
        section: HomeSection,
        rows: Float,
        letGo: Boolean = true,
    ) {
        val node = rule.onNodeWithTag(selectRowHandleTag(section.name), useUnmergedTree = true)
        val step = rows * node.fetchSemanticsNode().size.height / DRAG_STEPS
        node.performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(0f, step)) }
            if (letGo) up() else cancel()
        }
        rule.waitForIdle()
    }

    /** Never in both groups, never in neither. */
    private fun assertEverySectionOnce() {
        saved.forEach { assertEquals(HomeSection.entries.toSet(), (it.sections + it.hiddenSections).toSet()) }
        HomeSection.entries.forEach { section ->
            rule.onAllNodesWithTag(selectRowTag(section.name)).assertCountEquals(1)
        }
    }

    @Test
    fun c20_draggingToday_savesTheOrderOnceWhenLetGo() {
        render()
        drag(HomeSection.Today, rows = -5.4f)
        assertEquals(1, saved.size)
        assertEquals(HomeSection.Today, layout.sections.first())
        assertEverySectionOnce()
    }

    @Test
    fun droppingOutsideTheList_keepsTheSavedOrder() {
        render()
        drag(HomeSection.Today, rows = -5.4f, letGo = false)
        assertEquals(emptyList<HomeLayout>(), saved)
        val tops = HomeSection.entries.map { rule.onNodeWithTag(selectRowTag(it.name)).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
    }

    @Test
    fun talkBackActions_moveARow() {
        render()
        val actions =
            rule
                .onNodeWithTag(selectRowTag(HomeSection.Bills.name))
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
        assertEquals(listOf("Move up", "Move to top", "Move down"), actions.map { it.label })
        rule.runOnUiThread { actions.first { it.label == "Move down" }.action() }
        rule.waitForIdle()
        assertEquals(listOf(HomeSection.QuickAccess, HomeSection.Week, HomeSection.Bills), layout.sections.take(3))
    }

    @Test
    fun hidingAndShowing_savesAtOnce_andHidingAllSaysSo() {
        render()
        toggle(HomeSection.Bills)
        assertEquals(listOf(HomeSection.Bills), layout.hiddenSections)
        toggle(HomeSection.Bills)
        assertEquals(HomeSection.Bills, layout.sections.last())
        assertEverySectionOnce()
        HomeSection.entries.forEach(::toggle)
        rule.onNodeWithText("Only the main card shows").assertExists()
        assertEverySectionOnce()
    }

    @Test
    fun c24_reset_asksFirst() {
        layout = previewChangedLayout.moveShortcut(0, 1)
        render()
        rule.onNodeWithText("Reset to the standard Home").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Keep mine").performClick()
        rule.waitForIdle()
        assertEquals(emptyList<HomeLayout>(), saved)
        rule.onNodeWithText("Reset to the standard Home").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Reset").performClick()
        rule.waitForIdle()
        assertEquals(HomeLayout(), layout)
        assertEquals(listOf("Reports", "Split", "Debt", "Friends"), layout.shortcuts.map { it.name })
        assertEverySectionOnce()
    }

    @Test
    fun c32_mainCardChoice_andEditOpensQuickAccess() {
        render()
        rule.onNodeWithText("Automatic").assertDoesNotExist()
        rule.onNodeWithText("My month").assertIsSelected()
        rule.onNodeWithText("Current plan").performClick()
        rule.waitForIdle()
        assertEquals(HomeMainCardChoice.CurrentPlan, layout.mainCard)
        rule.onNodeWithText("My month").performClick()
        rule.waitForIdle()
        assertEquals(HomeMainCardChoice.MyMonth, layout.mainCard)
        rule.onNodeWithText("Edit").performClick()
        assertEquals(1, editing)
    }

    private companion object {
        const val DRAG_STEPS = 10
    }
}
