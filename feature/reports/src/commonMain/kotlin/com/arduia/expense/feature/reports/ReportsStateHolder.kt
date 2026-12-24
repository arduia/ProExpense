package com.arduia.expense.feature.reports

import com.arduia.expense.data.Result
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
    /** Still nothing to show after a moment: only now is the loading shape worth a flash. */
    val isLoading: Boolean = false,
    val hasFailed: Boolean = false,
    /** The quick choice waiting for the first page; afterwards the page's own [ReportsPage.chip] counts. */
    val waitingChip: ReportChip? = ReportChip.ThisMonth,
) {
    internal val isWaiting: Boolean get() = page == null && !isFirstUse && !hasFailed

    val chip: ReportChip? get() = if (page == null) waitingChip else page.chip
}

/** What is remembered while Android restarts the app. */
data class ReportsPlace(
    val period: ReportPeriod,
    val tab: ReportTab,
    val day: LocalDate?,
    val figure: ReportFigure?,
    /** Set when the dates are a quick choice: "This month" is still this month when it comes back a day later. */
    val chip: ReportChip? = null,
)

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
    private val firstDayOfWeek: Int,
    place: ReportsPlace? = null,
    firstTab: ReportTab = ReportTab.Spending,
    private val onTabChosen: (ReportTab) -> Unit = {},
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    private val _state =
        MutableStateFlow(
            ReportsUiState(
                tab = place?.tab ?: firstTab,
                selectedDay = place?.day,
                figure = place?.figure,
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
    private var hasReadStopped = false

    fun start() {
        readJob?.cancel()
        hasReadStopped = false
        readJob =
            scope.launch {
                launch {
                    delay(LOADING_AFTER_MILLIS)
                    _state.update { if (it.isWaiting) it.copy(isLoading = true) else it }
                }
                source.inputs().collect(::receive)
            }
    }

    fun retry() {
        _state.update { it.copy(hasFailed = false, isLoading = true) }
        start()
    }

    /** Back in front: the budget may have changed elsewhere, and "today" may have moved on. */
    fun resume() {
        if (hasReadStopped) {
            if (!_state.value.hasFailed) start()
        } else {
            source.refresh()
        }
    }

    fun show(period: ReportPeriod) {
        wantedChip = null
        wanted = period
        settle(day = null)
    }

    fun show(chip: ReportChip) {
        wantedChip = chip
        _state.update { it.copy(waitingChip = chip) }
        settle(day = null)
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
                _state.update { if (it.page == null) it.copy(hasFailed = true, isLoading = false) else it }
            }
            is Result.Success -> {
                _inputs.value = result.data
                settle(_state.value.selectedDay)
            }
        }
    }

    private fun settle(day: LocalDate?) {
        val from = _inputs.value ?: return
        val next = wantedChip?.periodFor(from.today, firstDayOfWeek) ?: wanted ?: ReportPeriod.month(from.today)
        wantedChip = ReportChip.entries.firstOrNull { it.periodFor(from.today, firstDayOfWeek) == next }
        wanted = next
        buildJob?.cancel()
        buildJob =
            scope.launch {
                val page = withContext(worker) { page(from, next) }
                _state.update {
                    it.copy(
                        page = page,
                        selectedDay = day?.takeIf { chosen -> chosen in next.start..next.end },
                        isFirstUse = from.isBlank,
                        isLoading = false,
                        hasFailed = false,
                    )
                }
            }
    }

    private suspend fun page(
        from: ReportInputs,
        period: ReportPeriod,
    ): ReportsPage {
        val dates = from.dates(firstDayOfWeek)
        return ReportsPage(
            report = source.build(from, period),
            dates = dates,
            chip = ReportChip.entries.firstOrNull { it.periodFor(from.today, firstDayOfWeek) == period },
            canGoBack = period.canGoBack(dates.allowed.start),
            canGoForward = period.canGoForward(from.today),
        )
    }

    companion object {
        const val LOADING_AFTER_MILLIS = 300L
    }
}
