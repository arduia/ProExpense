package com.arduia.expense.feature.reports.entry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.feature.reports.MadeReport
import com.arduia.expense.feature.reports.ObserveReportInputs
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.feature.reports.ReportsSource
import com.arduia.expense.feature.reports.ui.ReportsFlow
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.feature.reports.words.look
import com.arduia.expense.ui.design.LocalCalendarStart
import kotlinx.coroutines.flow.map
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.core.Koin

/** The screens a report leads to; the app shell owns them all. */
class ReportsLinks(
    val onBack: () -> Unit = {},
    val onOpenEntry: (recordId: String) -> Unit = {},
    val onOpenPerson: (personKey: String) -> Unit = {},
    val onOpenPeople: () -> Unit = {},
    val onOpenFromSplits: () -> Unit = {},
    val onOpenSharedBills: () -> Unit = {},
    val onOpenPlan: (planId: String) -> Unit = {},
    val onOpenBudget: () -> Unit = {},
    val onLogFirst: () -> Unit = {},
    /** A file is ready to be saved or sent; it now belongs to the shell. */
    val onReportMade: (MadeReport) -> Unit = {},
    /** The month-ready reminder belongs to the app's notifications; null hides its switch. */
    val isMonthReadyOn: Boolean? = null,
    val onMonthReady: (Boolean) -> Unit = {},
)

interface ReportsFeatureEntry {
    /** Hoisted above the route, so an entry opened from the page returns to the page as it was. */
    @Composable
    fun rememberReportsSession(): ReportsSession

    @Composable
    fun ReportsFlow(
        session: ReportsSession,
        links: ReportsLinks,
        /** True once the screen rests in place; the report is read from then on. */
        isArrived: Boolean,
        modifier: Modifier = Modifier,
    )
}

internal class ReportsFeatureEntryImpl : ReportsFeatureEntry {
    @Composable
    override fun rememberReportsSession(): ReportsSession {
        val scope = rememberCoroutineScope()
        val koin = getKoin()
        val choices: ReportChoicesStore = koinInject()
        val begin = { place: List<String> ->
            ReportsSession(
                scope = scope,
                source = { koin.reportsSource() },
                categories = { koin.get<CategoryRepository>().observeAll().map { it.look() } },
                choices = choices,
                maker = { koin.get() },
                place = ReportsPlaceWords.restore(place),
            )
        }
        return rememberSaveable(
            saver = listSaver(save = { ReportsPlaceWords.save(it.place()) }, restore = { begin(it) }),
        ) { begin(emptyList()) }
    }

    private fun Koin.reportsSource(): ReportsSource {
        val observe: ObserveReportInputs = get()
        return ReportsSource(inputs = observe::invoke, refresh = observe::refresh)
    }

    @Composable
    override fun ReportsFlow(
        session: ReportsSession,
        links: ReportsLinks,
        isArrived: Boolean,
        modifier: Modifier,
    ) {
        val calendarStart = LocalCalendarStart.current
        val visit = remember(session, session.visits) { session.visit(calendarStart) }
        val holder = visit.holder
        val state by holder.state.collectAsState()
        val categories by visit.categories.collectAsState()
        LaunchedEffect(holder, isArrived) { if (isArrived) holder.start() }
        LaunchedEffect(holder, calendarStart) { holder.calendarStartChanged(calendarStart) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { holder.resume() }
        ReportsFlow(
            state = state,
            setup = ReportsPageSetup(categories ?: ReportCategoryLook(), links.isMonthReadyOn),
            holder = holder,
            download = visit.download,
            links = links,
            modifier = modifier,
        )
    }
}

object ReportsFeatureUi : ReportsFeatureEntry by ReportsFeatureEntryImpl()
