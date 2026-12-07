package com.arduia.expense.ui.a11y

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-UI-2 R2 / C2 (spec 17 annotation 5): a switch row is one control — tap anywhere, one switch. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class SwitchRowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun c2_tappingTheRowLabel_togglesTheSwitch_andReadsAsOneSwitch() {
        var on by mutableStateOf(false)
        rule.setContent {
            ProExpenseTheme {
                Row(Modifier.fillMaxWidth().proSwitchRow(checked = on, onCheckedChange = { on = it })) {
                    Text("Record as transaction")
                    ProSwitch(checked = on)
                }
            }
        }

        val row = rule.onNodeWithText("Record as transaction", useUnmergedTree = false)
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
        row.performClick()

        assertTrue(on)
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        val toggleables =
            rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)).fetchSemanticsNodes()
        assertTrue("one switch target, found ${toggleables.size}", toggleables.size == 1)
    }

    @Test
    fun c2_aDisabledRow_doesNotToggle() {
        var on by mutableStateOf(false)
        rule.setContent {
            ProExpenseTheme {
                Row(Modifier.proSwitchRow(checked = on, onCheckedChange = { on = it }, enabled = false)) {
                    Text("Biometric")
                    ProSwitch(checked = on, enabled = false)
                }
            }
        }

        rule.onNodeWithText("Biometric").performClick()

        assertTrue(!on)
    }
}
