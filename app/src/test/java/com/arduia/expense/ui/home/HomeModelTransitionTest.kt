package com.arduia.expense.ui.home

import com.arduia.expense.data.DeleteWithUndo
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeMainCardChoice
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.SafeToSpend
import com.arduia.expense.feature.logging.DeleteRecordUseCase
import com.arduia.expense.feature.logging.MarkDueLoggedUseCase
import com.arduia.expense.feature.logging.ObserveDueItemsUseCase
import com.arduia.expense.feature.logging.SkipDueUseCase
import com.arduia.expense.feature.logging.UndoSkipUseCase
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-HOME-4 C29, C30 and TD-HOME-5's transitions: every state between a change and its result. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeModelTransitionTest {
    private val now = at(25)
    private val view = HomeView(now)
    private val onPlan = view.copy(layout = HomeLayout(mainCard = HomeMainCardChoice.CurrentPlan))
    private val records: FinanceRecordRepository = mockk(relaxed = true)

    private fun List<HomeInputs>.models(viewAt: (Int) -> HomeView = { view }): List<HomeModel> {
        val builder = HomeModelBuilder()
        return mapIndexed { index, inputs -> builder.build(inputs, viewAt(index)) }
    }

    private fun HomeModel.left() = ((card as HomeCard.Budget).safe as SafeToSpend.PerDay).leftCents

    private fun <T> permutations(items: List<T>): List<List<T>> =
        if (items.size <= 1) {
            listOf(items)
        } else {
            items.flatMap { first -> permutations(items - first).map { listOf(first) + it } }
        }

    @Test
    fun open_anyOrder() {
        val full = loadedInputs().copy(plans = listOf(testTrip()))
        val arrivals: List<(HomeInputs) -> HomeInputs> =
            listOf(
                { it.copy(records = full.records) },
                { it.copy(loans = full.loans) },
                { it.copy(rules = full.rules) },
                { it.copy(plans = full.plans) },
                { it.copy(rates = full.rates) },
                { it.copy(budget = full.budget) },
                { it.copy(calendarStart = full.calendarStart) },
            )
        permutations(arrivals).forEach { order ->
            val seen = order.runningFold(HomeInputs()) { inputs, arrive -> arrive(inputs) }.models { onPlan }
            seen.dropLast(1).forEach { model ->
                assertFalse("month card before the trip card", model.card is HomeCard.Budget)
                assertFalse("Set a budget before the budget is read", model.card is HomeCard.NoBudget)
                assertFalse("first day before the entries are read", model.isFirstDay)
                assertTrue("empty Today before it is read", model.today == null || model.today.rows.isNotEmpty())
            }
            assertTrue(seen.last().card is HomeCard.RunningPlan)
            assertNotNull(seen.last().week)
        }
    }

    // REQ-UI-6 R3
    @Test
    fun open_onMyMonth_aRunningPlanNeverTakesTheCard() {
        val full = loadedInputs().copy(plans = listOf(testTrip()))
        listOf(full.copy(plans = null), full.copy(records = null)).forEach { first ->
            val seen = listOf(HomeInputs(), first, full).models()
            assertTrue(seen.none { it.card is HomeCard.RunningPlan || it.card is HomeCard.NoBudget })
            assertTrue(seen.last().card is HomeCard.Budget)
        }
    }

    @Test
    fun switchLabel() {
        val inputs = loadedInputs().copy(plans = listOf(testTrip()))
        val seen =
            List(3) { inputs }.models { step -> onPlan.copy(cardLabel = listOf(null, HOME_MONTH_LABEL, "bali")[step]) }
        assertEquals(
            listOf(HomeCard.RunningPlan::class, HomeCard.Budget::class, HomeCard.RunningPlan::class),
            seen.map { it.card::class },
        )
        assertEquals(1, seen.map { it.today }.distinct().size)
        assertEquals(1, seen.map { it.bills }.distinct().size)
    }

    @Test
    fun retry() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val seen = mutableListOf<HomeModel>()
            var read = ReadState<List<com.arduia.expense.domain.FinanceRecord>>()
            var attempt = 0
            val builder = HomeModelBuilder()

            fun show() {
                val retrying = isRetrying(attempt, listOf(read))
                val inputs = loadedInputs().copy(records = read.value, failed = read.failed, retrying = retrying)
                seen += builder.build(inputs, view)
            }
            show()
            flow<List<com.arduia.expense.domain.FinanceRecord>> { error("disk") }.asRead(0) { read.value }.collect {
                read = it
                show()
            }
            attempt = 1
            show()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    flow {
                        gate.await()
                        emit(loadedInputs().records.orEmpty())
                    }.asRead(1) { read.value }.collect {
                        read = it
                        show()
                    }
                }
            assertEquals(HomeCard.Error(retrying = true), seen.last().card)
            gate.complete(Unit)
            advanceUntilIdle()
            job.cancel()

            assertEquals(
                listOf(HomeCard.Loading, HomeCard.Error(false), HomeCard.Error(true)),
                seen.dropLast(1).map { it.card },
            )
            assertEquals(14_200, seen.last().left())
            assertTrue("bills still work while the month cannot be read", seen.all { it.bills?.size == 1 })
        }

    /** A Home with the real bill controller; every model it shows is recorded. */
    private class Harness(
        scope: TestScope,
        records: FinanceRecordRepository,
        view: HomeView,
    ) {
        val repo = GatedRepeatRuleRepository(loadedInputs().rules.orEmpty())
        val entries = MutableStateFlow(loadedInputs().records.orEmpty())
        val seen = mutableListOf<HomeModel>()
        val controller =
            HomeCaptureController(
                scope = scope,
                observeDueItems = ObserveDueItemsUseCase(repo) { epochDay(25) },
                skipDue = SkipDueUseCase(repo),
                undoSkip = UndoSkipUseCase(repo),
                markDueLogged = MarkDueLoggedUseCase(repo),
                deleteRecord = DeleteRecordUseCase(records, repo),
                deleteWithUndo = DeleteWithUndo(records, repo),
            ).also { it.start() }
        private val builder = HomeModelBuilder()
        private val job =
            scope.launch {
                combine(entries, repo.observeActive(), controller.settling) { list, rules, settling ->
                    builder.build(loadedInputs().copy(records = list, rules = rules), view.copy(settling = settling))
                }.collect { seen += it }
            }

        fun stop() = job.cancel()

        fun figures() = seen.map { ((it.card as HomeCard.Budget).safe as SafeToSpend.PerDay).leftCents }.distinct()
    }

    private fun TestScope.harness() = Harness(TestScope(UnconfinedTestDispatcher(testScheduler)), records, view)

    @Test
    fun logBill() =
        runTest {
            val home = harness()
            val gate = CompletableDeferred<Unit>()
            home.repo.saveGate = gate

            home.controller.startDueLog("rent")
            home.entries.value += testRecord("rent", 65_000)
            home.controller.finishDueLog(saved = true)
            advanceUntilIdle()
            assertEquals("the bill is counted once while it moves", listOf(14_200L), home.figures())
            assertEquals(
                listOf("rent"),
                home.seen
                    .last()
                    .bills!!
                    .map { it.ruleId },
            )

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(14_200L), home.figures())
            assertEquals(emptyList<HomeDueItem>(), home.seen.last().bills)
            assertEquals(124_801, (home.seen.last().card as HomeCard.Budget).spentCents)
            home.stop()
        }

    @Test
    fun logBill_whenItsDateCannotBeSaved_showsTheRealFiguresAgain() =
        runTest {
            val home = harness()
            home.repo.failWrites = true
            home.controller.startDueLog("rent")
            home.entries.value += testRecord("rent", 65_000)
            home.controller.finishDueLog(saved = true)
            advanceUntilIdle()

            assertEquals(HomeOutcome.LOG_FAILED, home.controller.outcome.value)
            assertEquals(SafeToSpend.BillsShort(50_800), (home.seen.last().card as HomeCard.Budget).safe)
            home.stop()
        }

    @Test
    fun skipBill() =
        runTest {
            val home = harness()
            home.repo.state.value += testRule("gym", epochDay(24), money(5_500), anchorDay = 24)
            advanceUntilIdle()
            home.seen.clear()

            home.controller.skip("gym", "Gym")
            advanceUntilIdle()
            home.controller.undoLastSkip()
            advanceUntilIdle()

            assertTrue(home.seen.none { it.bills.isNullOrEmpty() })
            val shown = home.seen.map { model -> model.bills!!.map { it.ruleId } }
            assertEquals(listOf(listOf("rent"), listOf("gym", "rent")), shown)
            assertEquals(listOf(14_200L, 8_700L), home.figures())
            home.stop()
        }

    @Test
    fun editToday() {
        val first = loadedInputs()
        val added = first.copy(records = first.records!! + testRecord("coffee", 350, at(25, hour = 13)))
        val seen = listOf(first, added, first, added).models()
        assertEquals(
            listOf(
                listOf("groceries"),
                listOf("coffee", "groceries"),
                listOf("groceries"),
                listOf("coffee", "groceries"),
            ),
            seen.map { model -> model.today!!.rows.map { it.id } },
        )
    }

    @Test
    fun weekKeepsToday() {
        val seen = List(3) { loadedInputs() }.models { step -> view.copy(weekOffset = -step) }
        assertEquals(1, seen.map { it.today }.distinct().size)
        assertEquals(1, seen.map { it.card }.distinct().size)
        assertEquals(3, seen.map { it.week!!.rangeLabel }.distinct().size)
    }

    @Test
    fun planEnds() {
        val running = loadedInputs().copy(plans = listOf(testTrip(), testTrip("wedding", "2022-05-28")))
        val oneClosed =
            running.copy(
                plans =
                    running.plans!!.map { plan ->
                        if (plan.id.value == "wedding") plan.copy(status = PlanStatus.CLOSED) else plan
                    },
            )
        val none = running.copy(plans = emptyList())
        val seen = listOf(running, oneClosed, none).models { onPlan.copy(cardLabel = "wedding") }
        assertEquals(listOf("wedding", "bali", HOME_MONTH_LABEL), seen.map { it.selectedLabel })
        assertTrue(seen.none { it.card is HomeCard.Loading })
    }

    // REQ-MORE-4 C15: one build uses one rule, so dates and figures always belong together.
    @Test
    fun calendarStartChanges() {
        val monday = loadedInputs()
        val other = monday.copy(calendarStart = CalendarStart(firstDayOfWeek = 7, monthDay = 15))
        val weeks = { step: Int -> view.copy(now = homeCalendar(if (step == 1) 7 else 1).apply { time = now.time }) }
        val seen = listOf(monday, other, monday).models(weeks)

        val shown = seen.map { it.card as HomeCard.Budget }
        assertEquals(listOf(59_801L, 1_420L, 59_801L), shown.map { it.spentCents })
        assertEquals(listOf(false, true, false), shown.map { it.period != null })
        assertEquals(listOf("May 23–29", "May 22–28", "May 23–29"), seen.map { it.week!!.rangeLabel })
        assertTrue(seen.none { it.week!!.days.all { day -> day.totalCents == 0L } })
    }
}
