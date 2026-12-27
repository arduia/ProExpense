package com.arduia.expense.feature.history

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.RecordKindFilter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Every state between a tap and its settled result is recorded (TD-HIS-1, state matrix). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class JournalScreen(
    private val test: TestScope,
    val history: FakeJournalHistory,
    vararg loans: Loan,
) {
    private val job = Job()
    private val scope = CoroutineScope(UnconfinedTestDispatcher(test.testScheduler) + job)
    val recents = FakeRecents()
    val clock = FixedClock()
    val seen = mutableListOf<JournalUiState>()
    val holder = JournalStateHolder(scope, JournalLoader(history, FakeLoans(*loans), bangkok), recents, monday, clock, bangkok)
    val state get() = holder.state.value
    val week get() = state.content as JournalContent.Week

    init {
        scope.launch { holder.state.toList(seen) }
        holder.start(history.signal)
    }

    /** Runs [action] with storage held open, checks the wait, then lets it answer. */
    fun acting(
        action: JournalStateHolder.() -> Unit,
        whileWaiting: () -> Unit = {},
    ) {
        val gate = CompletableDeferred<Unit>()
        history.gate = gate
        seen.clear()
        holder.action()
        test.runCurrent()
        whileWaiting()
        history.gate = null
        gate.complete(Unit)
        test.runCurrent()
    }

    fun close() = job.cancel()
}

internal fun screenTest(
    history: FakeJournalHistory,
    vararg loans: Loan,
    body: suspend TestScope.(JournalScreen) -> Unit,
) = runTest {
    val screen = JournalScreen(this, history, *loans)
    body(screen)
    screen.close()
}

internal fun JournalContent.ids() = days.flatMap { day -> day.entries.map { it.id } }

private fun twoWeeks() =
    FakeJournalHistory(
        entry("lunch", at(today), 1_800),
        entry("taxi", at(LocalDate(2026, 5, 19)), 900, category = "transport"),
        entry("rent", at(LocalDate(2026, 5, 14)), 50_000, category = "bills"),
    )

/** US-HIS-8 Scenarios 5 and 7, US-HIS-1 Scenario 6 (C9). */
class JournalWeekTransitionTest {
    @Test
    fun changingWeek_keepsThePreviousListAndCard_untilTheNewWeekIsComplete() =
        screenTest(twoWeeks()) { screen ->
            val before = screen.week
            screen.acting({ stepWeek(-1) }) { assertEquals(before, screen.state.content) }

            assertEquals(listOf("rent"), screen.week.ids())
            assertEquals(lastWeek, screen.week.weekStart)
            assertEquals(50_000, screen.week.totals.spentCents)
            screen.seen.forEach { state ->
                val shown = state.content as JournalContent.Week
                assertTrue(shown.ids().isNotEmpty())
                assertEquals(shown.totals.spentCents, shown.days.sumOf { it.spentCents })
            }
        }

    @Test
    fun quickSteps_landOnTheLastWeekAskedFor_andNeverPassThisWeek() =
        screenTest(twoWeeks()) { screen ->
            screen.acting({
                stepWeek(-1)
                stepWeek(-1)
                stepWeek(1)
            })
            assertEquals(lastWeek, screen.week.weekStart)
            assertTrue(screen.seen.none { (it.content as JournalContent.Week).weekStart < lastWeek })
            screen.holder.showThisWeek()
            screen.holder.stepWeek(1)
            assertEquals(thisWeek, screen.week.weekStart)
        }

    // US-HIS-1: opened again after midnight on a Monday, the Journal is on the new week.
    @Test
    fun comingBackInANewWeek_movesTheCurrentWeekOn_butKeepsAPastOne() =
        screenTest(twoWeeks()) { screen ->
            screen.clock.millis = at(LocalDate(2026, 6, 10), 9)
            screen.holder.resume()
            assertEquals(LocalDate(2026, 6, 8), screen.week.weekStart)

            screen.holder.showDay(LocalDate(2026, 5, 14))
            screen.clock.millis = at(LocalDate(2026, 6, 17), 9)
            screen.holder.resume()
            assertEquals(lastWeek, screen.week.weekStart)
            assertEquals(LocalDate(2026, 6, 17), screen.state.today)
        }

