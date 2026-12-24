package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.DownloadUiState
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPartGroup
import com.arduia.expense.feature.reports.ui.ReportsFlowContent
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.download.DownloadCard
import com.arduia.expense.feature.reports.ui.download.DownloadDialog
import com.arduia.expense.feature.reports.ui.download.DownloadFolds
import com.arduia.expense.feature.reports.ui.download.DownloadHost
import com.arduia.expense.feature.reports.ui.download.DownloadRow
import com.arduia.expense.feature.reports.ui.download.DownloadSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BUILDER = "w360dp-h860dp"
private const val COMPACT = "w320dp-h640dp"

/** Every state of the report builder, as drawn in the design (REQ-REP-2 R15–R22, R25). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = BUILDER)
@Category(ScreenshotTests::class)
class ReportDownloadScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        state: DownloadUiState = ReportSample.download(),
        dark: Boolean = false,
        fontScale: Float = 1f,
        before: () -> Unit = {},
        folds: () -> DownloadFolds = ::DownloadFolds,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    ReportsFlowContent(ReportSample.state(), ReportsPageSetup(), false, {}, {})
                    DownloadHost(state, DownloadSetup(), {}, firstFolds = folds)
                }
            }
        }
        before()
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private val datesOpen = { DownloadFolds(cards = setOf(DownloadCard.Dates, DownloadCard.Currencies)) }
    private val groupsOpen = {
        DownloadFolds(groups = setOf(ReportPartGroup.Spending, ReportPartGroup.People, ReportPartGroup.PlansAndYear))
    }
    private val endOpen = { DownloadFolds(cards = DownloadCard.entries.takeLast(LAST_CARDS).toSet()) }
    private val askPassword = { DownloadFolds(dialog = DownloadDialog.Password) }
    private val moneyOpen = { DownloadFolds(groups = setOf(ReportPartGroup.Money)) }
    private val categoriesOpen = {
        DownloadFolds(cards = setOf(DownloadCard.Entries, DownloadCard.Privacy), row = DownloadRow.Categories)
    }
    private val protected = ReportSample.download(password = "secret")
    private val csv = ReportSample.download(ReportOptions(format = ReportFormat.Csv))
    private val nothing =
        ReportSample.download(ReportOptions(parts = emptySet()), ReportSample.April, ReportSample.withoutPeople)
    private val fourOfFive = ReportSample.download(ReportOptions(withoutCategories = setOf("entertainment")))

    /** The top edge of the dates card at the top of the sheet, as in the design. */
    private fun scrollTo(text: String) {
        rule.onNodeWithText(text).performScrollTo()
        rule.onAllNodes(hasScrollAction()).onFirst()
    }

    private fun typeDifferentPasswords() {
        rule.onNodeWithContentDescription("Password").performTextInput("12345678")
        rule.onNodeWithContentDescription("Type it again").performTextInput("123456")
        rule.waitForIdle()
    }

    @Test
    fun file() = capture()

    @Test
    fun file_dark() = capture(dark = true)

    @Test
    fun dates() = capture(before = { scrollTo("Show original amounts") }, folds = datesOpen)

    @Test
    fun dates_dark() = capture(dark = true, before = { scrollTo("Show original amounts") }, folds = datesOpen)

    @Test
    fun calendar() =
        capture(
            before = {
                rule.onNodeWithText("Custom").performScrollTo().performClick()
                rule.waitForIdle()
            },
            folds = datesOpen,
        )

    @Test
    fun groups() = capture(before = { scrollTo("Year so far") }, folds = groupsOpen)

    @Test
    fun groups_dark() = capture(dark = true, before = { scrollTo("Year so far") }, folds = groupsOpen)

    @Test
    fun end() = capture(before = { scrollTo("Hide names") }, folds = endOpen)

    @Test
    fun end_dark() = capture(dark = true, before = { scrollTo("Hide names") }, folds = endOpen)

    @Test
    fun language() = capture { DownloadFolds(row = DownloadRow.Language) }

    @Test
    fun language_dark() = capture(dark = true) { DownloadFolds(row = DownloadRow.Language) }

    @Test
    fun categories() = capture(fourOfFive, before = { scrollTo("Hide names") }, folds = categoriesOpen)

    @Test
    fun categories_dark() = capture(fourOfFive, dark = true, before = { scrollTo("Hide names") }, folds = categoriesOpen)

    @Test
    fun csv() = capture(csv) { DownloadFolds(cards = emptySet()) }

    @Test
    fun csv_dark() = capture(csv, dark = true) { DownloadFolds(cards = emptySet()) }

    @Test
    fun csv_groups() = capture(csv, folds = groupsOpen)

    @Test
    fun nothing() = capture(nothing, before = { scrollTo("Plans and year") }, folds = moneyOpen)

    @Test
    fun nothing_dark() =
        capture(nothing, dark = true, before = { scrollTo("Plans and year") }) {
            DownloadFolds(groups = setOf(ReportPartGroup.Money))
        }

    @Test
    fun name() = capture { DownloadFolds(dialog = DownloadDialog.Name) }

    @Test
    fun name_dark() = capture(dark = true) { DownloadFolds(dialog = DownloadDialog.Name) }

    @Test
    fun password() = capture(before = ::typeDifferentPasswords, folds = askPassword)

    @Test
    fun password_dark() = capture(dark = true, before = ::typeDifferentPasswords, folds = askPassword)

    @Test
    fun making() = frozen(dark = false)

    @Test
    fun making_dark() = frozen(dark = true)

    private fun frozen(dark: Boolean) {
        rule.mainClock.autoAdvance = false
        val state = protected.copy(making = DownloadTarget.Save)
        capture(state, dark = dark, before = { rule.mainClock.advanceTimeBy(SETTLED) })
    }

    @Test
    fun failed() = capture(protected.copy(failed = DownloadTarget.Save))

    @Test
    fun failed_dark() = capture(protected.copy(failed = DownloadTarget.Save), dark = true)

    @Test
    @Config(qualifiers = COMPACT)
    fun file_compact() = capture()

    @Test
    fun file_font130() = capture(fontScale = 1.3f)

    @Test
    fun file_font200() = capture(fontScale = 2f)

    @Test
    @Config(qualifiers = COMPACT)
    fun groups_compact() = capture(before = { scrollTo("Year so far") }, folds = groupsOpen)

    @Test
    fun groups_font130() = capture(fontScale = 1.3f, before = { scrollTo("Year so far") }, folds = groupsOpen)

    @Test
    fun dates_font200() = capture(fontScale = 2f, before = { scrollTo("Show original amounts") }, folds = datesOpen)

    @Test
    @Config(qualifiers = COMPACT)
    fun password_compact() = capture(before = ::typeDifferentPasswords, folds = askPassword)

    @Test
    fun password_font130() = capture(fontScale = 1.3f, before = ::typeDifferentPasswords, folds = askPassword)

    private companion object {
        const val LAST_CARDS = 3
        const val SETTLED = 1_000L
    }
}
