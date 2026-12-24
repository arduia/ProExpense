package com.arduia.expense.feature.reports.entry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.feature.reports.ObserveReportInputs
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.feature.reports.ReportsSource
import com.arduia.expense.feature.reports.ui.ReportsFlow
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.ui.design.regionFirstDayOfWeek
import kotlinx.coroutines.flow.collect
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.core.Koin

/** The screens a report leads to; the app shell owns them all. */
class ReportsLinks(
    val onBack: () -> Unit = {},
    val onOpenEntry: (recordId: String) -> Unit = {},
    val onOpenPerson: (personKey: String) -> Unit = {},
    val onOpenPeople: () -> Unit = {},
    val onOpenSharedBills: () -> Unit = {},
    val onOpenPlan: (planId: String) -> Unit = {},
    val onOpenBudget: () -> Unit = {},
    val onLogFirst: () -> Unit = {},
)

interface ReportsFeatureEntry {
    /** Hoisted above the route, so an entry opened from the page returns to the page as it was. */
    @Composable
    fun rememberReportsSession(): ReportsSession

    @Composable
    fun ReportsFlow(
        session: ReportsSession,
        links: ReportsLinks,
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
            ReportsSession(scope, { koin.reportsSource() }, choices, ReportsPlaceWords.restore(place))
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
        modifier: Modifier,
    ) {
        val firstDayOfWeek = remember { regionFirstDayOfWeek() }
        val holder = remember(session) { session.holder(firstDayOfWeek) }
        val state by holder.state.collectAsState()
        val categories: CategoryRepository = koinInject()
        val look by produceState<ReportCategoryLook?>(null) {
            categories.observeAll().collect { all ->
                value =
                    ReportCategoryLook(
                        names = all.associate { it.id.value to it.name },
                        iconIds = all.associate { it.id.value to it.iconId },
                        colorIds = all.associate { it.id.value to it.colorId },
                    )
            }
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { holder.resume() }
        ReportsFlow(
            // Names and figures appear together, never a category's id first.
            state = if (look == null) state.copy(page = null) else state,
            setup = ReportsPageSetup(look ?: ReportCategoryLook(), firstDayOfWeek),
            holder = holder,
            download = remember(session) { session.download(firstDayOfWeek) },
            links = links,
            modifier = modifier,
        )
    }
}

object ReportsFeatureUi : ReportsFeatureEntry by ReportsFeatureEntryImpl()
