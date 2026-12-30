package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeSection
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.duoIconTag
import com.arduia.expense.ui.design.selectRowTag
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.theme.ProArtboard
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

/** REQ-HOME-4: the same role measures the same wherever it is drawn. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeSharedRolesTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun height(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { it.bottom - it.top }

    @Test
    fun shortcuts_shareOneSize_evenWhenTwoPerRow() {
        rule.setContent { ProExpenseTheme { HomeScreenContent(previewHomeLongShortcuts, HomeActions()) } }
        val sizes =
            previewHomeLongShortcuts.model.layout.shortcuts.map {
                rule.onNodeWithTag(shortcutPillTag(it.name)).getUnclippedBoundsInRoot().let { r ->
                    (r.right - r.left).value.toInt() to (r.bottom - r.top).value.toInt()
                }
            }
        // Half a width can round one pixel either way.
        assertTrue("shortcuts measure $sizes", sizes.maxOf { it.first } - sizes.minOf { it.first } <= 1)
        assertEquals("$sizes", 1, sizes.map { it.second }.distinct().size)
        assertTrue(sizes.first().second >= MIN_SHORTCUT_DP)
    }

    // REQ-UI-7 R4
    @Test
    fun shortcutIcon_is28dp_andStandsAboveItsName() {
        rule.setContent { ProExpenseTheme { HomeScreenContent(previewHomeBudget, HomeActions()) } }
        HomeLayout.standardShortcuts.forEach { shortcut ->
            val inTile = hasAnyAncestor(hasTestTag(shortcutPillTag(shortcut.name)))
            val tag = duoIconTag(ShortcutLook.of(shortcut).glyph)
            val icon = rule.onNode(hasTestTag(tag) and inTile, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val name = rule.onNode(hasAnyText and inTile, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(SHORTCUT_ICON_DP, (icon.right - icon.left).value, 1f)
            assertEquals(SHORTCUT_ICON_DP, (icon.bottom - icon.top).value, 1f)
            assertTrue("$shortcut: icon ends ${icon.bottom}, name starts ${name.top}", name.top >= icon.bottom)
        }
    }

    @Test
    fun selectRows_shareOneHeight_onBothSettingsScreens() {
        var quickAccess by mutableStateOf(false)
        rule.setContent {
            ProExpenseTheme {
                if (quickAccess) {
                    QuickAccessScreen(HomeLayout(), {}, {})
                } else {
                    CustomizeHomeScreen(HomeLayout(), {}, {}, {})
                }
            }
        }
        val sections = HomeSection.entries.map { height(selectRowTag(it.name)).value }
        quickAccess = true
        rule.waitForIdle()
        val shortcuts = HomeLayout.standardShortcuts.map { height(selectRowTag(it.name)).value }
        val all = sections + shortcuts
        assertTrue("rows measure $all", all.max() - all.min() <= 1f)
    }

    @Test
    fun cards_shareTheirLeftAndRightEdge() {
        rule.setContent { ProExpenseTheme { HomeScreenContent(previewHomeBudget, HomeActions()) } }
        val edges =
            listOf("home_main_card", "home_due_card").map { tag ->
                rule.onNodeWithTag("home_list").performScrollToNode(hasTestTag(tag))
                rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { it.left to it.right }
            }
        assertEquals(1, edges.distinct().size)
    }

    private companion object {
        const val MIN_SHORTCUT_DP = 44
        const val SHORTCUT_ICON_DP = 28f
        val hasAnyText = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
    }
}