    @Test
    fun comingBackTheSameDay_readsNothing() =
        screenTest(twoWeeks()) { screen ->
            screen.seen.clear()
            screen.holder.resume()
            assertTrue(screen.seen.isEmpty())
        }

    @Test
    fun changesElsewhere_refreshTheShownWeek_withoutBlankingIt() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.stepWeek(-1)
            screen.acting({ screen.history.changeTo(screen.history.records + entry("gym", at(lastWeek), 700)) })
            assertEquals(listOf("rent", "gym"), screen.week.ids())
            assertTrue(screen.seen.all { it.content!!.ids().isNotEmpty() })
        }
}

/** US-HIS-8 Scenario 4. */
class JournalDaySelectionTest {
    @Test
    fun choosingADay_isInstant_andChoosingItAgainShowsTheWeek() =
        screenTest(twoWeeks()) { screen ->
            val week = screen.week
            screen.acting({ centreOn(today) }) { assertEquals(today, screen.state.selectedDay) }
            assertEquals(week, screen.week)
            screen.holder.toggleWeek()
            assertNull(screen.state.selectedDay)
            screen.holder.toggleWeek()
            assertEquals(today, screen.state.selectedDay)
        }

    @Test
    fun aChosenDayStaysThroughAReload_andClearsWithTheWeek() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.centreOn(today)
            screen.holder.refresh()
            assertEquals(today, screen.state.selectedDay)
            screen.holder.stepWeek(-1)
            assertNull(screen.state.selectedDay)
        }

    @Test
    fun oneDayRange_opensItsWeekWithThatDay_andBackReturnsToTheWeek() =
        screenTest(twoWeeks()) { screen ->
            val day = LocalDate(2026, 5, 14)
            screen.holder.applyRange(day, day)
            assertEquals(lastWeek, screen.week.weekStart)
            assertEquals(day, screen.state.selectedDay)
            assertTrue(screen.holder.stepBack())
            assertNull(screen.state.selectedDay)
            assertFalse(screen.holder.stepBack())
        }

    @Test
    fun backFromARange_returnsToTheWeekItEndsIn() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.applyRange(lastWeek, LocalDate(2026, 5, 16))
            assertEquals(listOf("rent"), (screen.state.content as JournalContent.Range).ids())
            assertTrue(screen.holder.stepBack())
            assertEquals(lastWeek, screen.week.weekStart)
        }

    // Home's and Reports' "show this day" promises everything on it.
    @Test
    fun showDay_dropsAnEarlierFilter() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.applyFilter(JournalFilter(categoryIds = setOf("bills")))
            screen.holder.showDay(today)
            assertFalse(screen.week.filter.isActive)
            assertEquals(today, screen.state.selectedDay)
        }
}

/** REQ-HIS-2 R14–R18, US-HIS-8 Scenarios 8–11: the day spinner runs ahead of what has been read (TD-HIS-3). */
class JournalSpinnerTransitionTest {
    private val rentDay = LocalDate(2026, 5, 14)
    private val taxiDay = LocalDate(2026, 5, 19)

    // C16
    @Test
    fun stoppingInTheShownWeek_listsThatDayAtOnce() =
        screenTest(twoWeeks()) { screen ->
            screen.acting({ centreOn(taxiDay) }) { assertEquals(taxiDay, screen.state.selectedDay) }
            assertEquals(taxiDay, screen.state.centre)
            assertEquals(2_700, screen.week.totals.spentCents)
        }

    // C19
    @Test
    fun stoppingInAnotherWeek_keepsTheOldList_untilTheDayIsRead() =
        screenTest(twoWeeks()) { screen ->
            val before = screen.week
            screen.acting({ centreOn(rentDay) }) {
                assertEquals(rentDay, screen.state.centre)
                assertEquals(before, screen.state.content)
                assertNull(screen.state.selectedDay)
            }
            assertEquals(lastWeek, screen.week.weekStart)
            assertEquals(rentDay, screen.state.selectedDay)
            // The new week never shows before it is narrowed to the day.
            screen.seen.forEach { state ->
                assertEquals(rentDay.takeIf { (state.content as JournalContent.Week).weekStart == lastWeek }, state.selectedDay)
            }
        }

