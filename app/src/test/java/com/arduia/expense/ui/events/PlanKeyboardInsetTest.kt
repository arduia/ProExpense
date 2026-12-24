package com.arduia.expense.ui.events

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.arduia.expense.feature.plan.ui.PlanCurrencyScreen
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.SetupFriends
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.previewFriendOptions
import com.arduia.expense.feature.plan.ui.previewGroupSetupForm
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-4 S1, S6 — an open keyboard never covers the next action: the pinned button rises above it.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class PlanKeyboardInsetTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val keyboardDp = 320

    private fun openKeyboard() {
        rule.runOnUiThread {
            val root = rule.activity.window.decorView
            val px = (keyboardDp * root.resources.displayMetrics.density).toInt()
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px))
                    .setVisible(WindowInsetsCompat.Type.ime(), true)
                    .build()
            composeView(root)?.let { ViewCompat.dispatchApplyWindowInsets(it, insets) }
        }
        rule.waitForIdle()
    }

    private fun composeView(v: View): View? =
        when (v) {
            is ComposeView -> v
            is android.view.ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { composeView(v.getChildAt(it)) }
            else -> null
        }

    private fun assertAboveKeyboard(text: String) {
        val bottom = rule.onNodeWithText(text).getBoundsInRoot().bottom
        val limit = (ProArtboard.PIXEL_9_PRO_HEIGHT_DP - keyboardDp).dp
        assertTrue("$text ends at $bottom, keyboard starts at $limit", bottom <= limit)
    }

    private fun setContent(content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(rule.activity.window, false) }
        rule.setContent { ProExpenseTheme { content() } }
    }

    @Test
    fun createStaysAboveTheKeyboardOnSetup() {
        setContent {
            PlanSetupScreen(
                form = EventCreateFormState(name = "Bali", isTrip = true),
                dirty = true,
                onBack = {},
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
            )
        }
        openKeyboard()
        assertAboveKeyboard("Create trip")
    }

    // REQ-PLN-6 — the last field of the form is where typing happens: it stays between the header and the keyboard.
    @Test
    fun theDescriptionStaysAboveTheKeyboardWhileTyping() {
        setContent {
            var form by remember { mutableStateOf(EventCreateFormState(name = "Bali")) }
            PlanSetupScreen(
                form = form,
                dirty = true,
                onBack = {},
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
                onDescriptionChange = { form = form.copy(description = it) },
            )
        }
        openKeyboard()
        val fields = rule.onAllNodes(hasSetTextAction())
        val field = fields[fields.fetchSemanticsNodes().lastIndex]
        field.performScrollTo().performClick()
        field.performTextInput((1..12).joinToString("\n") { "Line $it" })
        rule.waitForIdle()
        val button = rule.onNodeWithText("Create event").getBoundsInRoot().top
        val bottom = field.getBoundsInRoot().bottom
        assertTrue("the box ends at $bottom, the button starts at $button", bottom <= button)
    }

    @Test
    fun addFriendStaysAboveTheKeyboardInTheSheet() {
        setContent {
            PlanSetupScreen(
                form = previewGroupSetupForm,
                dirty = true,
                onBack = {},
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
                friends = SetupFriends(options = previewFriendOptions),
                startNewFriendName = "Kyaw",
            )
        }
        openKeyboard()
        assertAboveKeyboard("Add friend")
    }

    @Test
    fun useStaysAboveTheKeyboardOnTheCurrencyScreen() {
        setContent { PlanCurrencyScreen("THB", listOf("USD"), "New trip", onUse = {}, onBack = {}) }
        openKeyboard()
        assertAboveKeyboard("Use THB")
    }
}
