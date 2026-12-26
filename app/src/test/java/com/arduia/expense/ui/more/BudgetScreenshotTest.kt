package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.LocalCalendarStart
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-UI-6 R8–R10: the monthly budget in every state of its two steps.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class BudgetScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val savedBudget = BudgetOnScreen.Known(Money(Amount(250_000L), CurrencyCode("USD")))

    private fun captureBudget(
        budget: BudgetOnScreen = savedBudget,
        darkTheme: Boolean = false,
        calendarStart: CalendarStart = CalendarStart(firstDayOfWeek = 1),
        fontScale: Float = 1f,
        steps: ComposeTestRule.() -> Unit = {},
    ) {
        composeTestRule.setContent {
            var shown by remember { mutableStateOf(budget) }
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalCalendarStart provides calendarStart, LocalDensity provides density) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                        MoreBudgetScreen(
                            budget = shown,
                            homeCurrency = CurrencyCode("USD"),
                            onSave = { money ->
                                shown = BudgetOnScreen.Known(money)
                                true
                            },
                            onBack = {},
                            month = BudgetMonth(LocalDate(2026, 5, 21)),
                        )
                    }
                }
            }
        }
        composeTestRule.steps()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    // REQ-MORE-4 R12: the budget says its own day, and opens the setting.
    private val from15 = CalendarStart(firstDayOfWeek = 1, monthDay = 15)

    @Test fun month_day15() = captureBudget(calendarStart = from15)

    @Test fun month_day15_dark() = captureBudget(calendarStart = from15, darkTheme = true)

    @Test fun month_day15_font200() = captureBudget(calendarStart = from15, fontScale = 2f)

    private val edit: ComposeTestRule.() -> Unit = { onNodeWithText("Edit budget").performClick() }
    private val editToZero: ComposeTestRule.() -> Unit = {
        edit()
        repeat(4) { onNodeWithContentDescription("Backspace", ignoreCase = true).performClick() }
    }
    private val typeAnother: ComposeTestRule.() -> Unit = {
        edit()
        repeat(3) { onNodeWithContentDescription("Backspace", ignoreCase = true).performClick() }
        listOf("7", "5", "0").forEach { onNodeWithText(it).performClick() }
    }
    private val switchOff: ComposeTestRule.() -> Unit = { onNode(isToggleable()).performClick() }

    @Test
    fun budget_view() = captureBudget()

    @Test
    fun budget_view_dark() = captureBudget(darkTheme = true)

    @Test
    fun budget_edit() = captureBudget(steps = typeAnother)

    @Test
    fun budget_edit_dark() = captureBudget(darkTheme = true, steps = typeAnother)

    @Test
    fun budget_edit_zero() = captureBudget(steps = editToZero)

    @Test
    fun budget_edit_zero_dark() = captureBudget(darkTheme = true, steps = editToZero)

    @Test
    fun budget_first() = captureBudget(BudgetOnScreen.Known(null))

    @Test
    fun budget_first_dark() = captureBudget(BudgetOnScreen.Known(null), darkTheme = true)

    @Test
    fun budget_off() = captureBudget(steps = switchOff)

    @Test
    fun budget_off_dark() = captureBudget(darkTheme = true, steps = switchOff)

    @Test
    fun budget_reading() = captureBudget(BudgetOnScreen.Reading)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun budget_edit_compact_font200() {
        RuntimeEnvironment.setFontScale(2f)
        captureBudget(steps = edit)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun budget_view_longest_font200() {
        RuntimeEnvironment.setFontScale(2f)
        captureBudget(BudgetOnScreen.Known(Money(Amount(Amount.MAX_VALUE_IN_CENTS), CurrencyCode("USD"))))
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun budget_edit_landscape() = captureBudget(steps = edit)
}
