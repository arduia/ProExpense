package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.EventCreateSheetContent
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

// REQ-PLN-2 T1 — a trip is created in a currency chosen on the create sheet; events have no such choice.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class TripCurrencyPickerTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        form: EventCreateFormState,
        onCurrency: (String) -> Unit = {},
    ) = rule.setContent {
        ProExpenseTheme {
            EventCreateSheetContent(
                form = form,
                onNameChange = {},
                onBudgetChange = {},
                onPickStart = {},
                onPickEnd = {},
                onSave = {},
                onCurrencyChange = onCurrency,
            )
        }
    }

    private val trip = EventCreateFormState(name = "Chiang Mai", isTrip = true, currencyChoices = listOf("USD", "THB"))

    @Test
    fun pickingACurrencyReportsIt() {
        var picked: String? = null
        show(trip) { picked = it }

        rule.onNodeWithText("THB").performClick()

        assertEquals("THB", picked)
    }

    @Test
    fun theBudgetFieldShowsTheChosenCurrency() {
        show(trip.copy(currencyCode = "THB", budgetRaw = "2000"))

        rule.onAllNodesWithText("THB").assertCountEquals(2)
    }

    @Test
    fun eventsAndSingleChoiceFormsOfferNoCurrencyRow() {
        show(EventCreateFormState(name = "Wedding", currencyChoices = listOf("USD", "THB")))

        rule.onAllNodesWithText("THB").assertCountEquals(0)
    }
}
