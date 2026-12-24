package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.shell.ShellGate
import com.arduia.expense.ui.shell.allowsHomeOverlays
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HOME-4 C28, R25: locking the app closes an open sheet, and unlocking does not bring it back. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeSheetLockTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = at(25)

    private fun host() =
        HomeHost(
            HomeLayoutStore(rule.activity),
            mutableStateOf<String?>(null),
            mutableStateOf<LedgerSource?>(null),
        )

    @Test
    fun c28_lockClosesTheSheet_andItStaysClosed() {
        val host = host().apply { moneySheet = LedgerSource.LOAN }
        var gate by mutableStateOf(ShellGate.Shell)
        rule.setContent {
            ProExpenseTheme {
                HomeSheetClosesOnLock(host, gate)
                if (gate.allowsHomeOverlays()) {
                    HomeMoneySheetHost(host, ledgerOf(), CurrencyCode("USD"), now) { object : MoneySheetActions {} }
                }
            }
        }
        rule.onNodeWithTag("money_sheet").assertExists()

        gate = ShellGate.PinLock
        rule.waitForIdle()
        rule.onNodeWithTag("money_sheet").assertDoesNotExist()

        gate = ShellGate.Shell
        rule.waitForIdle()
        rule.onNodeWithTag("money_sheet").assertDoesNotExist()
        assertNull(host.moneySheet)
    }

    // REQ-HOME-5 C17: the week menu floats above the page, so locking closes it too.
    @Test
    fun lockClosesTheWeekMenu_andItStaysClosed() {
        val host = host().apply { isWeekMenuOpen = true }
        var gate by mutableStateOf(ShellGate.Shell)
        rule.setContent { HomeSheetClosesOnLock(host, gate) }

        gate = ShellGate.PinLock
        rule.waitForIdle()
        gate = ShellGate.Shell
        rule.waitForIdle()

        assertFalse(host.isWeekMenuOpen)
    }
}
