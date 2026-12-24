package com.arduia.expense.feature.reports

import com.arduia.expense.data.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Every state between what the user did and the settled page (state matrix of the Reports page). */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportsTransitionsTest {
    private val may = ReportSources(records = mayRecords)

    /** Answers only when the test says so, so the in-between state really exists. */
    private class Desk(
        private val test: TestScope,
        place: ReportsPlace? = null,
        firstTab: ReportTab = ReportTab.Spending,
    ) {
        val inputs = MutableSharedFlow<Result<ReportInputs>>(extraBufferCapacity = 8)
        var gate: CompletableDeferred<Unit>? = null
        var refreshes = 0
        val savedTabs = mutableListOf<ReportTab>()
        private val dispatcher = UnconfinedTestDispatcher(test.testScheduler)
        private val scope = CoroutineScope(dispatcher)
        val holder =
            ReportsStateHolder(
                scope = scope,
                source =
                    ReportsSource(
                        inputs = { inputs },
                        refresh = { refreshes++ },
                        build = { from, period ->
                            gate?.await()
                            ReportBuilder.build(from, period)
                        },
                    ),
                firstDayOfWeek = SUNDAY,
                place = place,
                firstTab = firstTab,
                onTabChosen = savedTabs::add,
                worker = dispatcher,
            )
        val seen = mutableListOf<ReportsUiState>()
        val state get() = holder.state.value

        init {
            scope.launch { holder.state.collect(seen::add) }
            holder.start()
        }

        fun send(
            sources: ReportSources,
            today: String = "2026-05-31",
        ) {
            inputs.tryEmit(Result.Success(ReportInputs(sources, day(today), zone)))
            test.runCurrent()
        }

        fun fail() {
            inputs.tryEmit(Result.Error("no"))
            test.runCurrent()
        }

        fun pass(millis: Long) {
            test.advanceTimeBy(millis)
            test.runCurrent()
        }

        fun close() = scope.coroutineContext.cancelChildren()
    }

    private fun desk(
        place: ReportsPlace? = null,
        firstTab: ReportTab = ReportTab.Spending,
        block: Desk.() -> Unit,
    ) = runTest {
        Desk(this, place, firstTab).run {
            block()
            close()
        }
    }

    @Test
    fun open_showsLoadingFromTheStart_thenTheMonth_andNeverAnEmptyState() =
        desk {
            assertTrue(state.isLoading)
            assertNull(state.preparing)
            pass(101)
            assertEquals(PreparingDates(ReportChip.ThisMonth), state.preparing)
            pass(5_000)
            assertTrue(state.isLoading)
            send(may)

            assertEquals(ReportPeriod.month(day("2026-05-01")), state.page?.report?.period)
            assertEquals(ReportChip.ThisMonth, state.page?.chip)
            assertFalse(state.isLoading)
            assertTrue(seen.none { it.isFirstUse || it.hasFailed || it.page?.report?.isEmpty == true })
            assertTrue(seen.none { it.page == null && !it.isLoading })
            assertNull(state.preparing)
        }

    @Test
    fun open_whenQuick_neverShowsTheOverlay() =
        desk {
            pass(90)
            send(may)
            pass(5_000)
            assertTrue(seen.none { it.preparing != null })
        }

    @Test
    fun overlay_onceShown_staysLongEnoughNotToFlicker() =
        desk {
            pass(110)
            send(may)
            assertNull(state.page)
            pass(280)
            assertNotNull(state.preparing)
            pass(20)
            assertNull(state.preparing)
            assertNotNull(state.page)
        }

    @Test
    fun open_withNothingSaved_saysSoOnlyOnceEverythingHasLoaded() =
        desk {
            pass(500)
            assertTrue(seen.none { it.isFirstUse })
            send(ReportSources())
            assertTrue(state.isFirstUse)
        }

    @Test
    fun changePeriod_keepsOldDatesWithOldFigures_untilTheNewOnesAreComplete() =
        desk {
            send(may)
            holder.chooseDay(day("2026-05-11"))
            val before = state
            gate = CompletableDeferred()
            seen.clear()

            holder.show(ReportPeriod.month(day("2026-04-01")))
            pass(99)
            assertEquals(before, state)
            pass(5_000)
            assertEquals(before.copy(preparing = PreparingDates(period = ReportPeriod.month(day("2026-04-01")))), state)

            gate?.complete(Unit)
            pass(0)
            assertEquals(2, seen.size)
            assertNull(state.preparing)
            assertEquals(ReportChip.LastMonth, state.page?.chip)
            assertNull(state.selectedDay)
            assertFalse(state.isLoading)
        }

    @Test
    fun changePeriod_whenQuick_neverShowsLoading() =
        desk {
            send(may)
            seen.clear()
            holder.show(ReportPeriod.month(day("2026-04-01")))
            pass(5_000)
            assertEquals(1, seen.size)
            assertNull(state.preparing)
        }

    @Test
    fun changePeriod_thatCannotFinish_endsTheLoading_andKeepsThePage() =
        desk {
            send(may)
            val before = state
            gate = CompletableDeferred()
            holder.show(ReportPeriod.month(day("2026-04-01")))
            pass(200)
            assertNotNull(state.preparing)
            fail()
            assertEquals(before, state)
        }

    @Test
    fun stopPreparing_keepsTheDatesBefore_andTheOnesLeftNeverArrive() =
        desk {
            send(may)
            holder.chooseDay(day("2026-05-11"))
            val before = state
            gate = CompletableDeferred()
            holder.show(ReportChip.ThisYear)
            pass(200)
            assertEquals(PreparingDates(ReportChip.ThisYear), state.preparing)
            assertTrue(holder.stopPreparing())
            assertEquals(before.page, state.page)
            gate?.complete(Unit)
            pass(5_000)
            assertEquals(before.copy(waitingChip = ReportChip.ThisYear), state)
            send(may.copy(records = mayRecords.drop(1)))
            assertEquals(ReportChip.ThisMonth, state.page?.chip)
        }

    @Test
    fun chip_afterAFailure_marksTheChip_withoutAnOverlayThatNeverEnds() =
        desk {
            fail()
            holder.show(ReportChip.LastMonth)
            pass(5_000)
            assertTrue(state.hasFailed)
            assertNull(state.preparing)
            holder.retry()
            pass(200)
            assertEquals(PreparingDates(ReportChip.LastMonth), state.preparing)
        }

    @Test
    fun stopPreparing_beforeTheFirstPage_leavesReports() =
        desk {
            pass(200)
            assertFalse(holder.stopPreparing())
        }

    @Test
    fun liveChange_isPreparedWithoutLoading() =
        desk {
            send(may)
            gate = CompletableDeferred()
            seen.clear()
            send(may.copy(records = mayRecords.drop(1)))
            pass(5_000)
            assertTrue(seen.isEmpty())
        }

    @Test
    fun changePeriod_twiceQuickly_onlyTheLastOneArrives() =
        desk {
            send(may)
            gate = CompletableDeferred()
            seen.clear()
            holder.show(ReportPeriod.month(day("2026-04-01")))
            holder.show(ReportPeriod.year(2026))
            gate?.complete(Unit)
            pass(0)
            assertEquals(listOf(ReportPeriod.year(2026)), seen.map { it.page?.report?.period })
        }

    @Test
    fun step_stopsAtTheFirstEntryAndAtToday() =
        desk {
            send(may)
            val shown = state
            holder.step(1)
            holder.step(-1)
            pass(0)
            assertEquals(shown, state)

            send(may.copy(records = mayRecords + spent("2026-04-30", 5)))
            holder.step(-1)
            pass(0)
            assertEquals(ReportPeriod.month(day("2026-04-01")), state.page?.report?.period)
        }

    @Test
    fun changeTab_isInstant_keepsTheDates_andIsRemembered() =
        desk {
            send(may)
            val page = state.page
            holder.chooseDay(day("2026-05-11"))
            seen.clear()
            holder.chooseTab(ReportTab.Money)
            assertEquals(1, seen.size)
            assertEquals(page, state.page)
            assertNull(state.selectedDay)
            assertEquals(listOf(ReportTab.Money), savedTabs)
        }

    @Test
    fun selectDay_showsAndLeavesTheDay_aComingDayDoesNothing() =
        desk {
            send(may, today = "2026-05-20")
            seen.clear()
            holder.chooseDay(day("2026-05-11"))
            holder.chooseDay(day("2026-05-12"))
            holder.chooseDay(day("2026-05-12"))
            assertEquals(listOf(day("2026-05-11"), day("2026-05-12"), null), seen.map { it.selectedDay })
            holder.chooseDay(day("2026-05-21"))
            assertNull(state.selectedDay)
        }

    @Test
    fun liveChange_replacesFigures_withoutAnEmptyFlash_andKeepsTheDay() =
        desk {
            send(may)
            holder.chooseDay(day("2026-05-11"))
            gate = CompletableDeferred()
            seen.clear()
            send(may.copy(records = mayRecords.filterNot { it.id.value == "may10" }))
            assertTrue(seen.isEmpty())
            gate?.complete(Unit)
            pass(0)

            assertEquals(1, seen.size)
            assertEquals(
                112_900,
                state.page
                    ?.report
                    ?.spending
                    ?.totalCents,
            )
            assertEquals(day("2026-05-11"), state.selectedDay)
            assertTrue(
                state.page!!
                    .report
                    .linesOf(ReportTab.Spending, day("2026-05-11"))
                    .lines
                    .isEmpty(),
            )
        }

    @Test
    fun retry_goesFromTheErrorThroughLoadingToThePage() =
        desk {
            fail()
            assertTrue(state.hasFailed)
            seen.clear()
            holder.retry()
            send(may)
            assertEquals(listOf(true, false), seen.map { it.isLoading })
            assertTrue(seen.none { it.hasFailed || it.isFirstUse })
            assertNotNull(state.page)
        }

    @Test
    fun failure_afterAPageIsShown_keepsThePage_andReturningReadsAgain() =
        desk {
            send(may)
            val shown = state
            fail()
            assertEquals(shown, state)
            holder.resume()
            assertEquals(0, refreshes)
            send(may.copy(records = emptyList()))
            assertTrue(state.isFirstUse)
        }

    @Test
    fun resume_onANewDay_movesThisMonthOn_butNotChosenDates() =
        desk {
            send(may)
            holder.resume()
            assertEquals(1, refreshes)
            send(may, today = "2026-06-01")
            assertEquals(ReportPeriod.month(day("2026-06-01")), state.page?.report?.period)
            assertEquals(ReportChip.ThisMonth, state.page?.chip)

            holder.show(ReportPeriod.custom(day("2026-05-02"), day("2026-05-05")))
            send(may, today = "2026-06-02")
            assertEquals(
                day("2026-05-02"),
                state.page
                    ?.report
                    ?.period
                    ?.start,
            )
        }

    @Test
    fun stepBack_leavesTheListThenTheDayThenThePage() =
        desk {
            send(may)
            holder.chooseDay(day("2026-05-11"))
            holder.open(ReportFigure.Categories)
            holder.openCategoryFromList("food")
            holder.stepBack()
            assertEquals<ReportFigure?>(ReportFigure.Categories, state.figure)
            holder.stepBack()
            assertNull(state.figure)
            assertEquals(day("2026-05-11"), state.selectedDay)
            assertTrue(holder.stepBack())
            assertFalse(holder.stepBack())
        }

    @Test
    fun place_bringsBackDatesTabAndDay_afterARestart() {
        val place =
            ReportsPlace(ReportPeriod.month(day("2026-05-01")), ReportTab.Money, day("2026-05-11"), ReportFigure.MoneyIn)
        desk(place = place) {
            send(may, today = "2026-06-10")
            assertEquals(place.copy(chip = ReportChip.LastMonth), holder.place())
        }
    }

    @Test
    fun place_onAQuickChoice_followsToday() {
        val place = ReportsPlace(ReportPeriod.month(day("2026-05-01")), ReportTab.Money, null, null, ReportChip.ThisMonth)
        desk(place = place) {
            send(may, today = "2026-06-01")
            assertEquals(ReportPeriod.month(day("2026-06-01")), state.page?.report?.period)
        }
    }

    @Test
    fun changePeriod_beforeTheFirstPage_marksTheChipAtOnce_andThenArrives() =
        desk {
            holder.show(ReportChip.ThisYear)
            assertEquals(ReportChip.ThisYear, state.chip)
            assertNull(state.page)
            send(may)
            assertEquals(ReportPeriod.year(2026), state.page?.report?.period)
        }

    @Test
    fun open_startsOnTheLastUsedTab() =
        desk(firstTab = ReportTab.Plans) {
            send(may)
            assertEquals(ReportTab.Plans, state.tab)
        }
}
