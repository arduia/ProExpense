package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.data.CalendarStartChoice
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.WeekStart
import com.arduia.expense.feature.notifications.MonthReadyStore
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeCalendarStartRepository
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-MORE-4 R1–R5, C11, C17 and the sheet rows of the state matrix. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class CalendarStartSheetTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakeCalendarStartRepository()
    private val months = mockk<MonthReadyStore>(relaxed = true) { every { isMonthReadyOn() } returns true }
    private val toasts = mutableListOf<ProToastData>()
    private val seen = mutableListOf<Triple<CalendarStartSheet?, Boolean, Int>>()
    private val watcher = CoroutineScope(Dispatchers.Unconfined)
    private lateinit var editor: CalendarStartEditor

    @After
    fun stopWatching() = watcher.cancel()

    private fun show() {
        val reminders = RemindersController(mockk(relaxed = true), mockk(relaxed = true), months)
        rule.setContent {
            KoinApplication(
                application = {
                    modules(
                        module {
                            single<CalendarStartRepository> { repository }
                            single { reminders }
                        },
                    )
                },
            ) {
                ProExpenseTheme {
                    editor = rememberCalendarStartEditor()
                    CalendarStartSheets(editor, onNotSaved = toasts::add)
                }
            }
        }
        rule.waitForIdle()
        watcher.launch { snapshotFlow { Triple(editor.sheet, editor.isSaving, editor.failures) }.collect(seen::add) }
    }

    private fun day(day: Int): SemanticsNodeInteraction = rule.onNodeWithContentDescription("Day $day")

    private fun save() = rule.onNodeWithText("Save", useUnmergedTree = false)

    private fun openMonth() {
        show()
        rule.runOnIdle { editor.openMonth() }
        rule.waitForIdle()
    }

    private fun tap(node: SemanticsNodeInteraction) {
        node.performClick()
        rule.waitForIdle()
    }

    // R2: the region is the default and says which day it gives; a tap keeps the choice and closes.
    @Test
    fun week_offersTheRegionAndThreeDays_andSavesOnTap() {
        repository.stored.value = CalendarStartChoice()
        show()
        rule.runOnIdle { editor.openWeek() }
        rule.waitForIdle()
        rule.onNode(hasText("Phone’s region") and isSelected()).assertIsDisplayed()
        rule.onNodeWithText("Now ", substring = true).assertIsDisplayed()
        listOf("Monday", "Sunday", "Saturday").forEach { rule.onNodeWithText(it).assertHasClickAction() }
        rule.onNodeWithText("Tuesday").assertDoesNotExist()

        tap(rule.onNodeWithText("Saturday"))
        assertEquals(WeekStart.SATURDAY, repository.stored.value.week)
        assertNull(editor.sheet)
        assertTrue(toasts.isEmpty())
    }

    // R3, R5: every day is there, nothing to save until another is picked, and the dates follow the pick.
    @Test
    fun month_showsTheDatesOfThePick_beforeAnythingIsSaved() {
        openMonth()
        (1..31).forEach { day(it).assertExists() }
        day(1).assertIsSelected()
        save().assertIsNotEnabled()
        val before = previewDates()

        tap(day(15))
        day(15).assertIsSelected()
        day(1).assertIsNotSelected()
        save().assertIsEnabled()
        assertTrue(before != previewDates())
        assertEquals(1, repository.stored.value.monthDay)

        tap(day(1))
        save().assertIsNotEnabled()
        assertEquals(before, previewDates())
    }

    private fun previewDates() =
        editor.choice
            ?.copy(monthDay = editor.picked)
            ?.resolve(1)
            ?.month(kotlinx.datetime.LocalDate(2026, 5, 21))

    // R4: only the days that some months do not have are explained.
    @Test
    fun month_explainsShorterMonths_onlyAfterDay28() {
        openMonth()
        val note = "In shorter months it starts on the last day."
        tap(day(28))
        rule.onNodeWithText(note).assertDoesNotExist()
        tap(day(29))
        rule.onNodeWithText(note, substring = true).assertExists()
    }

    // C11: closing without Save changes nothing, and the pick is not kept for next time.
    @Test
    fun c11_closingWithoutSave_changesNothing() {
        openMonth()
        tap(day(15))
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertNull(editor.sheet)
        assertEquals(1, repository.stored.value.monthDay)
        rule.runOnIdle { editor.openMonth() }
        rule.waitForIdle()
        day(1).assertIsSelected()
    }

    // State matrix: changed → saving → closed; never "not saved" on the way.
    @Test
    fun saving_locksTheSheet_thenCloses_andAnnouncesNoEndedMonth() {
        repository.gate = CompletableDeferred()
        openMonth()
        tap(day(15))
        seen.clear()
        save().performClick()
        rule.mainClock.advanceTimeBy(FRAMES)
        assertTrue(editor.isSaving)
        day(20).assertIsNotEnabled()
        rule.runOnIdle { editor.pick(20) }
        assertEquals(15, editor.picked)
        verify(exactly = 0) { months.setMonthReady(any(), any()) }

        repository.gate?.complete(Unit)
        rule.waitForIdle()
        assertEquals(15, repository.stored.value.monthDay)
        assertTrue(toasts.isEmpty())
        assertEquals(listOf(true, false), seen.map { it.second }.dedupe())
        assertEquals(listOf(CalendarStartSheet.Month, null), seen.map { it.first }.dedupe())
        verify(exactly = 1) { months.setMonthReady(true, match { it.endsWith("-15") }) }
    }

    // C17: the sheet stays with the pick, says so once, and trying again works.
    @Test
    fun c17_aFailedSave_keepsTheSheetAndThePick_andSaysSo() {
        repository.gate = CompletableDeferred()
        repository.fails = true
        openMonth()
        tap(day(15))
        seen.clear()
        save().performClick()
        repository.gate?.complete(Unit)
        rule.waitForIdle()

        assertEquals(listOf("Couldn’t save the day. Try again."), toasts.map { it.text })
        assertTrue(seen.all { it.first == CalendarStartSheet.Month })
        assertEquals(1, repository.stored.value.monthDay)
        day(15).assertIsSelected()
        verify(exactly = 0) { months.setMonthReady(any(), any()) }

        repository.fails = false
        save().assertIsEnabled()
        tap(save())
        assertEquals(15, repository.stored.value.monthDay)
        assertNull(editor.sheet)
        assertEquals(1, toasts.size)
    }

    // Before the choice is read there is nothing to change.
    @Test
    fun beforeTheChoiceIsRead_noSheetOpens() {
        show()
        rule.runOnIdle {
            editor.choice = null
            editor.openWeek()
            editor.openMonth()
        }
        assertNull(editor.sheet)
    }

    private fun <T> List<T>.dedupe() =
        fold(emptyList<T>()) { kept, next ->
            if (kept.lastOrNull() == next &&
                kept.isNotEmpty()
            ) {
                kept
            } else {
                kept + next
            }
        }

    private companion object {
        const val FRAMES = 200L
    }
}
