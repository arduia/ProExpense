package com.arduia.expense.feature.history.entry

import android.content.res.Resources
import com.arduia.expense.feature.history.JournalContent
import com.arduia.expense.feature.history.JournalDay
import com.arduia.expense.feature.history.JournalEntry
import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.JournalSearch
import com.arduia.expense.feature.history.JournalUiState
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.JournalFlowUi
import com.arduia.expense.feature.history.ui.JournalLabels
import com.arduia.expense.feature.history.ui.JournalListUi
import com.arduia.expense.feature.history.ui.JournalNotice
import com.arduia.expense.feature.history.ui.JournalPreviousWeekUi
import com.arduia.expense.feature.history.ui.JournalRangeUi
import com.arduia.expense.feature.history.ui.JournalSearchResultsUi
import com.arduia.expense.feature.history.ui.JournalSearchUi
import com.arduia.expense.feature.history.ui.JournalWeekUi
import com.arduia.expense.feature.history.ui.preview.JournalDayUi
import com.arduia.expense.feature.history.ui.preview.JournalFilterUi
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DateRangeText
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.LocalDate

/** Turns the Journal's state into what the screen shows: labels, amounts and the message for an empty list. */
internal class JournalUiMapper(
    private val resources: Resources,
    private val labels: JournalLinkLabels,
    private val categories: List<JournalFilterUi>,
    private val currencySymbol: String,
) {
    fun map(
        state: JournalUiState,
        recents: List<String>,
    ): JournalFlowUi {
        val range = state.content as? JournalContent.Range
        val rangeLabel = range?.let { JournalLabels.span(it.start, it.end, state.today) }
        return JournalFlowUi(
            list = list(state, rangeLabel),
            search = state.search?.let { search(it, state, recents, rangeLabel) },
            currencies = state.currencies,
            range = range?.let { DateSpan(it.start, it.end) } ?: state.selectedDay?.let { DateSpan(it, it) },
            reloadFailed = state.reloadFailed,
            canStepBack = range != null || state.selectedDay != null,
        )
    }

    private fun list(
        state: JournalUiState,
        rangeLabel: String?,
    ): JournalListUi {
        val content = state.content
        val days = content?.days.orEmpty().filter { state.selectedDay == null || it.date == state.selectedDay }
        return JournalListUi(
            eyebrow = content?.let { eyebrow(it, state) },
            week = week(state),
            range =
                (content as? JournalContent.Range)?.let {
                    JournalRangeUi(rangeLabel.orEmpty(), money(it.totals.spentCents), it.totals.count)
                },
            categories = categories,
            filter = content?.filter ?: JournalFilter(),
            days = days.map { it.toUi(state.today) },
            previousWeek = previousWeek(state).takeIf { days.isNotEmpty() },
            notice = if (days.isEmpty()) notice(state) else null,
            isLoading = content == null && !state.loadFailed,
            isLoadingMore = state.isLoadingMore,
        )
    }

    private fun week(state: JournalUiState): JournalWeekUi? {
        if (state.content is JournalContent.Range) return null
        val week = state.content as? JournalContent.Week
        return JournalWeekUi(
            weekStart = week?.weekStart ?: JournalWeek.weekStart(state.today, state.calendarStart.firstDayOfWeek),
            centre = state.centre,
            today = state.today,
            selectedDay = state.selectedDay,
            total = week?.let { money(it.totals.spentCents) },
            daysWithEntries = week?.daysWithEntries.orEmpty(),
            centreReturns = state.centreReturns,
        )
    }

    private fun previousWeek(state: JournalUiState): JournalPreviousWeekUi? {
        val previous = (state.content as? JournalContent.Week)?.previousWeek
        if (previous == null || state.selectedDay != null) return null
        return JournalPreviousWeekUi(
            dates = JournalLabels.week(previous.weekStart, state.today),
            entryCount = previous.count,
            total = money(previous.spentCents),
        )
    }

    private fun notice(state: JournalUiState): JournalNotice? {
        val filtered = state.content?.filter?.isActive == true
        val day = state.selectedDay
        return when (val content = state.content) {
            null -> JournalNotice.Failed.takeIf { state.loadFailed }
            is JournalContent.Range -> JournalNotice.EmptyRange(filtered)
            is JournalContent.Week ->
                when {
                    content.isJournalEmpty -> JournalNotice.FirstUse
                    day != null -> JournalNotice.EmptyDay(day, JournalLabels.date(day, state.today), filtered)
                    else ->
                        JournalNotice.EmptyWeek(
                            latest = content.latestBefore?.let { JournalLabels.date(it, state.today) },
                            lastDay = minOf(JournalWeek.days(content.weekStart).last(), state.today),
                            filtered = filtered,
                        )
                }
        }
    }

    private fun eyebrow(
        content: JournalContent,
        state: JournalUiState,
    ): String {
        if (content is JournalContent.Week && content.isJournalEmpty) {
            return resources.getString(R.string.journal_first_use_eyebrow)
        }
        val text = if (content.filter.isActive) R.string.journal_month_filtered else R.string.journal_month_spent
        val month =
            if (state.calendarStart.isCalendarMonth) {
                JournalLabels.month(content.month.start, state.today)
            } else {
                DateRangeText(resources, resources.configuration.locales[0], state.today.year)
                    .monthDates(content.month, state.today)
            }
        return resources.getString(text, month, money(content.monthSpentCents))
    }

    private fun search(
        search: JournalSearch,
        state: JournalUiState,
        recents: List<String>,
        rangeLabel: String?,
    ) = JournalSearchUi(
        query = search.query,
        recents = recents,
        categories = categories,
        results =
            search.results?.let { results ->
                JournalSearchResultsUi(
                    query = results.query,
                    entryCount = results.totals.count,
                    total = money(results.totals.spentCents),
                    days = results.days.map { it.toUi(state.today) },
                )
            },
        failed = search.failed,
        rangeLabel = rangeLabel,
        isLoadingMore = state.isLoadingMore,
    )

    private fun JournalDay.toUi(today: LocalDate) =
        JournalDayUi(
            id = date.toString(),
            title = JournalLabels.dayTitle(date, today),
            total = money(spentCents),
            income = incomeCents.takeIf { it > 0 }?.let(::money),
            rows =
                entries.map { entry ->
                    when (entry) {
                        is JournalEntry.Record -> entry.record.toRowModel(labels)
                        is JournalEntry.Loan -> entry.loan.toLoanRowModel()
                    }
                },
        )

    private fun money(cents: Long): String = AmountInput.formatMoney(cents, currencySymbol)
}