    // C20
    @Test
    fun aFailedRead_returnsTheSpinnerToTheListedDay() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.centreOn(taxiDay)
            screen.history.fails = true
            screen.holder.centreOn(rentDay)
            assertEquals(taxiDay, screen.state.centre)
            assertEquals(taxiDay, screen.state.selectedDay)
            assertEquals(thisWeek, screen.week.weekStart)
            assertTrue(screen.state.reloadFailed)
        }

    // C21
    @Test
    fun onlyTheLastStopIsShown() =
        screenTest(twoWeeks()) { screen ->
            screen.acting({
                centreOn(LocalDate(2026, 4, 7))
                centreOn(rentDay)
            })
            assertEquals(rentDay, screen.state.selectedDay)
            assertTrue(screen.seen.none { (it.content as JournalContent.Week).weekStart < lastWeek })
        }

    @Test
    fun spinningBackBeforeTheReadEnds_listsTheDay_andTheOldAnswerNeverArrives() =
        screenTest(twoWeeks()) { screen ->
            screen.acting({
                centreOn(rentDay)
                centreOn(taxiDay)
            }) { assertEquals(taxiDay, screen.state.selectedDay) }
            assertTrue(screen.seen.all { (it.content as JournalContent.Week).weekStart == thisWeek })
            assertEquals(taxiDay, screen.state.centre)
        }

    // C18
    @Test
    fun aDayAfterToday_isNeverCentred() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.centreOn(LocalDate(2026, 12, 24))
            assertEquals(today, screen.state.centre)
        }

    // C22
    @Test
    fun thisWeek_centresToday_andListsTheWholeWeek_fromAnywhere() =
        screenTest(twoWeeks()) { screen ->
            listOf(taxiDay, rentDay, LocalDate(2025, 12, 17)).forEach { day ->
                screen.holder.centreOn(day)
                screen.holder.showThisWeek()
                assertEquals(today, screen.state.centre)
                assertNull(screen.state.selectedDay)
                assertEquals(thisWeek, screen.week.weekStart)
            }
        }

    // C25
    @Test
    fun anArrow_keepsTheWeekday_andListsTheWholeWeek() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.centreOn(taxiDay)
            screen.holder.stepWeek(-1)
            assertEquals(LocalDate(2026, 5, 12), screen.state.centre)
            assertNull(screen.state.selectedDay)
        }

    @Test
    fun tappingTheCentreWhileItsWeekIsRead_showsTheWholeWeekNext() =
        screenTest(twoWeeks()) { screen ->
            screen.acting({
                centreOn(rentDay)
                toggleWeek()
            })
            assertEquals(lastWeek, screen.week.weekStart)
            assertNull(screen.state.selectedDay)
            assertEquals(rentDay, screen.state.centre)
        }

    @Test
    fun filteringOrAnEntryAdded_leavesTheCentreWhereItIs() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.centreOn(taxiDay)
            screen.holder.applyFilter(JournalFilter(categoryIds = setOf("transport")))
            screen.history.changeTo(screen.history.records + entry("gym", at(taxiDay), 700))
            assertEquals(taxiDay, screen.state.centre)
            assertEquals(taxiDay, screen.state.selectedDay)
        }

    // An entry saved in the same moment as a tap must not be missed.
    @Test
    fun choosingADay_duringARefresh_stillReadsTheChange() =
        screenTest(twoWeeks()) { screen ->
            screen.acting({
                screen.history.changeTo(screen.history.records + entry("gym", at(taxiDay), 700))
                centreOn(taxiDay)
            })
            assertTrue("gym" in screen.week.ids())
            assertEquals(taxiDay, screen.state.selectedDay)
        }

    @Test
    fun aRange_leavesTheCentreOnItsLastDay() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.applyRange(lastWeek, rentDay)
            screen.holder.clearRange()
            assertEquals(rentDay, screen.state.centre)
            assertNull(screen.state.selectedDay)
        }
}

