package com.arduia.expense.ui.home

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.feature.loan.ui.people.PeopleActions
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.PeopleUiState
import com.arduia.expense.feature.loan.ui.people.previewPeopleEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleFilterEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleSearchEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleSearchEmptyInAll
import com.arduia.expense.feature.sharedcost.ui.SharedCostsArchivedScreen
import com.arduia.expense.feature.sharedcost.ui.preview.previewArchivedHistoryItems
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProDuoGlyph
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.duoIconTag
import com.arduia.expense.ui.design.rowKindBadgeOverride
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProDarkColors
import com.arduia.expense.ui.theme.ProDuoTone
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.ProLightColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-7 R1, R3, R6: a service has one icon in one pair of shades, wherever it is shown. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ServiceIconsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun render(content: @Composable () -> Unit) = rule.setContent { ProExpenseTheme(content = content) }

    private fun iconsShown(glyph: ProDuoGlyph): Int =
        rule.onAllNodesWithTag(duoIconTag(glyph), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun tool(id: String) = previewMoreHub.features.single { it.id == id }.icon

    private fun shortcut(shortcut: HomeShortcut) = ShortcutLook.of(shortcut).glyph

    @Test
    fun c1_c3_toolsOfMore_haveTheShortcutsIcons() {
        assertEquals(tool("reports"), shortcut(HomeShortcut.Reports))
        assertEquals(tool("loan"), shortcut(HomeShortcut.Debt))
        assertEquals(tool("shared"), shortcut(HomeShortcut.Split))
        assertEquals(tool("people"), shortcut(HomeShortcut.Friends))
        assertEquals(tool("categories"), shortcut(HomeShortcut.Categories))
    }

    @Test
    fun c2_theOtherShortcuts_haveTheirTones() {
        assertEquals(ProDuoTone.Loans, shortcut(HomeShortcut.RecordLoan).tone)
        assertEquals(ProDuoTone.Categories, shortcut(HomeShortcut.Categories).tone)
        assertEquals(ProDuoTone.Settings, shortcut(HomeShortcut.SearchJournal).tone)
    }

    @Test
    fun c3_everySetting_isSlate() {
        previewMoreHub.settings.forEach { assertEquals(it.id, ProDuoTone.Settings, it.icon.tone) }
    }

    @Test
    fun c15_everySharedCost_hasTheSplitIcon() {
        render { SharedCostsArchivedScreen(items = previewArchivedHistoryItems, onItemClick = {}, onBack = {}) }
        assertEquals(previewArchivedHistoryItems.size, iconsShown(shortcut(HomeShortcut.Split)))
    }

    @Test
    fun c15_friendsWithNobodyYet_hasTheFriendsIcon() = assertFriendsMessage(previewPeopleEmpty)

    @Test
    fun friendsWithNoMatch_hasTheFriendsIcon() = assertFriendsMessage(previewPeopleSearchEmpty)

    @Test
    fun friendsWithNoMatchInAll_hasTheFriendsIcon() = assertFriendsMessage(previewPeopleSearchEmptyInAll)

    @Test
    fun friendsWithAnEmptyFilter_hasTheFriendsIcon() = assertFriendsMessage(previewPeopleFilterEmpty)

    private fun assertFriendsMessage(state: PeopleUiState) {
        render { PeopleScreen(state, PeopleActions()) }
        assertEquals(1, iconsShown(shortcut(HomeShortcut.Friends)))
    }

    @Test
    fun c16_splitEntriesAreTeal_loanEntriesStayGreenAndRed() =
        listOf(ProLightColors, ProDarkColors).forEach { colors ->
            val split = checkNotNull(rowKindBadgeOverride(ProRowKind.SPLIT, colors))
            assertEquals(shortcut(HomeShortcut.Split), split.first)
            assertEquals(colors.splitTint, split.second.tint)
            val lent = checkNotNull(rowKindBadgeOverride(ProRowKind.LOAN_LENT, colors))
            assertEquals(ProIconGlyph.FeatLoan to colors.success, lent.first to lent.second.accent)
            val owed = checkNotNull(rowKindBadgeOverride(ProRowKind.LOAN_OWED, colors))
            assertEquals(ProIconGlyph.FeatLoan to colors.danger, owed.first to owed.second.accent)
        }

    // C8 and the state matrix: the old order is never drawn, not even in the first frame.
    @Test
    fun c8_firstFrameAfterTheUpdate_isAlreadyInTheNewOrder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context
            .getSharedPreferences("quick_access_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("tile_order", "Reports,Debt,Split,Friends")
            .putInt("section_order_version", 2)
            .commit()
        rule.mainClock.autoAdvance = false
        render {
            val home = rememberHomeHost()
            val model = previewHomeBudget.model.copy(layout = home.layout)
            HomeScreenContent(previewHomeBudget.copy(model = model), HomeActions())
        }
        repeat(FRAMES) { frame ->
            val lefts =
                listOf("Reports", "Split", "Debt", "Friends").map {
                    rule.onNodeWithTag(shortcutPillTag(it)).getUnclippedBoundsInRoot().left
                }
            assertEquals("frame $frame", lefts.sorted(), lefts)
            rule.mainClock.advanceTimeByFrame()
        }
    }

    private companion object {
        const val FRAMES = 10
    }
}
