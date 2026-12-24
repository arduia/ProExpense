package com.arduia.expense.feature.reports.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportsPage
import com.arduia.expense.feature.reports.ReportsStateHolder
import com.arduia.expense.feature.reports.ReportsUiState
import com.arduia.expense.feature.reports.entry.ReportsLinks
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportTarget
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition

/** The page, the lists behind its figures and the Choose dates sheet, as one place with one way back. */
@Composable
fun ReportsFlow(
    state: ReportsUiState,
    setup: ReportsPageSetup,
    holder: ReportsStateHolder,
    links: ReportsLinks,
    modifier: Modifier = Modifier,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val onEvent: (ReportEvent) -> Unit = { event ->
        when (event) {
            ReportEvent.Back -> if (!holder.stepBack()) links.onBack()
            ReportEvent.ChooseDates -> isChoosing = state.page != null
            ReportEvent.Download, is ReportEvent.MonthReady -> Unit
            ReportEvent.Retry -> holder.retry()
            ReportEvent.LogFirst -> links.onLogFirst()
            is ReportEvent.Chip -> holder.show(event.chip)
            is ReportEvent.Step -> holder.step(event.direction)
            is ReportEvent.Tab -> holder.chooseTab(event.tab)
            is ReportEvent.Day -> holder.chooseDay(event.day)
            is ReportEvent.Open -> holder.open(event.target, links)
        }
    }
    BackHandler { onEvent(ReportEvent.Back) }
    ReportsFlowContent(
        state = state,
        setup = setup,
        isChoosing = isChoosing,
        onChosen = { period ->
            isChoosing = false
            if (period != null) holder.show(period)
        },
        onEvent = onEvent,
        modifier = modifier,
    )
}

private fun ReportsStateHolder.open(
    target: ReportTarget,
    links: ReportsLinks,
) {
    when (target) {
        is ReportTarget.Figure -> {
            val category = target.figure as? ReportFigure.Category
            if (category != null && state.value.figure == ReportFigure.Categories) {
                openCategoryFromList(category.key)
            } else {
                open(target.figure)
            }
        }
        is ReportTarget.Day -> chooseDay(target.day)
        is ReportTarget.Dates -> show(target.period)
        is ReportTarget.Entry -> links.onOpenEntry(target.recordId)
        is ReportTarget.Person -> links.onOpenPerson(target.key)
        is ReportTarget.Plan -> links.onOpenPlan(target.id)
        ReportTarget.SharedBills -> links.onOpenSharedBills()
        ReportTarget.People -> links.onOpenPeople()
        ReportTarget.Budget -> links.onOpenBudget()
    }
}

private val ReportFigure?.depth: Int
    get() =
        when (this) {
            null -> 0
            is ReportFigure.Category -> 2
            else -> 1
        }

/** [onChosen] with null closes the sheet and keeps the dates. */
@Composable
fun ReportsFlowContent(
    state: ReportsUiState,
    setup: ReportsPageSetup,
    isChoosing: Boolean,
    onChosen: (ReportPeriod?) -> Unit,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val scroll = rememberScrollState()
    val page = state.page
    val shown = if (page == null) null else state.figure
    Box(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = shown,
            transitionSpec = { motion.stepTransition(initialState.depth, targetState.depth, reduceMotion, rtl) },
            label = "reportsStep",
        ) { figure ->
            if (figure == null || page == null) {
                ReportsPageContent(state, setup, onEvent, scroll = scroll)
            } else {
                val words = rememberReportWords(page.report.today, page.report.homeCurrency, setup.categories)
                ReportEntriesScreen(figure, page.report, words, onEvent)
            }
        }
        if (page != null) ChooseDatesHost(page, setup, isChoosing, onChosen)
    }
}

@Composable
private fun ChooseDatesHost(
    page: ReportsPage,
    setup: ReportsPageSetup,
    isOpen: Boolean,
    onChosen: (ReportPeriod?) -> Unit,
) {
    ProBottomSheetHost(
        visible = isOpen,
        title = stringResource(R.string.reports_choose_dates),
        onClose = { onChosen(null) },
        allowTall = true,
    ) {
        val report = page.report
        ChooseDatesContent(
            shown = report.period,
            dates = page.dates,
            words = rememberReportWords(report.today, report.homeCurrency, setup.categories),
            firstDayOfWeek = setup.firstDayOfWeek,
            onShow = onChosen,
        )
    }
}

@Preview(name = "Reports flow — page", widthDp = 360, heightDp = 1040)
@Composable
private fun ReportsFlowPagePreview() = FlowPreview(ReportSample.state())

@Preview(name = "Reports flow — list behind a figure", widthDp = 360, heightDp = 800)
@Composable
private fun ReportsFlowFigurePreview() = FlowPreview(ReportSample.state().copy(figure = ReportFigure.MoneyIn))

@Preview(name = "Reports flow — choosing dates", widthDp = 360, heightDp = 800)
@Composable
private fun ReportsFlowDatesPreview() = FlowPreview(ReportSample.state(), isChoosing = true)

@Composable
private fun FlowPreview(
    state: ReportsUiState,
    isChoosing: Boolean = false,
) {
    ProExpenseTheme { ReportsFlowContent(state, ReportsPageSetup(), isChoosing, {}, {}) }
}