/** US-HIS-3 Scenarios 4 and 5 (C10). */
class JournalFilterTransitionTest {
    @Test
    fun filtering_changesListTotalsAndFilterInOneStep() =
        screenTest(twoWeeks()) { screen ->
            val food = JournalFilter(categoryIds = setOf("food"))
            screen.acting({ applyFilter(food) }) { assertFalse(screen.week.filter.isActive) }

            assertEquals(listOf("lunch"), screen.week.ids())
            assertEquals(1_800, screen.week.totals.spentCents)
            assertEquals(1_800, screen.week.monthSpentCents)
            screen.seen.forEach { state ->
                val shown = state.content as JournalContent.Week
                assertEquals(if (shown.filter.isActive) 1_800L else 2_700L, shown.totals.spentCents)
                assertTrue(shown.ids().isNotEmpty())
            }
        }

    @Test
    fun filterStaysBetweenWeeks_andClearsOnLeaving() =
        screenTest(twoWeeks()) { screen ->
            val bills = JournalFilter(categoryIds = setOf("bills"))
            screen.holder.applyFilter(bills)
            assertTrue(screen.week.days.isEmpty())
            assertEquals(LocalDate(2026, 5, 14), screen.week.latestBefore)
            screen.holder.stepWeek(-1)
            assertEquals(bills, screen.week.filter)
            screen.holder.leave()
            assertFalse(screen.week.filter.isActive)
            assertEquals(lastWeek, screen.week.weekStart)
        }

    @Test
    fun countingAChoice_changesNothingOnScreen() =
        screenTest(twoWeeks()) { screen ->
            val before = screen.state
            assertEquals(1, screen.holder.countWith(JournalFilter(categoryIds = setOf("transport"))))
            assertEquals(before, screen.state)
        }
}

/** US-HIS-2 Scenarios 6 and 7 (C15). */
@OptIn(ExperimentalCoroutinesApi::class)
class JournalSearchTransitionTest {
    private val history =
        FakeJournalHistory(entry("tea", at(today), note = "Green tea"), entry("team", at(lastWeek), note = "Team lunch"))

    @Test
    fun typing_keepsEarlierResults_andSaysNoMatchesOnlyWhenSettled() =
        screenTest(history) { screen ->
            screen.holder.openSearch()
            screen.holder.search("tea")
            assertNull(screen.state.search!!.results)
            advanceTimeBy(JournalStateHolder.SEARCH_DEBOUNCE_MILLIS + 1)
            assertEquals(
                2,
                screen.state.search!!
                    .results!!
                    .totals.count,
            )

            screen.seen.clear()
            screen.holder.search("teapot")
            advanceTimeBy(JournalStateHolder.SEARCH_DEBOUNCE_MILLIS + 1)

            assertTrue(
                screen.state.search!!
                    .results!!
                    .days
                    .isEmpty(),
            )
            screen.seen.mapNotNull { it.search }.forEach { search ->
                if (search.results!!.days.isEmpty()) assertTrue(search.isSettled)
            }
        }

    @Test
    fun onlyTheLastTextTypedIsSearched_andClearingShowsTheStart() =
        screenTest(history) { screen ->
            screen.holder.openSearch()
            screen.holder.search("t")
            screen.holder.search("team")
            advanceTimeBy(JournalStateHolder.SEARCH_DEBOUNCE_MILLIS + 1)
            assertEquals(
                "team",
                screen.state.search!!
                    .results!!
                    .query,
            )
            assertTrue(screen.seen.none { it.search?.results?.query == "t" })
            screen.holder.search("")
            assertNull(screen.state.search!!.results)
        }

    @Test
    fun closingSearch_leavesTheWeekAsItWas_andALateAnswerDoesNotReopenIt() =
        screenTest(history) { screen ->
            val week = screen.week
            screen.holder.openSearch()
            screen.holder.search("tea")
            screen.holder.closeSearch()
            advanceTimeBy(JournalStateHolder.SEARCH_DEBOUNCE_MILLIS + 1)
            assertNull(screen.state.search)
            assertEquals(week, screen.week)
        }

