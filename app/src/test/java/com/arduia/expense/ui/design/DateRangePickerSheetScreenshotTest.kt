package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.testing.drawBehindSystemBars
import com.arduia.expense.testing.openFakeKeyboard
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-4: every designed state, light and dark, plus the stress sizes, font scales and languages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ScreenshotTests::class)
class DateRangePickerSheetScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val acrossMonths = DateSpan(LocalDate(2024, 6, 28), LocalDate(2024, 7, 3))
    private val june = DateSpan(LocalDate(2024, 6, 12), LocalDate(2024, 6, 18))
    private val lastWeek = DateSpan(LocalDate(2024, 5, 19), LocalDate(2024, 5, 25))
    private val acrossYears = DateSpan(LocalDate(2023, 12, 28), LocalDate(2025, 1, 3))

    private fun capture(
        initial: DateSpan?,
        kind: DateRangeKind,
        title: String,
        dark: Boolean = false,
        act: () -> Unit,
    ) {
        composeTestRule.runOnUiThread { composeTestRule.activity.drawBehindSystemBars() }
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                    DateRangePickerSheet(
                        visible = true,
                        title = title,
                        initial = initial,
                        kind = kind,
                        onUse = {},
                        onClear = {},
                        onDismiss = {},
                        today = LocalDate(2024, 5, 25),
                        calendarStart = CalendarStart(firstDayOfWeek = 7),
                    )
                }
            }
        }
        act()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    private fun pickDay(
        description: String,
        months: Int = 0,
    ) {
        repeat(months) {
            composeTestRule.onNodeWithContentDescription("Next month").performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithContentDescription(description).performClick()
    }

    @Test
    fun range_opened_light() = capture(null, DateRangeKind.Plan, "Trip dates", dark = false) {}

    @Test
    fun range_opened_dark() = capture(null, DateRangeKind.Plan, "Trip dates", dark = true) {}

    @Test
    fun range_start_light() =
        capture(null, DateRangeKind.Plan, "Trip dates", dark = false) {
            pickDay("Wednesday, June 12, 2024", months = 1)
        }

    @Test
    fun range_start_dark() =
        capture(null, DateRangeKind.Plan, "Trip dates", dark = true) {
            pickDay("Wednesday, June 12, 2024", months = 1)
        }

    @Test
    fun range_both_light() =
        capture(null, DateRangeKind.Plan, "Trip dates", dark = false) {
            pickDay("Wednesday, June 12, 2024", months = 1)
            pickDay("Tuesday, June 18, 2024")
        }

    @Test
    fun range_both_dark() =
        capture(null, DateRangeKind.Plan, "Trip dates", dark = true) {
            pickDay("Wednesday, June 12, 2024", months = 1)
            pickDay("Tuesday, June 18, 2024")
        }

    @Test
    fun range_months_light() =
        capture(acrossMonths, DateRangeKind.Plan, "Trip dates", dark = false) {
            composeTestRule.onNodeWithTag(DATE_RANGE_END_TAG).performClick()
        }

    @Test
    fun range_months_dark() =
        capture(acrossMonths, DateRangeKind.Plan, "Trip dates", dark = true) {
            composeTestRule.onNodeWithTag(DATE_RANGE_END_TAG).performClick()
        }

    @Test
    fun range_keyboard_light() =
        capture(june, DateRangeKind.Plan, "Trip dates", dark = false) {
            composeTestRule.runOnUiThread { composeTestRule.activity.openFakeKeyboard() }
        }

    @Test
    fun range_keyboard_dark() =
        capture(june, DateRangeKind.Plan, "Trip dates", dark = true) {
            composeTestRule.runOnUiThread { composeTestRule.activity.openFakeKeyboard() }
        }

    @Test
    fun range_journal_light() = capture(lastWeek, DateRangeKind.History, "Filter by date", dark = false) {}

    @Test
    fun range_journal_dark() = capture(lastWeek, DateRangeKind.History, "Filter by date", dark = true) {}

    @Test
    fun range_today_not_chosen() =
        capture(null, DateRangeKind.Plan, "Trip dates") {
            pickDay("Sunday, May 12, 2024")
        }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun range_stress_compact() = capture(acrossYears, DateRangeKind.Plan, "Trip dates") {}

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun range_stress_landscape() = capture(june, DateRangeKind.Plan, "Trip dates") {}

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun range_stress_landscape_scrolled() =
        capture(june, DateRangeKind.Plan, "Trip dates") {
            composeTestRule.onNodeWithText("June 2024").performTouchInput { swipeUp(startY = 0f, endY = -200f) }
        }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun range_stress_expanded() = capture(june, DateRangeKind.Plan, "Trip dates") {}

    @Test
    @Config(qualifiers = "w360dp-h800dp", fontScale = 1.3f)
    fun range_stress_font130() = capture(acrossYears, DateRangeKind.Plan, "Trip dates") {}

    @Test
    @Config(qualifiers = "w360dp-h800dp", fontScale = 2.0f)
    fun range_stress_font200() = capture(acrossYears, DateRangeKind.Plan, "Trip dates") {}

    @Test
    @Config(qualifiers = "th-w360dp-h800dp")
    fun range_stress_thai() = capture(june, DateRangeKind.Plan, "Trip dates") {}

    @Test
    @Config(qualifiers = "my-w360dp-h800dp")
    fun range_stress_burmese() = capture(june, DateRangeKind.Plan, "Trip dates") {}

    @Test
    @Config(qualifiers = "ar-ldrtl-w427dp-h952dp")
    fun range_stress_rtl() = capture(june, DateRangeKind.Plan, "Trip dates") {}
}
