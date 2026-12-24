package com.arduia.expense.feature.reports.ui

import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.words.ReportTarget
import kotlinx.datetime.LocalDate

/** Everything a tap on the page can mean; the flow decides whether it stays here or opens another screen. */
sealed interface ReportEvent {
    data object Back : ReportEvent

    data object Download : ReportEvent

    data object ChooseDates : ReportEvent

    data object Retry : ReportEvent

    /** Cancel on the loading overlay. */
    data object StopPreparing : ReportEvent

    data object LogFirst : ReportEvent

    data class Chip(
        val chip: ReportChip,
    ) : ReportEvent

    /** Swiped: -1 earlier, 1 later. */
    data class Step(
        val direction: Int,
    ) : ReportEvent

    data class Tab(
        val tab: ReportTab,
    ) : ReportEvent

    /** Choosing the chosen day again leaves it. */
    data class Day(
        val day: LocalDate,
    ) : ReportEvent

    data class Open(
        val target: ReportTarget,
    ) : ReportEvent

    data class MonthReady(
        val on: Boolean,
    ) : ReportEvent
}
