package com.arduia.expense.ui.home

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeMainCardChoice
import com.arduia.expense.domain.HomeSection
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HOME-4 C20, C25, R21: the layout survives a restart, and an order saved by an older version is kept. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeLayoutStoreTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("quick_access_prefs", Context.MODE_PRIVATE)

    @Test
    fun nothingSaved_isTheStandardHome() = assertEquals(HomeLayout(), HomeLayoutStore(context).load())

    @Test
    fun c20_savedLayout_isReadBack() {
        HomeLayoutStore(context).save(previewChangedLayout)
        assertEquals(previewChangedLayout, HomeLayoutStore(context).load())
    }

    @Test
    fun everythingHidden_staysHidden() {
        HomeLayoutStore(context).save(HomeLayout(sections = emptyList()))
        assertEquals(emptyList<HomeSection>(), HomeLayoutStore(context).load().sections)
    }

    @Test
    fun c25_orderFromTheLastVersion_isKept() {
        prefs.edit().putString("tile_order", "Split,Reports").commit()
        assertEquals(listOf(HomeShortcut.Split, HomeShortcut.Reports), HomeLayoutStore(context).load().shortcuts)
    }

    @Test
    fun c25_unorderedSetFromBeforeThat_isReadInTheStandardOrder() {
        prefs.edit().putStringSet("visible_tiles", setOf("Split", "Debt")).commit()
        assertEquals(listOf(HomeShortcut.Split, HomeShortcut.Debt), HomeLayoutStore(context).load().shortcuts)
    }

    // R23: Plans, saved by an earlier version, becomes Friends in the same place.
    @Test
    fun savedPlansShortcut_becomesFriends() {
        prefs.edit().putString("tile_order", "Events,Reports").commit()
        assertEquals(listOf(HomeShortcut.Friends, HomeShortcut.Reports), HomeLayoutStore(context).load().shortcuts)
    }

    @Test
    fun plansInTheOlderUnorderedSet_becomesFriendsToo() {
        prefs.edit().putStringSet("visible_tiles", setOf("Events", "Debt")).commit()
        assertEquals(listOf(HomeShortcut.Debt, HomeShortcut.Friends), HomeLayoutStore(context).load().shortcuts)
    }

    // REQ-UI-6 R5: the old standard order moves once, and nothing is written by reading it.
    @Test
    fun oldStandardOrder_isReadInTheNewOrder_withoutBeingWritten() {
        prefs.edit().putString("section_order", OLD_ORDER).commit()
        assertEquals(HomeLayout().sections, HomeLayoutStore(context).load().sections)
        assertEquals(HomeLayout().sections, HomeLayoutStore(context).load().sections)
        assertEquals(OLD_ORDER, prefs.getString("section_order", null))
    }

    @Test
    fun oldOrderChosenAgainAfterTheUpdate_isKept() {
        val chosen = HomeLayout().run { moveSection(sections.indexOf(HomeSection.Today), sections.size - 2) }
        HomeLayoutStore(context).save(chosen)
        assertEquals(OLD_ORDER.replace("Capture,", ""), prefs.getString("section_order", null))
        assertEquals(chosen, HomeLayoutStore(context).load())
    }

    // REQ-UI-7 C8: read in the new order, and nothing is written by reading it.
    @Test
    fun oldStandardShortcuts_areReadInTheNewOrder_withoutBeingWritten() {
        prefs
            .edit()
            .putString("tile_order", OLD_SHORTCUTS)
            .putInt("section_order_version", 2)
            .commit()
        repeat(2) { assertEquals(HomeLayout.standardShortcuts, HomeLayoutStore(context).load().shortcuts) }
        assertEquals(OLD_SHORTCUTS, prefs.getString("tile_order", null))
    }

    // REQ-UI-7 C11
    @Test
    fun loansPutBackBeforeSplit_staysThereAfterARestart() {
        val chosen = HomeLayout().moveShortcut(2, 1)
        HomeLayoutStore(context).save(chosen)
        assertEquals(OLD_SHORTCUTS, prefs.getString("tile_order", null))
        assertEquals(chosen, HomeLayoutStore(context).load())
    }

    // REQ-UI-7 C12, R9
    @Test
    fun todayAboveWeekChosenOnTheLastVersion_isKeptWhileTheShortcutsMove() {
        val sections = listOf(HomeSection.QuickAccess, HomeSection.Bills, HomeSection.Today, HomeSection.Week)
        prefs
            .edit()
            .putString("section_order", sections.joinToString(",") { it.name })
            .putString("tile_order", OLD_SHORTCUTS)
            .putString("main_card", "CurrentPlan")
            .putInt("section_order_version", 2)
            .commit()
        val expected = HomeLayout(sections, HomeLayout.standardShortcuts, HomeMainCardChoice.CurrentPlan)
        assertEquals(expected, HomeLayoutStore(context).load())
    }

    @Test
    fun savedAutomaticCard_opensOnMyMonth() {
        prefs.edit().putString("main_card", "Automatic").commit()
        assertEquals(HomeMainCardChoice.MyMonth, HomeLayoutStore(context).load().mainCard)
    }

    @Test
    fun seenLateLoans_areReadBack() {
        HomeLayoutStore(context).saveSeenLateLoans(setOf("a", "b"))
        assertEquals(setOf("a", "b"), HomeLayoutStore(context).loadSeenLateLoans())
    }

    private companion object {
        const val OLD_ORDER = "QuickAccess,Bills,Capture,Today,Week"
        const val OLD_SHORTCUTS = "Reports,Debt,Split,Friends"
    }
}
