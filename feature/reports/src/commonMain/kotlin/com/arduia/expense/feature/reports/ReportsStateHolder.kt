package com.arduia.expense.feature.reports

import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** One settled page. Everything in it belongs to the same dates and the same data. */
data class ReportsPage(
    val report: Report,
    val dates: ReportDates,
    /** The quick choice these dates equal, if any (R1). */
    val chip: ReportChip?,
    val canGoBack: Boolean,
    val canGoForward: Boolean,
)

data class ReportsUiState(
    val tab: ReportTab = ReportTab.Spending,
    /** Null until the first page has settled; afterwards the last settled one stays until the next is complete. */
    val page: ReportsPage? = null,
    val selectedDay: LocalDate? = null,
    val figure: ReportFigure? = null,
    /** The app holds nothing a report could show (C27). */
    val isFirstUse: Boolean = false,
    /** The first page is being prepared; true from the start, so the page is never blank. */
    val isLoading: Boolean = false,
    /** What the loading state names while there is no page. */
    val opening: PreparingDates? = null,
    /** What the overlay names while other dates are prepared; until it is gone, [page] holds the dates before. */
    val preparing: PreparingDates? = null,
    val hasFailed: Boolean = false,
    /** The quick choice waiting for the first page; afterwards the page's own [ReportsPage.chip] counts. */
    val waitingChip: ReportChip? = ReportChip.ThisMonth,
) {
    val chip: ReportChip? get() = if (page == null) waitingChip else page.chip
}

/** Dates that take a moment. A quick choice goes by its own name; with neither, the dates are not known yet. */
data class PreparingDates(
    val chip: ReportChip? = null,
    val period: ReportPeriod? = null,
)

/** What is remembered while Android restarts the app. */
data class ReportsPlace(
    val period: ReportPeriod,
    val tab: ReportTab,
    val day: LocalDate?,
    val figure: ReportFigure?,
    /** Set when the dates are a quick choice: "This month" is still this month when it comes back a day later. */
    val chip: ReportChip? = null,
)

private fun ReportsPlace?.opening() =
    if (this == null) PreparingDates(ReportChip.ThisMonth) else PreparingDates(chip, period.takeIf { chip == null })

/** Where the page gets its data; [refresh] asks again for what cannot be observed. */
class ReportsSource(
    val inputs: () -> Flow<Result<ReportInputs>>,
    val refresh: () -> Unit,
    val build: suspend (ReportInputs, ReportPeriod) -> Report = ReportBuilder::build,
)

/**
 * The Reports page's state (REQ-REP-2). What the user asks for next lives in [wanted]; the page keeps the
 * last settled one until the new one is complete, so new dates never stand over old figures and nothing is
 * called empty while it loads.
 */
