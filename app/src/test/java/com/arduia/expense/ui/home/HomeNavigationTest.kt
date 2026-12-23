package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.shell.ShellBackStack
import com.arduia.expense.ui.shell.ShellNavDisplay
import com.arduia.expense.ui.shell.ShellRoute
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

/**
 * REQ-HOME-4 C33 and TD-HOME-5's navigation table, on the real shell stack: on-screen back and system back reach the
 * same place.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = at(25)

    private fun host() =
        HomeHost(
            HomeLayoutStore(rule.activity),
            mutableStateOf<String?>(null),
            mutableStateOf<LedgerSource?>(null),
        )

    private val stack = ShellBackStack()
    private lateinit var home: HomeHost

    private val page =
        object : HomePageActions {
            override fun onShortcut(shortcut: HomeShortcut) {
                when (shortcut) {
                    HomeShortcut.Friends -> stack.open(ShellRoute.People)
                    else -> home.moneySheet = LedgerSource.LOAN
                }
            }

            override fun onCustomize() = stack.open(ShellRoute.CustomizeHome)
        }

    private val sheetActions =
        object : MoneySheetActions {
            override fun onClose() {
                home.moneySheet = null
            }

            override fun onPerson(personKey: String) {
                onClose()
                stack.open(ShellRoute.Person(personKey))
            }
        }

    /** The routes as ExpenseApp wires them. */
    private fun render() {
        home = host()
        rule.setContent {
            ProExpenseTheme {
                ShellNavDisplay(backStack = stack) { route ->
                    when (route) {
                        ShellRoute.Tabs ->
                            HomeScreenContent(
                                previewHomeBudget.copy(model = previewHomeBudget.model.copy(layout = home.layout)),
                                HomeActions(page = page),
                            )
                        ShellRoute.CustomizeHome ->
                            CustomizeHomeScreen(
                                layout = home.layout,
                                onChange = home::changeLayout,
                                onEditShortcuts = { stack.open(ShellRoute.QuickAccess) },
                                onBack = { stack.close(ShellRoute.CustomizeHome) },
                            )
                        ShellRoute.QuickAccess ->
                            QuickAccessScreen(home.layout, home::changeLayout, { stack.close(ShellRoute.QuickAccess) })
                        else -> androidx.compose.material3.Text(route.id)
                    }
                }
                HomeMoneySheetHost(home, ledgerOf(testDebt("a", "Dewi")), CurrencyCode("USD"), now) { sheetActions }
            }
        }
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun onScreenBack() {
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
    }

    private fun openQuickAccess() {
        rule.onNodeWithTag("home_list").performScrollToNode(hasText("Customize Home"))
        rule.onNodeWithText("Customize Home").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Edit").performClick()
        rule.waitForIdle()
        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.CustomizeHome, ShellRoute.QuickAccess), stack.entries.toList())
    }

    @Test
    fun quickAccess_thenCustomize_thenHome_withBothBacks() {
        render()
        listOf(::onScreenBack, ::systemBack).forEach { back ->
            openQuickAccess()
            back()
            assertEquals(ShellRoute.CustomizeHome, stack.top)
            back()
            assertEquals(ShellRoute.Tabs, stack.top)
        }
    }

    @Test
    fun c33_holdAShortcut_changeTheOrder_backToTheSamePlace() {
        render()
        rule.onNodeWithTag("home_list").performTouchInput {
            down(center)
            moveBy(Offset(0f, -SCROLL_PX))
            up()
        }
        rule.waitForIdle()
        val before = rule.onNodeWithTag(shortcutPillTag("Reports")).getUnclippedBoundsInRoot().top

        rule.onNodeWithTag(shortcutPillTag("Reports")).performTouchInput { longClick() }
        rule.waitForIdle()
        assertEquals(ShellRoute.CustomizeHome, stack.top)
        rule.runOnUiThread { home.changeLayout(home.layout.moveShortcut(0, 1)) }
        systemBack()

        assertEquals(
            before.value,
            rule
                .onNodeWithTag(shortcutPillTag("Reports"))
                .getUnclippedBoundsInRoot()
                .top.value,
            1f,
        )
        val lefts =
            listOf("Debt", "Reports").map { name ->
                rule.onNodeWithTag(shortcutPillTag(name)).getUnclippedBoundsInRoot().left
            }
        assertEquals(lefts.sorted(), lefts)
    }

    @Test
    fun sheet_backClosesItOverHome() {
        render()
        rule.onNodeWithTag(shortcutPillTag("Debt")).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("money_sheet").assertExists()
        systemBack()
        rule.onNodeWithTag("money_sheet").assertDoesNotExist()
        assertEquals(ShellRoute.Tabs, stack.top)
    }

    @Test
    fun friendsShortcut_opensFriends_andBackReturnsToHome() {
        render()
        rule.onNodeWithTag(shortcutPillTag("Friends")).performClick()
        rule.waitForIdle()
        assertEquals(listOf(ShellRoute.Tabs, ShellRoute.People), stack.entries.toList())
        systemBack()
        assertEquals(ShellRoute.Tabs, stack.top)
    }

    @Test
    fun personFromTheSheet_backReturnsToHomeWithoutTheSheet() {
        render()
        rule.onNodeWithTag(shortcutPillTag("Debt")).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("money_person_dewi_OWED_TO_ME").performClick()
        rule.waitForIdle()
        assertEquals(ShellRoute.Person("dewi"), stack.top)
        systemBack()
        assertEquals(ShellRoute.Tabs, stack.top)
        rule.onNodeWithTag("money_sheet").assertDoesNotExist()
    }

    private companion object {
        const val SCROLL_PX = 150f
    }
}
