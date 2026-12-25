package com.arduia.expense.feature.history.ui

import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.ui.preview.JournalDayUi
import com.arduia.expense.feature.history.ui.preview.JournalFilterUi
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.ProTransactionRowModel
import kotlinx.datetime.LocalDate

/** The shown week and its card. [centre] is ahead of [weekStart] while its week is read; so [total] is of [weekStart]. */
data class JournalWeekUi(
    val weekStart: LocalDate,
    val centre: LocalDate,
    val today: LocalDate,
    val selectedDay: LocalDate? = null,
    val total: String? = null,
    val daysWithEntries: Set<LocalDate> = emptySet(),
    /** Grows when a failed read sends [centre] back. */
    val centreReturns: Int = 0,
)

data class JournalRangeUi(
    val label: String,
    val total: String,
    val entryCount: Int,
)

data class JournalPreviousWeekUi(
    val dates: String,
    val entryCount: Int,
    val total: String,
)

/** Why the list has no rows. Only ever derived from settled content. */
sealed interface JournalNotice {
    data object FirstUse : JournalNotice

    data object Failed : JournalNotice

    data class EmptyDay(
        val day: LocalDate,
        val label: String,
        val filtered: Boolean,
    ) : JournalNotice

    /**
     * [latest] is the last earlier entry (or match, when [filtered]); null when nothing is earlier.
     * [lastDay] is the day an entry added from here falls on.
     */
    data class EmptyWeek(
        val latest: String?,
        val lastDay: LocalDate,
        val filtered: Boolean,
    ) : JournalNotice

    data class EmptyRange(
        val filtered: Boolean,
    ) : JournalNotice
}

data class JournalListUi(
    val eyebrow: String? = null,
    /** Null while a date range is shown instead. */
    val week: JournalWeekUi? = null,
    val range: JournalRangeUi? = null,
    /** Category chips, in their usual order. */
    val categories: List<JournalFilterUi> = emptyList(),
    val filter: JournalFilter = JournalFilter(),
    val days: List<JournalDayUi> = emptyList(),
    val previousWeek: JournalPreviousWeekUi? = null,
    val notice: JournalNotice? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
)

data class JournalSearchResultsUi(
    val query: String,
    val entryCount: Int,
    val total: String,
    val days: List<JournalDayUi>,
)

data class JournalSearchUi(
    val query: String = "",
    val recents: List<String> = emptyList(),
    val categories: List<JournalFilterUi> = emptyList(),
    /** The last finished search; it stays while the next one runs. */
    val results: JournalSearchResultsUi? = null,
    val failed: Boolean = false,
    /** Set while a date range narrows the search. */
    val rangeLabel: String? = null,
    val isLoadingMore: Boolean = false,
)

data class JournalFlowUi(
    val list: JournalListUi = JournalListUi(),
    /** Null while search is closed. */
    val search: JournalSearchUi? = null,
    val currencies: List<String> = emptyList(),
    val range: DateSpan? = null,
    val reloadFailed: Boolean = false,
    /** Whether back first returns from a chosen day or range to its week. */
    val canStepBack: Boolean = false,
)

/** What a row offers beyond opening it. Only plain entries swipe; splits and loans open their own feature. */
class JournalRowActions(
    val onOpen: (ProTransactionRowModel) -> Unit = {},
    val onQuickNote: (ProTransactionRowModel) -> Unit = {},
    val onLogAgain: (String) -> Unit = {},
    val onEdit: (String) -> Unit = {},
    val onDelete: (ProTransactionRowModel) -> Unit = {},
)

class JournalListActions(
    val onSearch: () -> Unit = {},
    val onDates: () -> Unit = {},
    val onFilter: () -> Unit = {},
    /** A chip was tapped; null is "All". */
    val onCategory: (String?) -> Unit = {},
    val onClearFilter: () -> Unit = {},
    val onClearRange: () -> Unit = {},
    /** This day was brought to the middle of the day spinner. */
    val onDay: (LocalDate) -> Unit = {},
    /** The day in the middle was tapped. */
    val onToggleWeek: () -> Unit = {},
    val onWeekShift: (Int) -> Unit = {},
    val onThisWeek: () -> Unit = {},
    val onGoToLatest: () -> Unit = {},
    val onAddForDay: (LocalDate) -> Unit = {},
    val onHoldDay: (LocalDate) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
)

class JournalSearchActions(
    val onQuery: (String) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onRemoveRecent: (String) -> Unit = {},
    val onClearRecents: () -> Unit = {},
    val onAllDates: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
)
