package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FAKE_KEYBOARD_DP
import com.arduia.expense.testing.drawBehindSystemBars
import com.arduia.expense.testing.openFakeKeyboard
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

// REQ-UI-4 R11 (C8, C9): the full-screen date pickers keep their button above a keyboard and own system back.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class PickerScreenKeyboardAndBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(false)
    private var formBacks = 0

    private fun check(
        button: String,
        picker: @Composable () -> Unit,
    ) {
        rule.runOnUiThread { rule.activity.drawBehindSystemBars() }
        rule.setContent {
            ProExpenseTheme {
                picker()
                BackHandler { formBacks++ }
            }
        }
        visible = true
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.openFakeKeyboard() }
        rule.waitForIdle()
        val bottom = rule.onNodeWithText(button, substring = true).getBoundsInRoot().bottom
        val limit = (ProArtboard.PIXEL_9_PRO_HEIGHT_DP - FAKE_KEYBOARD_DP).dp
        assertTrue("Button ends at $bottom, keyboard starts at $limit", bottom <= limit)

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertTrue(!visible)
        assertEquals(0, formBacks)
    }

    @Test
    fun dueDatePicker() =
        check("Use ") {
            DatePickerScreen(
                visible = visible,
                title = "Due date",
                initialEpochMillis = MAY_25_2024,
                allowClear = true,
                onApply = {},
                onClear = {},
                onDismiss = { visible = false },
            )
        }

    @Test
    fun dateAndTimePicker() =
        check("Apply") {
            DateTimePickerScreen(
                visible = visible,
                initialEpochMillis = MAY_25_2024,
                onConfirm = {},
                onDismiss = { visible = false },
            )
        }

    private companion object {
        const val MAY_25_2024 = 1_716_600_000_000L
    }
}
