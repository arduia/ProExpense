package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.PeopleUiState
import com.arduia.expense.feature.loan.ui.people.PersonDetailScreen
import com.arduia.expense.feature.loan.ui.people.SettleUpSheet
import com.arduia.expense.feature.loan.ui.people.previewPeopleEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleLateLoan
import com.arduia.expense.feature.loan.ui.people.previewPeopleList
import com.arduia.expense.feature.loan.ui.people.previewPeopleSearchEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleSettled
import com.arduia.expense.feature.loan.ui.people.previewPersonDetail
import com.arduia.expense.feature.loan.ui.people.previewPersonDetailYouOwe
import com.arduia.expense.feature.loan.ui.people.previewSettleFull
import com.arduia.expense.feature.loan.ui.people.previewSettlePart
import com.arduia.expense.feature.loan.ui.people.previewSettleTooMuch
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-1 phase C — People list, person detail and settle up (spec 18). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class PeopleScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun People(state: PeopleUiState) =
        PeopleScreen(
            state = state,
            onTabChange = {},
            onQueryChange = {},
            onPersonClick = {},
            onSplitBill = {},
            onRecordLoan = {},
            onReviewPair = {},
            onBack = {},
        )

    @Test
    fun people_list() = capture { People(previewPeopleList) }

    @Test
    fun people_list_dark() = capture(darkTheme = true) { People(previewPeopleList) }

    @Test
    fun people_list_font130() = capture(fontScale = 1.3f) { People(previewPeopleList) }

    @Test
    fun people_list_font200() = capture(fontScale = 2f) { People(previewPeopleList) }

    @Test
    fun people_late_loan() = capture { People(previewPeopleLateLoan) }

    @Test
    fun people_late_loan_dark() = capture(darkTheme = true) { People(previewPeopleLateLoan) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun people_late_loan_compact() = capture { People(previewPeopleLateLoan) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun people_late_loan_compact_font130() = capture(fontScale = 1.3f) { People(previewPeopleLateLoan) }

    @Test
    fun people_late_loan_font200() = capture(fontScale = 2f) { People(previewPeopleLateLoan) }

    @Test
    fun people_empty() = capture { People(previewPeopleEmpty) }

    @Test
    fun people_settledTab() = capture { People(previewPeopleSettled) }

    @Test
    fun people_searchEmpty() = capture { People(previewPeopleSearchEmpty) }

    @Test
    fun personDetail_owesYou() {
        capture { PersonDetailScreen(previewPersonDetail, onSettleUp = {}, onBack = {}, onEdit = {}, onInfo = {}) }
    }

    @Test
    fun personDetail_youOwe() {
        capture {
            PersonDetailScreen(previewPersonDetailYouOwe, onSettleUp = {}, onBack = {}, onEdit = {}, onInfo = {})
        }
    }

    @Test
    fun personDetail_font200() =
        capture(fontScale = 2f) {
            PersonDetailScreen(previewPersonDetail, onSettleUp = {}, onBack = {}, onEdit = {}, onInfo = {})
        }

    @Test
    fun settle_full() = capture { SettleUpSheet(true, previewSettleFull, {}, {}, {}) }

    @Test
    fun settle_part() = capture { SettleUpSheet(true, previewSettlePart, {}, {}, {}) }

    @Test
    fun settle_tooMuch() = capture { SettleUpSheet(true, previewSettleTooMuch, {}, {}, {}) }
}
