package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.TaxPercent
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

internal val sampleTaxCategories =
    TaxCategories(
        default =
            listOf(
                "food" to "Food",
                "transport" to "Transport",
                "shopping" to "Shopping",
                "bills" to "Bills",
                "health" to "Health",
                "entertainment" to "Entertainment",
            ),
        custom = listOf("coffee" to "Coffee runs", "pets" to "Pet care"),
    )

/** REQ-LOG-2 R3, R4: the Tax on expenses page in every state. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class TaxScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val on = TaxSettings(enabled = true, usualPercent = TaxPercent(800))

    private fun capture(
        settings: TaxSettings?,
        dark: Boolean = false,
        steps: ComposeTestRule.() -> Unit = {},
    ) {
        rule.setContent {
            ProExpenseTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                    MoreTaxScreen(settings, sampleTaxCategories, CurrencyCode("USD"), { false }, onBack = {})
                }
            }
        }
        rule.steps()
        rule.waitForIdle()
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private val switch: ComposeTestRule.() -> Unit = {
        onAllNodes(isToggleable()).onFirst().performClick()
        waitForIdle()
    }
    private val cancelFirstPercent: ComposeTestRule.() -> Unit = {
        switch()
        onNodeWithText("Cancel").performClick()
    }
    private val turnOn: ComposeTestRule.() -> Unit = {
        switch()
        onNodeWithText("8").performClick()
        onNodeWithText("Done").performClick()
    }
    private val tapLastCategory: ComposeTestRule.() -> Unit = {
        turnOn()
        onNodeWithText("Shopping").performClick()
    }
    private val typeTooMuch: ComposeTestRule.() -> Unit = {
        onNodeWithText("8%").performClick()
        listOf("1", "0", "8").forEach { onNodeWithText(it).performClick() }
    }
    private val failToSave: ComposeTestRule.() -> Unit = {
        turnOn()
        onNodeWithText("Save").performClick()
    }

    @Test
    fun tax_reading() = capture(null)

    @Test
    fun tax_reading_dark() = capture(null, dark = true)

    @Test
    fun tax_off() = capture(TaxSettings())

    @Test
    fun tax_off_dark() = capture(TaxSettings(), dark = true)

    @Test
    fun tax_first_percent() = capture(TaxSettings(), steps = switch)

    @Test
    fun tax_first_percent_dark() = capture(TaxSettings(), dark = true, steps = switch)

    @Test
    fun tax_percent_missing() = capture(TaxSettings(), steps = cancelFirstPercent)

    @Test
    fun tax_percent_missing_dark() = capture(TaxSettings(), dark = true, steps = cancelFirstPercent)

    @Test
    fun tax_on() = capture(TaxSettings(), steps = turnOn)

    @Test
    fun tax_on_dark() = capture(TaxSettings(), dark = true, steps = turnOn)

    @Test
    fun tax_last_category() = capture(TaxSettings(), steps = tapLastCategory)

    @Test
    fun tax_last_category_dark() = capture(TaxSettings(), dark = true, steps = tapLastCategory)

    @Test
    fun tax_percent_over() = capture(on, steps = typeTooMuch)

    @Test
    fun tax_percent_over_dark() = capture(on, dark = true, steps = typeTooMuch)

    @Test
    fun tax_turned_off() = capture(on, steps = switch)

    @Test
    fun tax_turned_off_dark() = capture(on, dark = true, steps = switch)

    @Test
    fun tax_save_failed() = capture(TaxSettings(), steps = failToSave)

    @Test
    fun tax_save_failed_dark() = capture(TaxSettings(), dark = true, steps = failToSave)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun tax_on_compact_font200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(on)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun tax_on_compact_font130() {
        RuntimeEnvironment.setFontScale(1.3f)
        capture(on.copy(usualPercent = TaxPercent(1_275)))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun tax_percent_compact_font200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(TaxSettings(), steps = switch)
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun tax_on_landscape() = capture(on)

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun tax_percent_landscape() = capture(TaxSettings(), steps = switch)
}
