package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.TransactionRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-7 C1–C6, C16: Home's shortcuts and list entries with their two-shade icons (spec 39). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ServiceIconsScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        dark: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ProExpenseTheme(darkTheme = dark) {
                    val dimens = ProExpenseTheme.dimensions
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(ProExpenseTheme.colors.paper)
                                .padding(dimens.space20),
                        verticalArrangement = Arrangement.spacedBy(dimens.space24),
                    ) { content() }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    private val other =
        listOf(HomeShortcut.RecordLoan, HomeShortcut.Categories, HomeShortcut.SearchJournal, HomeShortcut.Reports)

    @Composable
    private fun Shortcuts() {
        HomeQuickAccess(HomeLayout.standardShortcuts, showLoanDot = true, actions = object : HomePageActions {})
        HomeQuickAccess(other, showLoanDot = false, actions = object : HomePageActions {})
    }

    @Composable
    private fun Entries() {
        ProCard(padding = ProExpenseTheme.dimensions.space8) {
            Column {
                TransactionRow("other", "Dinner at Nobu", "Shared split · 7:30 PM", "$60", rowKind = ProRowKind.SPLIT)
                TransactionRow("other", "Lent to John", "Loan · 2:10 PM", "$50", rowKind = ProRowKind.LOAN_LENT)
                TransactionRow("other", "Borrowed from Maya", "Loan · 9:05 AM", "$20", rowKind = ProRowKind.LOAN_OWED)
            }
        }
    }

    @Test
    fun shortcuts() = capture { Shortcuts() }

    @Test
    fun shortcuts_dark() = capture(dark = true) { Shortcuts() }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun shortcuts_compact() = capture { Shortcuts() }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun shortcuts_expanded() = capture { Shortcuts() }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun shortcuts_landscape() = capture { Shortcuts() }

    @Test
    fun shortcuts_font130() = capture(fontScale = 1.3f) { Shortcuts() }

    @Test
    fun shortcuts_font200() = capture(fontScale = 2f) { Shortcuts() }

    @Test
    fun shortcuts_font200_dark() = capture(fontScale = 2f, dark = true) { Shortcuts() }

    @Test
    fun shortcuts_rtl() = capture(direction = LayoutDirection.Rtl) { Shortcuts() }

    @Test
    @Config(qualifiers = "+th")
    fun shortcuts_thai() = capture { Shortcuts() }

    @Test
    @Config(qualifiers = "+my")
    fun shortcuts_burmese() = capture { Shortcuts() }

    @Test
    fun entries() = capture { Entries() }

    @Test
    fun entries_dark() = capture(dark = true) { Entries() }
}
