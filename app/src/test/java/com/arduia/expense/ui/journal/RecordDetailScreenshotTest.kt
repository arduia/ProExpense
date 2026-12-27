package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.feature.history.entry.HistoryFeatureUi
import com.arduia.expense.feature.history.ui.JournalFlow
import com.arduia.expense.feature.history.ui.JournalFlowActions
import com.arduia.expense.feature.history.ui.JournalFlowUi
import com.arduia.expense.feature.history.ui.JournalListUi
import com.arduia.expense.feature.history.ui.JournalRepeatControl
import com.arduia.expense.feature.history.ui.JournalRepeatUi
import com.arduia.expense.feature.history.ui.preview.JournalDayUi
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.links.PartOfCard
import com.arduia.expense.feature.plan.ui.links.PartOfUi
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private class FixedRepeat(
    private val repeat: JournalRepeatUi,
) : JournalRepeatControl {
    override fun observe(recordId: String): Flow<JournalRepeatUi> = flowOf(repeat)

    override suspend fun set(
        recordId: String,
        frequency: RepeatFrequency?,
    ) = Unit
}

/** REQ-HIS-3: every state of an entry's page, its note sheet, its menu and its delete question (spec 06). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class RecordDetailScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class Look(
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val rtl: Boolean = false,
    )

    private val dark = Look(dark = true)

    private fun entry(
        amount: String = "$12.40",
        note: String? = "Lunch with M.",
        date: String = "Wed · May 20 · 12:30 PM",
        categoryId: String = "food",
        isIncome: Boolean = false,
    ) = ProTransactionRowModel(
        id = "t1",
        categoryId = categoryId,
        note = note.orEmpty(),
        meta = "",
        amount = amount,
        isIncome = isIncome,
        rawNote = note,
        detailDateTimeLabel = date,
    )

    private val main = entry()
    private val foreign =
        entry("€45", "Dinner in Lisbon", "Wed · May 20 · 8:15 PM")
            .copy(homeAmountLabel = "$48.60", rateLabel = "1 EUR = 1.08 USD")
    private val taxed = entry("$54", "Running shoes", categoryId = "shopping").copy(taxLabel = "$4 · 8%")
    private val foreignTaxed = foreign.copy(amount = "€54", taxLabel = "€4 · 8%")
    private val income = entry("$2,400", "May salary", "Tue · May 19 · 9:00 AM", "salary", isIncome = true)
    private val rent = entry("$650", "Rent", "Fri · May 1 · 9:00 AM", "bills")
    private val catering =
        entry("$850", "Catering", "Thu · Jun 4 · 10:00 AM").copy(tag = "John's wedding", linkedEventId = "e")
    private val linked =
        entry("$20", "Lunch for Sam").copy(tag = "Sam", tagSubtitle = "May 20", linkedLoanId = "d1")
    private val long =
        entry("A$999,999,999.99", LONG_NOTE)
            .copy(homeAmountLabel = "$650,000,000", rateLabel = "1 AUD = 0.65 USD")

    private fun render(
        row: ProTransactionRowModel,
        look: Look = Look(),
        repeat: JournalRepeatUi = JournalRepeatUi(null),
        onSaveNote: (String, String, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
        steps: () -> Unit = {},
    ) = capture(look, steps) {
        JournalFlow(
            ui = JournalFlowUi(JournalListUi(days = listOf(JournalDayUi("d", "May 20", row.amount, listOf(row))))),
            actions = JournalFlowActions(onSaveNote = onSaveNote, onDelete = { _, onResult -> onResult(false) }),
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            categoryNames = mapOf("food" to "Food", "bills" to "Bills", "salary" to "Salary", "shopping" to "Shopping"),
            initialSelectedRowId = row.id,
            repeatControl = FixedRepeat(repeat),
            partOfSlot = { PartOfCard(weddingItem, {}, {}) },
            isNoteLocked = { row.linkedEventId != null },
        )
    }

    private fun capture(
        look: Look,
        steps: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, look.fontScale),
                LocalLayoutDirection provides if (look.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                ProExpenseTheme(darkTheme = look.dark, content = content)
            }
        }
        steps()
        rule.waitForIdle()
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private val openMenu = { rule.onNodeWithContentDescription("More").performClick() }

    private fun askToDelete(kind: String = "expense") {
        openMenu()
        rule.onNodeWithText("Delete $kind").performClick()
        rule.waitForIdle()
    }

    private fun failToDelete() {
        askToDelete()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Delete").performClick()
        rule.mainClock.advanceTimeBy(SETTLED_MS)
    }

    private fun openNote(current: String = "Lunch with M.") {
        rule.onNodeWithText(current).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun writeNote(
        text: String = "Lunch with M. and Ana",
        save: Boolean = false,
    ) {
        openNote()
        rule.onNode(hasSetTextAction()).performTextReplacement(text)
        if (save) rule.onNodeWithText("Save note").performClick()
    }

    private fun deleteQuestionFits(look: Look = Look()) =
        render(rent, look, monthly) {
            askToDelete()
            rule.onNodeWithText("Cancel").assertIsDisplayed()
            rule.onNodeWithText("Delete").assertIsDisplayed()
        }

    private fun noteSheetFits(look: Look = Look()) =
        render(main, look, onSaveNote = { _, _, onResult -> onResult(false) }) {
            writeNote(LONG_NOTE, save = true)
            rule.onNodeWithText("Save note").assertIsDisplayed()
            rule.onNodeWithText("Couldn’t save the note. Try again.").assertIsDisplayed()
        }

    private fun barFits() {
        rule.onNodeWithText("Edit").assertIsDisplayed()
        rule.onNodeWithText("Close").assertIsDisplayed()
    }

    @Test
    fun detail_main() = render(main)

    @Test
    fun detail_main_dark() = render(main, dark)

    // REQ-LOG-2 R12: the tax after Category, only for an expense that has one.
    @Test
    fun detail_tax_percent() = render(taxed)

    @Test
    fun detail_tax_percent_dark() = render(taxed, dark)

    @Test
    fun detail_tax_exact() = render(taxed.copy(taxLabel = "$3.75"))

    @Test
    fun detail_tax_exact_dark() = render(taxed.copy(taxLabel = "$3.75"), dark)

    @Test
    fun detail_tax_foreign() = render(foreignTaxed)

    @Test
    fun detail_tax_foreign_dark() = render(foreignTaxed, dark)

    @Test
    fun detail_foreign() = render(foreign)

    @Test
    fun detail_foreign_dark() = render(foreign, dark)

    @Test
    fun detail_no_note() = render(entry(note = null))

    @Test
    fun detail_no_note_dark() = render(entry(note = null), dark)

    @Test
    fun detail_income() = render(income)

    @Test
    fun detail_income_dark() = render(income, dark)

    @Test
    fun detail_repeats() = render(rent, repeat = monthly)

    @Test
    fun detail_repeats_dark() = render(rent, dark, monthly)

    @Test
    fun detail_plan() = render(catering)

    @Test
    fun detail_plan_dark() = render(catering, dark)

    @Test
    fun detail_linked() = render(linked)

    @Test
    fun detail_linked_dark() = render(linked, dark)

    @Test
    fun detail_older() = render(entry(date = "Mon · May 20, 2024 · 12:30 PM"))

    @Test
    fun detail_older_dark() = render(entry(date = "Mon · May 20, 2024 · 12:30 PM"), dark)

    @Test
    fun detail_long() = render(long)

    @Test
    fun detail_long_dark() = render(long, dark)

    @Test
    fun detail_loading() = capture(Look(), {}) { HistoryFeatureUi.RecordLoading(onBack = {}, modifier = Modifier) }

    @Test
    fun detail_loading_dark() = capture(dark, {}) { HistoryFeatureUi.RecordLoading(onBack = {}, modifier = Modifier) }

    @Test
    fun detail_delete_failed() = render(main, steps = ::failToDelete)

    @Test
    fun detail_delete_failed_dark() = render(main, dark, steps = ::failToDelete)

    @Test
    fun note_edit() = render(main) { writeNote() }

    @Test
    fun note_edit_dark() = render(main, dark) { writeNote() }

    @Test
    fun note_add() = render(entry(note = null)) { openNote("Add a note") }

    @Test
    fun note_add_dark() = render(entry(note = null), dark) { openNote("Add a note") }

    @Test
    fun note_saving() = render(main) { writeNote(save = true) }

    @Test
    fun note_saving_dark() = render(main, dark) { writeNote(save = true) }

    @Test
    fun note_failed() = render(main, onSaveNote = { _, _, onResult -> onResult(false) }) { writeNote(save = true) }

    @Test
    fun note_failed_dark() {
        render(main, dark, onSaveNote = { _, _, onResult -> onResult(false) }) { writeNote(save = true) }
    }

    @Test
    fun note_limit() = render(main) { writeNote(LONG_NOTE) }

    @Test
    fun note_limit_dark() = render(main, dark) { writeNote(LONG_NOTE) }

    @Test
    fun menu_expense() = render(main) { openMenu() }

    @Test
    fun menu_expense_dark() = render(main, dark) { openMenu() }

    @Test
    fun menu_income() = render(income) { openMenu() }

    @Test
    fun menu_income_dark() = render(income, dark) { openMenu() }

    @Test
    fun delete_confirm() = render(main) { askToDelete() }

    @Test
    fun delete_confirm_dark() = render(main, dark) { askToDelete() }

    @Test
    fun delete_confirm_income() = render(income) { askToDelete("income") }

    @Test
    fun delete_confirm_plan() = render(catering) { askToDelete() }

    @Test
    fun delete_confirm_plan_dark() = render(catering, dark) { askToDelete() }

    @Test
    fun delete_confirm_repeats() = render(rent, repeat = monthly) { askToDelete() }

    @Test
    fun delete_confirm_repeats_dark() = render(rent, dark, monthly) { askToDelete() }

    // Larger text, small and short windows: the amount stays on one line and the actions in view (R13).
    @Test
    fun edge_detail_font130() = render(foreign, Look(fontScale = 1.3f), steps = ::barFits)

    @Test
    fun edge_detail_font200() = render(foreign, Look(fontScale = 2f), steps = ::barFits)

    @Test
    fun edge_detail_font200_dark() = render(foreign, Look(dark = true, fontScale = 2f), steps = ::barFits)

    @Test
    fun edge_long_font200() = render(long, Look(fontScale = 2f), steps = ::barFits)

    @Test
    fun edge_plan_rtl() = render(catering, Look(rtl = true))

    @Test
    @Config(qualifiers = COMPACT)
    fun edge_long_compact() = render(long, steps = ::barFits)

    @Test
    @Config(qualifiers = COMPACT)
    fun edge_note_failed_compact() = noteSheetFits()

    @Test
    fun edge_note_failed_font200() = noteSheetFits(Look(fontScale = 2f))

    @Test
    @Config(qualifiers = COMPACT)
    fun edge_delete_compact() = deleteQuestionFits()

    @Test
    fun edge_delete_font200() = deleteQuestionFits(Look(fontScale = 2f))

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun edge_long_landscape() = render(long, steps = ::barFits)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun edge_note_failed_landscape() = noteSheetFits()

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun edge_delete_landscape() = deleteQuestionFits()

    @Test
    @Config(qualifiers = "w840dp-h1100dp")
    fun edge_plan_expanded() = render(catering)

    private companion object {
        const val COMPACT = "w360dp-h640dp"
        const val LANDSCAPE = "w844dp-h390dp"

        /** Past the dialog's exit, before the message times out. */
        const val SETTLED_MS = 1_200L

        val LONG_NOTE =
            (
                "Dinner with the whole team after the launch, two starters and the tasting menu, tip included. " +
                    "Ana paid the taxi there and back, so her part of the wine is on me. " +
                    "Receipt is in the blue folder at home"
            ).take(199) + "…"

        val monthly = JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 1")

        val weddingItem =
            PartOfUi("e", "John's wedding", PlanKind.Event, "Pays for Catering · $360 left", 0.82f, paysForItem = true)
    }
}