    @Test
    fun aSearchIsRememberedOnlyWhenUsed() =
        screenTest(history) { screen ->
            screen.holder.openSearch()
            screen.holder.search(" tea ")
            assertTrue(
                screen.recents.terms.value
                    .isEmpty(),
            )
            screen.holder.rememberSearch()
            assertEquals(listOf("tea"), screen.recents.terms.value)
        }

    @Test
    fun moreResults_areAddedBelow_withTheSameTotals() =
        screenTest(FakeJournalHistory(*Array(90) { entry("e$it", at(LocalDate(2026, 5, 20 - it / 10)), 100, note = "tea") })) { screen ->
            screen.holder.openSearch()
            screen.holder.search("tea")
            advanceTimeBy(JournalStateHolder.SEARCH_DEBOUNCE_MILLIS + 1)
            val first = screen.state.search!!.results!!
            screen.holder.loadMore()
            val more = screen.state.search!!.results!!
            assertEquals(first.days, more.days.take(first.days.size))
            assertTrue(more.days.size > first.days.size)
            assertEquals(first.totals, more.totals)
            screen.holder.loadMore()
            assertTrue(
                screen.state.search!!
                    .results!!
                    .endReached,
            )
            assertFalse(screen.state.isLoadingMore)
        }
}

/** US-HIS-7 Scenario 3 (C11): the row and its totals leave and return together. */
class JournalUndoTransitionTest {
    @Test
    fun deleteAndUndo_moveRowAndTotalsInOneStep() =
        screenTest(twoWeeks()) { screen ->
            val all = screen.history.records
            val before = screen.week
            screen.acting({ screen.history.changeTo(all.filterNot { it.id.value == "taxi" }) })
            assertEquals(listOf("lunch"), screen.week.ids())
            assertEquals(1_800, screen.week.totals.spentCents)
            screen.acting({ screen.history.changeTo(all) })
            assertEquals(before, screen.week)
            screen.seen.forEach { state ->
                val shown = state.content as JournalContent.Week
                assertEquals(shown.totals.spentCents, shown.days.sumOf { it.spentCents })
            }
        }
}

/** US-HIS-1 Scenario 8. */
@OptIn(ExperimentalCoroutinesApi::class)
class JournalLoadErrorTest {
    @Test
    fun firstLoadFails_showsAnError_neverAnEmptyJournal_andRetryRecovers() =
        screenTest(twoWeeks().apply { fails = true }) { screen ->
            assertTrue(screen.state.loadFailed)
            assertTrue(screen.seen.all { it.content == null })
            screen.history.fails = false
            screen.holder.retry()
            assertFalse(screen.state.loadFailed)
            assertNotNull(screen.state.content)
        }

    @Test
    fun aLaterFailure_keepsTheShownWeek_andNextStepStartsFromIt() =
        screenTest(twoWeeks()) { screen ->
            val before = screen.week
            screen.history.fails = true
            screen.holder.stepWeek(-1)
            assertEquals(before, screen.week)
            assertTrue(screen.state.reloadFailed)
            screen.holder.messageShown()
            assertFalse(screen.state.reloadFailed)
            screen.history.fails = false
            screen.holder.stepWeek(-1)
            assertEquals(lastWeek, screen.week.weekStart)
        }

    @Test
    fun aFailedSearch_isAnError_notNoMatches() =
        screenTest(twoWeeks()) { screen ->
            screen.holder.openSearch()
            screen.history.fails = true
            screen.holder.search("lunch")
            advanceTimeBy(JournalStateHolder.SEARCH_DEBOUNCE_MILLIS + 1)
            assertTrue(screen.state.search!!.failed)
            assertNull(screen.state.search!!.results)
            screen.history.fails = false
            screen.holder.retry()
            advanceTimeBy(1)
            assertFalse(screen.state.search!!.failed)
        }
}

