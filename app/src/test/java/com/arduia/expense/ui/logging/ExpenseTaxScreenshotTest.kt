package com.arduia.expense.ui.logging

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.ui.QuickLogFlow
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-LOG-2 R7–R11: the tax on the amount step, on Details and in its sheet, in every state. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ExpenseTaxScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        state: ExpenseEntryState,
        dark: Boolean = false,
        settings: TaxSettings? = taxOn,
        steps: ComposeTestRule.() -> Unit = {},
    ) {
        rule.setContent {
            ProExpenseTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                    QuickLogFlow(
                        onDismiss = {},
                        startState = state,
                        defaultCategories = taxDefaultCategories,
                        customCategories = taxCustomCategories,
                        taxSettings = settings,
                    )
                }
            }
        }
        rule.steps()
        rule.waitForIdle()
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private fun ComposeTestRule.tap(vararg texts: String) =
        texts.forEach {
            onNodeWithText(it).performClick()
            waitForIdle()
        }

    private val details: ComposeTestRule.() -> Unit = { tap("Next >") }

    private fun sheet(
        row: String,
        vararg taps: String,
    ): ComposeTestRule.() -> Unit =
        {
            details()
            onNodeWithText(row).performScrollTo()
            tap(row)
            // "Amount" is also the title of the step underneath.
            taps.forEach { onAllNodesWithText(it).onLast().performClick() }
        }

    private val keptInFood = shoppingEntry(tax = eightPercentTax, category = "food")
    private val included = shoppingEntry(tax = eightPercentTax)
    private val openIncluded = sheet("$4 tax included")
    private val typeExact = sheet("Add tax", "Amount", "3", ".", "7", "5")

    private val yenEntry =
        shoppingEntry(amount = "1500", currency = "JPY", tax = IncludedTax(Amount(13_600L), TaxPercent(1_000)))

    @Test
    fun amount_no_tax() = capture(shoppingEntry(category = "food"))

    @Test
    fun amount_no_tax_dark() = capture(shoppingEntry(category = "food"), dark = true)

    @Test
    fun amount_waiting() = capture(shoppingEntry(amount = ""))

    @Test
    fun amount_waiting_dark() = capture(shoppingEntry(amount = ""), dark = true)

    @Test
    fun amount_offered() = capture(shoppingEntry())

    @Test
    fun amount_offered_dark() = capture(shoppingEntry(), dark = true)

    @Test
    fun amount_chosen() = capture(shoppingEntry(tax = eightPercentTax))

    @Test
    fun amount_chosen_dark() = capture(shoppingEntry(tax = eightPercentTax), dark = true)

    @Test
    fun amount_exact() = capture(shoppingEntry(tax = exactTax))

    @Test
    fun amount_exact_dark() = capture(shoppingEntry(tax = exactTax), dark = true)

    @Test
    fun amount_over() = capture(shoppingEntry(amount = "3", tax = exactTax))

    @Test
    fun amount_over_dark() = capture(shoppingEntry(amount = "3", tax = exactTax), dark = true)

    @Test
    fun amount_too_small() = capture(shoppingEntry(amount = "0.05"))

    @Test
    fun amount_too_small_dark() = capture(shoppingEntry(amount = "0.05"), dark = true)

    @Test
    fun amount_kept_other_category() = capture(keptInFood)

    @Test
    fun amount_kept_other_category_dark() = capture(keptInFood, dark = true)

    @Test
    fun amount_no_decimals() = capture(yenEntry)

    @Test
    fun amount_no_decimals_dark() = capture(yenEntry, dark = true)

    @Test
    fun details_no_tax() = capture(shoppingEntry(category = "food"), steps = details)

    @Test
    fun details_no_tax_dark() = capture(shoppingEntry(category = "food"), dark = true, steps = details)

    @Test
    fun details_add() = capture(shoppingEntry(), steps = details)

    @Test
    fun details_add_dark() = capture(shoppingEntry(), dark = true, steps = details)

    @Test
    fun details_percent() = capture(shoppingEntry(tax = eightPercentTax), steps = details)

    @Test
    fun details_percent_dark() = capture(shoppingEntry(tax = eightPercentTax), dark = true, steps = details)

    @Test
    fun details_exact() = capture(shoppingEntry(tax = exactTax), steps = details)

    @Test
    fun details_exact_dark() = capture(shoppingEntry(tax = exactTax), dark = true, steps = details)

    @Test
    fun details_kept_other_category() = capture(keptInFood, steps = details)

    @Test
    fun details_kept_other_category_dark() = capture(keptInFood, dark = true, steps = details)

    @Test
    fun details_over() = capture(shoppingEntry(amount = "3", tax = exactTax), steps = details)

    @Test
    fun details_over_dark() = capture(shoppingEntry(amount = "3", tax = exactTax), dark = true, steps = details)

    @Test
    fun sheet_usual_percent() = capture(shoppingEntry(), steps = sheet("Add tax"))

    @Test
    fun sheet_usual_percent_dark() = capture(shoppingEntry(), dark = true, steps = sheet("Add tax"))

    @Test
    fun sheet_new_percent() = capture(shoppingEntry(), steps = sheet("Add tax", "5"))

    @Test
    fun sheet_new_percent_dark() = capture(shoppingEntry(), dark = true, steps = sheet("Add tax", "5"))

    @Test
    fun sheet_exact() = capture(shoppingEntry(), steps = sheet("Add tax", "Amount", "3", ".", "7", "5"))

    @Test
    fun sheet_exact_dark() = capture(shoppingEntry(), dark = true, steps = typeExact)

    @Test
    fun sheet_empty() = capture(shoppingEntry(), steps = sheet("Add tax", "Amount"))

    @Test
    fun sheet_empty_dark() = capture(shoppingEntry(), dark = true, steps = sheet("Add tax", "Amount"))

    @Test
    fun sheet_over() = capture(shoppingEntry(), steps = sheet("Add tax", "Amount", "6", "0"))

    @Test
    fun sheet_over_dark() = capture(shoppingEntry(), dark = true, steps = sheet("Add tax", "Amount", "6", "0"))

    @Test
    fun sheet_existing() = capture(shoppingEntry(tax = eightPercentTax), steps = sheet("$4 tax included"))

    @Test
    fun sheet_existing_dark() = capture(included, dark = true, steps = openIncluded)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun amount_longest_compact_font200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(shoppingEntry(amount = "999999999.99", tax = eightPercentTax))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun amount_offered_compact_font130() {
        RuntimeEnvironment.setFontScale(1.3f)
        capture(shoppingEntry())
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun details_longest_compact_font200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(shoppingEntry(amount = "999999999.99", tax = eightPercentTax), steps = details)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun sheet_longest_compact_font200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(shoppingEntry(amount = "999999999.99"), steps = sheet("Add tax", "5"))
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun amount_landscape() = capture(shoppingEntry(tax = eightPercentTax))

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun sheet_landscape() =
        capture(shoppingEntry()) {
            onNodeWithText("Next >").performScrollTo()
            sheet("Add tax")()
        }
}
