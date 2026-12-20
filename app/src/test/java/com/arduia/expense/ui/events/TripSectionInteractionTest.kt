package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.trips.TripSection
import com.arduia.expense.feature.plan.ui.trips.previewTripUi
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-2 T5, T10 — "Budget this trip" opens the budget sheet; a closed trip offers no budget change.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class TripSectionInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun budgetActionOpensTheBudgetSheet() {
        var taps = 0
        rule.setContent { ProExpenseTheme { TripSection(previewTripUi, readOnly = false, onBudget = { taps++ }) } }
        rule.onNodeWithText("Budget this trip").performClick()
        assertEquals(1, taps)
    }

    @Test
    fun closedTripHasNoBudgetAction() {
        rule.setContent { ProExpenseTheme { TripSection(previewTripUi, readOnly = true, onBudget = {}) } }
        rule.onNodeWithText("Budget this trip").assertDoesNotExist()
    }
}