/** US-HIS-2: the chip row picks one category; several are chosen in the filter sheet. */
class JournalChipTest {
    @Test
    fun aChipNarrowsToItsCategoryAlone_andLetsGoWhenItIsTheOnlyOne() {
        val food = JournalFilter().toggleOnly("food")
        assertEquals(setOf("food"), food.categoryIds)
        assertEquals(setOf("bills"), food.toggleOnly("bills").categoryIds)
        assertEquals(setOf("food"), JournalFilter(categoryIds = setOf("food", "bills")).toggleOnly("food").categoryIds)
        assertFalse(food.toggleOnly("food").isActive)
    }

    @Test
    fun aChip_replacesAKindThatHasNoCategories() {
        val filter = JournalFilter(kind = RecordKindFilter.SPLIT).toggleOnly("food")
        assertNull(filter.kind)
        assertEquals(setOf("food"), filter.categoryIds)
    }
}

/** REQ-MORE-4 C15: a new first day of the week or month never mixes with what was on screen before it. */
class JournalCalendarStartTransitionTest {
    private val sundayAndPayday = CalendarStart(firstDayOfWeek = 7, monthDay = 15)

    private fun history() =
        FakeJournalHistory(
            entry("lunch", at(today), 1_800),
            entry("sunday", at(LocalDate(2026, 5, 17)), 500),
            entry("rent", at(LocalDate(2026, 5, 14)), 50_000, category = "bills"),
        )

    /** Each state is wholly the old answer or wholly the new one. */
    private fun JournalScreen.assertNeverMixed() =
        seen.forEach { state ->
            val week = state.content as JournalContent.Week
            assertTrue(week.ids().isNotEmpty(), "the empty Journal in between")
            assertEquals(week.weekStart.dayOfWeek.ordinal + 1, state.calendarStart.firstDayOfWeek)
            assertEquals(state.calendarStart.month(today), week.month)
            assertEquals(if (state.calendarStart == monday) 52_300 else 2_300, week.monthSpentCents)
        }

    @Test
    fun changing_keepsTheOldWeekWhole_untilTheSameDaysNewWeekIsRead() =
        screenTest(history()) { screen ->
            val before = screen.state
            screen.acting({ calendarStartChanged(sundayAndPayday) }) { assertEquals(before, screen.state) }

            assertEquals(LocalDate(2026, 5, 17), screen.week.weekStart)
            assertEquals(listOf("lunch", "sunday"), screen.week.ids())
            screen.assertNeverMixed()
        }

    @Test
    fun changing_onAPastWeekWithADayChosen_keepsThatDay() =
        screenTest(history()) { screen ->
            screen.holder.showDay(LocalDate(2026, 5, 14))
            screen.acting({ calendarStartChanged(sundayAndPayday) }) {
                assertEquals(lastWeek, screen.week.weekStart)
            }
            assertEquals(LocalDate(2026, 5, 10), screen.week.weekStart)
            assertEquals(LocalDate(2026, 5, 14), screen.state.selectedDay)
        }

    @Test
    fun changing_onARange_keepsItsDatesAndMovesOnlyTheMonth() =
        screenTest(history()) { screen ->
            screen.holder.applyRange(LocalDate(2026, 5, 12), LocalDate(2026, 5, 20))
            screen.acting({ calendarStartChanged(sundayAndPayday) })
            val range = screen.state.content as JournalContent.Range
            assertEquals(LocalDate(2026, 5, 12), range.start)
            assertEquals(LocalDate(2026, 5, 15), range.month.start)
            assertTrue(screen.seen.none { it.content!!.days.isEmpty() })
        }

    @Test
    fun changing_whenTheReadFails_keepsTheOldDatesWithTheOldTotals() =
        screenTest(history()) { screen ->
            val before = screen.week
            screen.history.fails = true
            screen.holder.calendarStartChanged(sundayAndPayday)
            assertEquals(before, screen.state.content)
            assertEquals(monday, screen.state.calendarStart)
            assertTrue(screen.state.reloadFailed)

            screen.history.fails = false
            screen.holder.retry()
            assertEquals(LocalDate(2026, 5, 17), screen.week.weekStart)
        }
}
