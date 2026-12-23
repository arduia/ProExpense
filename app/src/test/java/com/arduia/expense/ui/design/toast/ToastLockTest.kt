package com.arduia.expense.ui.design.toast

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.shell.ShellGate
import com.arduia.expense.ui.shell.allowsHomeOverlays
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** REQ-UI-5 R11, C10: nothing over the PIN lock, and a toast that was showing does not come back after unlock. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class ToastLockTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun c10_lockEndsTheToast_andItStaysGone() {
        var gate by mutableStateOf(ShellGate.Shell)
        var toast by mutableStateOf<ProToastData?>(ProToastData(ProToastKind.Done, "Expense saved"))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ProExpenseTheme {
                if (gate.allowsHomeOverlays()) ProToastHost(toast = toast, onDismiss = { toast = null })
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Expense saved").assertExists()

        gate = ShellGate.PinLock
        // Far less than the toast's own 200 ms way out, so it cannot simply have faded.
        rule.mainClock.advanceTimeBy(80)
        rule.onNodeWithText("Expense saved").assertDoesNotExist()
        assertNull(toast)

        gate = ShellGate.Shell
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Expense saved").assertDoesNotExist()
    }

    @Test
    fun r11_theAppsOwnHosts_areInsideTheLockGate() {
        val app = File("src/main/java/com/arduia/expense/ui/ExpenseApp.kt").readText()
        val gate = app.lastIndexOf("if (gate.allowsHomeOverlays()) {")
        listOf("ProToastHost(", "HomeSkippedToast(", "HomeDeletedToast(").forEach {
            assertTrue("$it is above the gate", app.indexOf(it) > gate)
        }
    }
}
