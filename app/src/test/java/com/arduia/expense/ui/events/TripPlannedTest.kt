package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.arduia.expense.feature.plan.ui.trips.CategoryPlanFieldUi
import com.arduia.expense.feature.plan.ui.trips.PlannedRowUi
import com.arduia.expense.feature.plan.ui.trips.TripBudgetSheetContent
import com.arduia.expense.feature.plan.ui.trips.TripSection
import com.arduia.expense.feature.plan.ui.trips.TripUi
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-2 T5/T8 — planned categories in the budget sheet and planned vs spent on the trip.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class TripPlannedTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun plannedRowsAndNotPlannedLineShow() {
        rule.setContent {
            ProExpenseTheme {
                TripSection(
                    TripUi(
                        headline = "Spent $400",
                        hasBudget = true,
                        planned = listOf(PlannedRowUi("Food", "$300", "$320", over = true, fraction = 1f)),
                        notPlannedLabel = "$80",
                    ),
                    readOnly = false,
                    onBudget = {},
                )
            }
        }
        rule.onNodeWithText("PLANNED VS SPENT").assertIsDisplayed()
        rule.onNodeWithText("Food").assertIsDisplayed()
        rule.onNodeWithText("Not planned: $80").assertIsDisplayed()
    }

    private val fields = listOf(CategoryPlanFieldUi("food", "Food", ""), CategoryPlanFieldUi("fun", "Fun", "50"))

    @Test
    fun budgetSheetListsEveryCategoryField() {
        rule.setContent {
            ProExpenseTheme {
                TripBudgetSheetContent(
                    budgetRaw = "1000",
                    preview = null,
                    hasBudget = true,
                    onBudgetChange = {},
                    onSave = {},
                    onRemove = {},
                    categories = fields,
                )
            }
        }
        rule.onNodeWithText("Food").assertIsDisplayed()
        rule.onNodeWithText("Fun").assertIsDisplayed()
    }
}
