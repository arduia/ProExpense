package com.arduia.expense.feature.reports.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.PreparingDates
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.feature.reports.ReportDownloadHolder
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportsPage
import com.arduia.expense.feature.reports.ReportsStateHolder
import com.arduia.expense.feature.reports.ReportsUiState
import com.arduia.expense.feature.reports.entry.ReportsLinks
import com.arduia.expense.feature.reports.ui.download.DownloadEvent
import com.arduia.expense.feature.reports.ui.download.DownloadHost
import com.arduia.expense.feature.reports.ui.download.DownloadSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportTarget
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProLoadingOverlay
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import com.arduia.expense.ui.theme.tabTransition

/** The page, the lists behind its figures and the Choose dates sheet, as one place with one way back. */
@Composable
fun ReportsFlow(
    state: ReportsUiState,
    setup: ReportsPageSetup,
    holder: ReportsStateHolder,
    download: ReportDownloadHolder,
    links: ReportsLinks,
    modifier: Modifier = Modifier,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val onEvent: (ReportEvent) -> Unit = { event ->
        when (event) {
            ReportEvent.Back -> holder.backOr(links.onBack)
            ReportEvent.ChooseDates -> isChoosing = state.page != null
            ReportEvent.Download -> state.page?.let { download.open(it.report.period) }
            ReportEvent.StopPreparing -> holder.stopPreparingOr(links.onBack)
            ReportEvent.LogFirst -> links.onLogFirst()
            is ReportEvent.MonthReady -> links.onMonthReady(event.on)
            is ReportEvent.Open -> holder.open(event.target, links)
            else -> holder.on(event)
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
    val builder by download.state.collectAsState()
    val appLanguage = currentAppLanguage()
    DownloadHost(
        state = builder,
        setup = DownloadSetup(appLanguage, setup.categories),
        onEvent = { event ->
            if (event is DownloadEvent.Make) {
                download.make(event.target, appLanguage.tag)
            } else {
                download.on(event, pagePeriod = state.page?.report?.period)
            }
        },
    )
    LaunchedEffect(builder?.made) {
        builder?.made?.let {
            download.taken()
            links.onReportMade(it)
        }
    }
    // Also when the app locks: the password must not wait behind the lock screen (R22).
    DisposableEffect(download) { onDispose { download.close() } }
}

@Composable
private fun currentAppLanguage(): AppLanguage = AppLanguage.fromTag(LocalConfiguration.current.locales[0].language)

private fun ReportDownloadHolder.on(
    event: DownloadEvent,
    pagePeriod: ReportPeriod?,
) {
    when (event) {
        DownloadEvent.Close -> close()
        DownloadEvent.ApplyDefaults -> pagePeriod?.let(::applyDefaults)
        is DownloadEvent.Options -> change(event.options)
        is DownloadEvent.Dates -> show(event.period)
        is DownloadEvent.Name -> name(event.name)
        is DownloadEvent.Password -> password(event.password)
        DownloadEvent.StopMaking -> stopMaking()
        DownloadEvent.FailureSeen -> failureSeen()
        is DownloadEvent.Make -> Unit
    }
}

/** Without a page there is nothing inside to leave, even when a list was restored. */
private fun ReportsStateHolder.backOr(leave: () -> Unit) {
    if (state.value.page == null || !stepBack()) leave()
}

/** Cancel on the loading overlay: back to the dates before, or out of Reports when there are none yet. */
private fun ReportsStateHolder.stopPreparingOr(leave: () -> Unit) {
    if (!stopPreparing()) leave()
}

/** What only changes the page itself. */
private fun ReportsStateHolder.on(event: ReportEvent) {
    when (event) {
        ReportEvent.Retry -> retry()
        is ReportEvent.Chip -> show(event.chip)
        is ReportEvent.Step -> step(event.direction)
        is ReportEvent.Tab -> chooseTab(event.tab)
        is ReportEvent.Day -> chooseDay(event.day)
        else -> Unit
    }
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
        ReportTarget.FromSplits -> links.onOpenFromSplits()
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
    val page = state.page
    Box(modifier.fillMaxSize()) {
        // The whole page takes the loading state's place at once; the one leaving keeps its own content.
        AnimatedContent(
            targetState = state.isOpening,
            transitionSpec = { motion.tabTransition() },
            label = "reportsOpening",
        ) { isOpening ->
            val own = rememberOwn(state) { it.isOpening == isOpening }
            if (isOpening) ReportsLoading(own.opening, onEvent) else ReportsSteps(own, setup, onEvent)
        }
        if (page != null) ChooseDatesHost(page, setup, isChoosing, onChosen)
        PreparingOverlay(state, setup) { onEvent(ReportEvent.StopPreparing) }
    }
}

private val ReportsUiState.isOpening get() = page == null && isLoading

/** The newest [state] that [isOwn], so content on its way out does not change. */
@Composable
private fun rememberOwn(
    state: ReportsUiState,
    isOwn: (ReportsUiState) -> Boolean,
): ReportsUiState {
    val last = remember { arrayOf(state) }
    if (isOwn(state)) last[0] = state
    return last[0]
}

/** The page and the lists behind its figures. */
@Composable
private fun ReportsSteps(
    state: ReportsUiState,
    setup: ReportsPageSetup,
    onEvent: (ReportEvent) -> Unit,
) {
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val scroll = rememberScrollState()
    val page = state.page
    AnimatedContent(
        targetState = if (page == null) null else state.figure,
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
}

/** While the calendar takes a moment: which dates are on their way, and Cancel (R26). */
@Composable
private fun PreparingOverlay(
    state: ReportsUiState,
    setup: ReportsPageSetup,
    onCancel: () -> Unit,
) {
    // Its words stay while it fades away.
    var last by remember { mutableStateOf(state.preparing) }
    if (state.preparing != null) last = state.preparing
    val chip = last?.chip
    val period = last?.period
    val report = state.page?.report
    ProLoadingOverlay(
        visible = state.preparing != null,
        title = stringResource(R.string.reports_loading),
        detail =
            when {
                chip != null -> stringResource(chip.label)
                period != null && report != null ->
                    rememberReportWords(report.today, report.homeCurrency, setup.categories).period(period)
                else -> null
            },
        cancelLabel = stringResource(R.string.reports_cancel),
        onCancel = onCancel,
    )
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

@Preview(name = "Reports flow — choosing a month from day 15", widthDp = 360, heightDp = 800)
@Composable
private fun ReportsFlowDatesFromDay15Preview() = FlowPreview(ReportSample.fromDay15(), isChoosing = true)

@Preview(name = "Reports flow — opening", widthDp = 360, heightDp = 800)
@Composable
private fun ReportsFlowOpeningPreview() {
    val dates = PreparingDates(ReportChip.ThisMonth)
    FlowPreview(ReportsUiState(isLoading = true, opening = dates))
}

@Preview(name = "Reports flow — other dates being prepared", widthDp = 360, heightDp = 1040)
@Composable
private fun ReportsFlowPreparingPreview() {
    val dates = PreparingDates(ReportChip.LastMonth)
    FlowPreview(ReportSample.state().copy(preparing = dates))
}

@Composable
private fun FlowPreview(
    state: ReportsUiState,
    isChoosing: Boolean = false,
) {
    ProExpenseTheme { ReportsFlowContent(state, ReportsPageSetup(), isChoosing, {}, {}) }
}
