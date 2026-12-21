package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.trips.CategoryPlanFieldUi
import com.arduia.expense.feature.plan.ui.trips.PlannedRowUi
import com.arduia.expense.feature.plan.ui.trips.TRIP_CATEGORY_CHOICES_TAG
import com.arduia.expense.feature.plan.ui.trips.TripBudgetSheetContent
import com.arduia.expense.feature.plan.ui.trips.TripSection
import com.arduia.expense.feature.plan.ui.trips.TripUi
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

// REQ-PLN-2 T5/T8, C17 — planned categories added one by one in the budget sheet and planned vs spent on the trip.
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

    private val fields = listOf(CategoryPlanFieldUi("food", "Food", "300"), CategoryPlanFieldUi("fun", "Fun", ""))

    @Test
    fun budgetSheetShowsOnlyPlannedCategoriesAndAddsOthersOneByOne() {
        val changes = mutableListOf<Pair<String, String>>()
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
                    onCategoryChange = { id, raw -> changes += id to raw },
                )
            }
        }
        rule.onNodeWithText("Food").assertIsDisplayed()
        rule.onNodeWithText("Fun").assertDoesNotExist()
        rule.onNodeWithText("Save budget").assertIsDisplayed()
        rule.onNodeWithText("Remove budget").assertIsDisplayed()

        rule.onNodeWithText("Plan a category").performClick()
        rule.onNodeWithTag(TRIP_CATEGORY_CHOICES_TAG).assertIsDisplayed()
        rule.onNodeWithText("Fun").performClick()
        rule.onNodeWithTag(TRIP_CATEGORY_CHOICES_TAG).assertDoesNotExist()
        rule.onNodeWithText("Fun").assertIsDisplayed()

        rule.onNodeWithContentDescription("Remove Food").performClick()
        rule.onNodeWithText("Food").assertDoesNotExist()
        assertEquals(listOf("food" to ""), changes)
    }

    @Test
    fun budgetSheetWithoutBudgetHasNoRemoveAction() {
        rule.setContent {
            ProExpenseTheme {
                TripBudgetSheetContent(
                    budgetRaw = "",
                    preview = null,
                    hasBudget = false,
                    onBudgetChange = {},
                    onSave = {},
                    onRemove = {},
                    categories = fields,
                )
            }
        }
        rule.onNodeWithText("Save budget").assertIsDisplayed()
        rule.onNodeWithText("Remove budget").assertDoesNotExist()
        rule.onNodeWithText("Plan a category").assertIsDisplayed()
    }
}
