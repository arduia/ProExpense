package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.testing.ComposeUiTests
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

// REQ-PLN-1 — template picker on Event create (not offered for Trips).
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class EventTemplatePickerTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        form: EventCreateFormState,
        onTemplate: (String?) -> Unit,
    ) = rule.setContent {
        ProExpenseTheme {
            PlanSetupScreen(
                form = form,
                dirty = false,
                onBack = {},
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
                onTemplateChange = onTemplate,
            )
        }
    }

    @Test
    fun pickingAndUnpickingATemplateReportsIt() {
        var got: String? = "none"
        show(EventCreateFormState(canChooseType = true)) { got = it }
        rule.onNodeWithText("Wedding").performClick()
        assertEquals("WEDDING", got)
    }

    @Test
    fun tappingThePickedTemplateClearsIt() {
        var got: String? = "none"
        show(EventCreateFormState(canChooseType = true, template = "PARTY")) { got = it }
        rule.onNodeWithText("Party").performClick()
        assertEquals(null, got)
    }

    @Test
    fun tripsOfferNoTemplates() {
        show(EventCreateFormState(canChooseType = true, isTrip = true)) {}
        rule.onAllNodesWithText("Wedding").assertCountEquals(0)
    }
}