class ReportsStateHolder(
    private val scope: CoroutineScope,
    private val source: ReportsSource,
    calendarStart: CalendarStart,
    place: ReportsPlace? = null,
    firstTab: ReportTab = ReportTab.Spending,
    private val onTabChosen: (ReportTab) -> Unit = {},
    /** What the first page also waits for, such as the categories' names. */
    private val firstPageNeeds: suspend () -> Unit = {},
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    var calendarStart: CalendarStart = calendarStart
        private set

    private val _state =
        MutableStateFlow(
            ReportsUiState(
                tab = place?.tab ?: firstTab,
                selectedDay = place?.day,
                figure = place?.figure,
                isLoading = true,
                opening = place.opening(),
                waitingChip = if (place == null) ReportChip.ThisMonth else place.chip,
            ),
        )
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    /** A quick choice moves on with today; dates chosen by hand stay what they are. */
    private var wantedChip: ReportChip? = if (place == null) ReportChip.ThisMonth else place.chip
    private var wanted: ReportPeriod? = place?.period
    private val _inputs = MutableStateFlow<ReportInputs?>(null)

    /** What the page is made of, for the builder that opens over it. */
    val inputs: Flow<ReportInputs> = _inputs.filterNotNull()
    private var readJob: Job? = null
    private var buildJob: Job? = null
    private var preparingJob: Job? = null

    /** The loading state is there from the first frame, before anything is read; it stays long enough to be seen. */
    private var shownJob: Job? = showForAMoment()
    private var hasStarted = false
    private var hasReadStopped = false

    /** Reading begins once the page is in place, so it never competes with the way in (REQ-UI-6 R12). */
    fun start() {
        if (hasStarted) return
        hasStarted = true
        read()
    }

    private fun read() {
        readJob?.cancel()
        buildJob?.cancel()
        hasReadStopped = false
        readJob = scope.launch { source.inputs().collect(::receive) }
    }

    fun retry() {
        _state.update {
            it.copy(
                hasFailed = false,
                isLoading = true,
                opening = PreparingDates(wantedChip, wanted.takeIf { wantedChip == null }),
            )
        }
        shownJob = showForAMoment()
        read()
    }

    private fun showForAMoment() = scope.launch { delay(SHOWN_MILLIS) }

    /** Back in front: the budget may have changed elsewhere, and "today" may have moved on. */
    fun resume() {
        when {
            !hasStarted -> Unit
            !hasReadStopped -> source.refresh()
            !_state.value.hasFailed -> read()
        }
    }

    /**
     * The user moved the start of the week or the month (REQ-MORE-4 C15). The page stays as it is, dates and
     * figures together, until the same place is complete under the new choice.
     */
    fun calendarStartChanged(to: CalendarStart) {
        if (to == calendarStart) return
        calendarStart = to
        settle(_state.value.selectedDay)
    }

    fun show(asked: ReportPeriod) {
        // A year's month is one of the calendar: under another first day it is a range of its own (REQ-MORE-4 R15).
        val isOtherMonth = asked.kind == ReportPeriodKind.Month && asked.monthStartsOn != calendarStart.monthDay
        val period = if (isOtherMonth) ReportPeriod.custom(asked.start, asked.end) else asked
        wantedChip = null
        wanted = period
        tellWhenSlow(PreparingDates(period = period))
        settle(day = null)
    }

    fun show(chip: ReportChip) {
        wantedChip = chip
        _state.update { it.copy(waitingChip = chip) }
        tellWhenSlow(PreparingDates(chip))
        settle(day = null)
    }

    /** Only for dates the user asked for: a change made elsewhere arrives without a sign. */
    private fun tellWhenSlow(dates: PreparingDates) {
        // Without a page the loading state is already there, or an error that only Try again leaves.
        if (_state.value.page == null) return
        preparingJob?.cancel()
        preparingJob =
            scope.launch {
                delay(PREPARING_AFTER_MILLIS)
                _state.update { it.copy(preparing = dates) }
                shownJob = showForAMoment()
            }
    }

    private fun stopTelling() {
        preparingJob?.cancel()
        shownJob?.cancel()
    }

    /** Leaves the dates being prepared for the ones still shown; false when nothing is shown yet. */
    fun stopPreparing(): Boolean {
        val page = _state.value.page ?: return false
        stopTelling()
        wantedChip = page.chip
        wanted = page.report.period
        _state.update { it.copy(preparing = null) }
        settle(_state.value.selectedDay)
        return true
    }

    fun step(direction: Int) {
        val page = _state.value.page ?: return
        val from = page.report.period
        when {
            direction < 0 && page.canGoBack -> show(from.previous())
            direction > 0 && page.canGoForward -> show(from.next())
        }
    }

    fun chooseTab(tab: ReportTab) {
        if (tab == _state.value.tab) return
        _state.update { it.copy(tab = tab, selectedDay = null) }
        onTabChosen(tab)
    }

    /** Choosing the chosen day again leaves it; a coming day does nothing. */
    fun chooseDay(day: LocalDate) {
        val report = _state.value.page?.report ?: return
        if (day > report.today) return
        _state.update { it.copy(selectedDay = day.takeIf { chosen -> chosen != it.selectedDay }) }
    }

    fun open(figure: ReportFigure) = _state.update { it.copy(figure = figure) }

    /** One step back inside the page; false when there is nothing to leave. */
    fun stepBack(): Boolean {
        val now = _state.value
        when {
            now.figure is ReportFigure.Category && isFromCategories -> open(ReportFigure.Categories)
            now.figure != null -> _state.update { it.copy(figure = null) }
            now.selectedDay != null -> _state.update { it.copy(selectedDay = null) }
            else -> return false
        }
        isFromCategories = false
        return true
    }

    /** From the list of all categories into one of them: Back returns to the list first. */
    fun openCategoryFromList(key: String) {
        isFromCategories = true
        open(ReportFigure.Category(key))
    }

    private var isFromCategories = false

    fun place(): ReportsPlace? =
        _state.value.page?.let {
            ReportsPlace(it.report.period, _state.value.tab, _state.value.selectedDay, _state.value.figure, it.chip)
        }

    private fun receive(result: Result<ReportInputs>) {
        when (result) {
            is Result.Error -> {
                hasReadStopped = true
                buildJob?.cancel()
                if (_state.value.page == null) {
                    buildJob =
                        scope.launch {
                            shownJob?.join()
                            _state.update { it.copy(hasFailed = true, isLoading = false, opening = null) }
                        }
                } else {
                    stopTelling()
                    _state.update { it.copy(preparing = null) }
                }
            }
            is Result.Success -> {
                _inputs.value = result.data
                settle(_state.value.selectedDay)
            }
        }
    }

    private fun settle(day: LocalDate?) {
        val from = _inputs.value ?: return
        val next =
            wantedChip?.periodFor(from.today, calendarStart)
                ?: wanted?.under(calendarStart, from.today)
                ?: ReportChip.ThisMonth.periodFor(from.today, calendarStart)
        wantedChip = ReportChip.entries.firstOrNull { it.periodFor(from.today, calendarStart) == next }
        wanted = next
        buildJob?.cancel()
        buildJob =
            scope.launch {
                val page = withContext(worker) { page(from, next) }
                preparingJob?.cancel()
                if (_state.value.page == null) firstPageNeeds()
                // Once shown, a loading sign stays long enough not to flicker.
                shownJob?.join()
                _state.update {
                    it.copy(
                        page = page,
                        selectedDay = day?.takeIf { chosen -> chosen in next.start..next.end },
                        isFirstUse = from.isBlank,
                        isLoading = false,
                        opening = null,
                        preparing = null,
                        hasFailed = false,
                    )
                }
            }
    }

    private suspend fun page(
        from: ReportInputs,
        period: ReportPeriod,
    ): ReportsPage {
        val dates = from.dates(calendarStart)
        return ReportsPage(
            report = source.build(from, period),
            dates = dates,
            chip = ReportChip.entries.firstOrNull { it.periodFor(from.today, calendarStart) == period },
            canGoBack = period.canGoBack(dates.allowed.start),
            canGoForward = period.canGoForward(from.today),
        )
    }

    companion object {
        /** Quicker than this feels instant, and a sign would only flicker. */
        const val PREPARING_AFTER_MILLIS = 100L
        const val SHOWN_MILLIS = 300L
    }
}
