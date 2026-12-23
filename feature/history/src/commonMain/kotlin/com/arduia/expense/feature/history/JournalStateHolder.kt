package com.arduia.expense.feature.history

import com.arduia.expense.data.RecentSearchRepository
import com.arduia.expense.domain.FinanceRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * The Journal's state (REQ-HIS-2): the shown week or range, its filter, the chosen day and search.
 * What the user asks for next lives in [wanted]; the screen keeps the last complete content until the
 * new one is read, so nothing is ever blanked, half-updated or called empty while loading.
 */
class JournalStateHolder(
    private val scope: CoroutineScope,
    private val loader: JournalLoader,
    private val recentSearches: RecentSearchRepository,
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
) {
    private val _state = MutableStateFlow(JournalUiState(today = today()))
    val state: StateFlow<JournalUiState> = _state.asStateFlow()

    val recents: Flow<List<String>> = recentSearches.observe()

    /** Category names as shown, so a search can match them; they are localised and not stored. */
    var categoryLabels: Map<String, String> = emptyMap()

    private var wanted: Request = Request.Week(JournalWeek.weekStart(today()), day = null, filter = JournalFilter())
    private var loadJob: Job? = null
    private var searchJob: Job? = null
    private var moreJob: Job? = null

    /** Reads the current week and then again after every change [signals] reports beyond their first value. */
    fun start(vararg signals: Flow<*>) {
        refresh()
        scope.launch { merge(*signals.map { it.drop(1) }.toTypedArray()).collect { refresh() } }
    }

    fun refresh() {
        load(wanted)
        _state.value.search
            ?.results
            ?.let { shown -> runSearch(shown.query, debounce = false, atLeast = shown.days.recordCount()) }
    }

    /** The screen is in front again: a new calendar day moves the current week on, any other choice stays. */
    fun resume() {
        val before = _state.value.today
        if (today() == before) return
        val shown = wanted
        val wasCurrentWeek =
            shown is Request.Week && shown.day == null && shown.weekStart == JournalWeek.weekStart(before)
        if (wasCurrentWeek) showThisWeek() else load(shown)
    }

    fun stepWeek(direction: Int) {
        val from = (wanted as? Request.Week)?.weekStart ?: return
        val to = JournalWeek.stepWeek(from, direction, today())
        if (to != from) load(Request.Week(to, day = null, filter = wanted.filter))
    }

    fun showThisWeek() = showWeekOf(today())

    fun showWeekOf(date: LocalDate) = load(Request.Week(JournalWeek.weekStart(date), day = null, filter = wanted.filter))

    /** Opens the week of [day] with that day chosen, unfiltered: the caller promised everything on it. */
    fun showDay(day: LocalDate) = load(Request.Week(JournalWeek.weekStart(day), day, JournalFilter()))

    fun showEntry(record: FinanceRecord) {
        val date = JournalDates.dateOf(record.recordedAtEpochMillis, zone)
        load(Request.Week(JournalWeek.weekStart(date), day = null, filter = JournalFilter()))
    }

    /** Choosing the chosen day again shows the whole week; the week is already loaded, so nothing waits. */
    fun selectDay(day: LocalDate) {
        val week = _state.value.content as? JournalContent.Week ?: return
        val chosen = day.takeIf { it != _state.value.selectedDay }
        loadJob?.cancel()
        wanted = Request.Week(week.weekStart, chosen, week.filter)
        _state.update { it.copy(selectedDay = chosen) }
    }

    fun applyFilter(filter: JournalFilter) = load(wanted.withFilter(filter))

    fun applyRange(
        start: LocalDate,
        end: LocalDate,
    ) = load(
        if (start == end) {
            Request.Week(JournalWeek.weekStart(start), start, wanted.filter)
        } else {
            Request.Range(start, end, wanted.filter)
        },
    )

    fun clearRange() = showWeekOf((wanted as? Request.Range)?.end?.let { minOf(it, today()) } ?: today())

    /** Back from a day or range lands on its week; false when there was nothing to step back from. */
    fun stepBack(): Boolean =
        when {
            wanted is Request.Range -> true.also { clearRange() }
            _state.value.selectedDay != null -> true.also { _state.value.selectedDay?.let(::selectDay) }
            else -> false
        }

    /** The filter and search belong to one visit of the tab (Q3). */
    fun leave() {
        closeSearch()
        if (wanted.filter.isActive) applyFilter(JournalFilter())
    }

    /** How many entries [filter] would show here, for the filter sheet's button; null when it can't be read. */
    suspend fun countWith(filter: JournalFilter): Int? =
        try {
            loader.count(filter, wanted.span)
        } catch (_: JournalReadException) {
            null
        }

    fun loadMore() {
        val current = _state.value
        val results = current.search?.results
        val range = current.content as? JournalContent.Range
        val more: (suspend () -> Unit)? =
            when {
                results != null ->
                    if (results.endReached) {
                        null
                    } else {
                        ({ search(results.query, results.days.nextSize()) })
                    }
                range != null && !range.endReached ->
                    (
                        {
                            val next = loader.range(range.start, range.end, range.filter, range.days.nextSize())
                            _state.update { if (it.content === range) it.copy(content = next) else it }
                        }
                    )
                else -> null
            }
        if (more == null || moreJob?.isActive == true) return
        moreJob =
            scope.launch {
                _state.update { it.copy(isLoadingMore = true) }
                try {
                    more()
                } catch (_: JournalReadException) {
                    _state.update { it.copy(reloadFailed = true) }
                } finally {
                    _state.update { it.copy(isLoadingMore = false) }
                }
            }
    }

    fun openSearch() = _state.update { if (it.search == null) it.copy(search = JournalSearch()) else it }

    fun closeSearch() {
        searchJob?.cancel()
        _state.update { it.copy(search = null) }
    }

    fun search(text: String) {
        val open = _state.value.search ?: return
        searchJob?.cancel()
        if (text.isBlank()) {
            _state.update { it.copy(search = JournalSearch(query = text)) }
        } else {
            _state.update { it.copy(search = open.copy(query = text, failed = false)) }
            if (!_state.value.search!!.isSettled) runSearch(text, debounce = true)
        }
    }

    fun retry() {
        val search = _state.value.search
        if (search != null && search.failed) runSearch(search.query, debounce = false) else refresh()
    }

    /** A search counts as made once its result is opened or the keyboard's search key is pressed. */
    fun rememberSearch() {
        val term =
            _state.value.search
                ?.query
                ?.trim()
                .orEmpty()
        if (term.isNotEmpty()) scope.launch { recentSearches.remember(term) }
    }

    fun removeRecent(term: String) {
        scope.launch { recentSearches.remove(term) }
    }

    fun clearRecents() {
        scope.launch { recentSearches.clear() }
    }

    fun messageShown() = _state.update { it.copy(reloadFailed = false) }

    private fun runSearch(
        text: String,
        debounce: Boolean,
        atLeast: Int = 0,
    ) {
        searchJob?.cancel()
        searchJob =
            scope.launch {
                if (debounce) delay(SEARCH_DEBOUNCE_MILLIS)
                try {
                    search(text, atLeast)
                } catch (_: JournalReadException) {
                    _state.update { state ->
                        val failed = state.search?.copy(failed = state.search.results == null)
                        state.copy(search = failed, reloadFailed = failed?.failed == false)
                    }
                }
            }
    }

    private suspend fun search(
        text: String,
        atLeast: Int,
    ) {
        val results = loader.search(text, categoryLabels, (wanted as? Request.Range)?.span, atLeast)
        _state.update { state -> state.copy(search = state.search?.copy(results = results, failed = false)) }
    }

    private fun load(request: Request) {
        wanted = request
        loadJob?.cancel()
        moreJob?.cancel()
        loadJob =
            scope.launch {
                try {
                    val today = today()
                    val shown = _state.value.content
                    val content =
                        when (request) {
                            is Request.Week -> loader.week(request.weekStart, request.filter, today)
                            is Request.Range ->
                                with(request) { loader.range(start, end, filter, shown.rowsAlreadyShown(this)) }
                        }
                    val currencies = loader.currencies()
                    val hasUncategorized = loader.hasUncategorized()
                    _state.update {
                        it.copy(
                            today = today,
                            content = content,
                            selectedDay = (request as? Request.Week)?.day,
                            loadFailed = false,
                            reloadFailed = false,
                            currencies = currencies,
                            hasUncategorized = hasUncategorized,
                        )
                    }
                } catch (_: JournalReadException) {
                    keepShown()
                }
            }
    }

    /** A failed read keeps what is on screen, and later refreshes ask for that again. */
    private fun keepShown() {
        val shown = _state.value
        when (val content = shown.content) {
            null -> _state.update { it.copy(loadFailed = true) }
            else -> {
                wanted =
                    when (content) {
                        is JournalContent.Week -> Request.Week(content.weekStart, shown.selectedDay, content.filter)
                        is JournalContent.Range -> Request.Range(content.start, content.end, content.filter)
                    }
                _state.update { it.copy(reloadFailed = true) }
            }
        }
    }

    private fun today(): LocalDate = JournalDates.dateOf(clock.now().toEpochMilliseconds(), zone)

    private sealed interface Request {
        val filter: JournalFilter
        val span: ClosedRange<LocalDate>

        fun withFilter(filter: JournalFilter): Request

        data class Week(
            val weekStart: LocalDate,
            val day: LocalDate?,
            override val filter: JournalFilter,
        ) : Request {
            override val span get() = weekStart..JournalLoader.weekEnd(weekStart)

            override fun withFilter(filter: JournalFilter) = copy(filter = filter)
        }

        data class Range(
            val start: LocalDate,
            val end: LocalDate,
            override val filter: JournalFilter,
        ) : Request {
            override val span get() = start..end

            override fun withFilter(filter: JournalFilter) = copy(filter = filter)
        }
    }

    private fun JournalContent?.rowsAlreadyShown(request: Request.Range): Int =
        if (this is JournalContent.Range && start..end == request.span && filter == request.filter) {
            days.recordCount()
        } else {
            0
        }

    companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 250L
    }
}

private fun List<JournalDay>.recordCount(): Int = sumOf { day -> day.entries.count { it is JournalEntry.Record } }

private fun List<JournalDay>.nextSize(): Int = recordCount() + JournalLoader.PAGE_SIZE
