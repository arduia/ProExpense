package com.arduia.expense.feature.history.entry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.RecentSearchRepository
import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.UNCATEGORIZED_CATEGORY_ID
import com.arduia.expense.feature.history.DeleteRecordUseCase
import com.arduia.expense.feature.history.HistoryRepository
import com.arduia.expense.feature.history.JournalContent
import com.arduia.expense.feature.history.JournalLoader
import com.arduia.expense.feature.history.JournalStateHolder
import com.arduia.expense.feature.history.UpdateRecordNoteUseCase
import com.arduia.expense.feature.history.ui.JournalFlow
import com.arduia.expense.feature.history.ui.JournalFlowActions
import com.arduia.expense.feature.history.ui.JournalRepeatControl
import com.arduia.expense.feature.history.ui.JournalSearchActions
import com.arduia.expense.feature.history.ui.RecordDetailActions
import com.arduia.expense.feature.history.ui.RecordDetailFlow
import com.arduia.expense.feature.history.ui.RecordDetailLoading
import com.arduia.expense.feature.history.ui.detailStateFor
import com.arduia.expense.feature.history.ui.preview.JournalFilterUi
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.expenseCategoryLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.koin.compose.koinInject

/**
 * Journal's shown week, filter and search. Opaque to callers — hold it via
 * [HistoryFeatureEntry.rememberJournalTabState] at a scope that survives tab switching (the app
 * shell), so reselecting the Journal tab resumes where the user left off instead of reloading.
 */
interface JournalTabState {
    /** Shows that day chosen in its week, the same as picking it in Journal's week card (REQ-HOME-2 R17). */
    fun showDay(
        year: Int,
        month: Int,
        dayOfMonth: Int,
    )

    /** Shows the week an entry belongs to, for one that is opened from outside the Journal. */
    fun showEntry(record: FinanceRecord)

    /** Back to the current week with no day chosen (REQ-HOME-2 R17, Q11). */
    fun showThisWeek()

    /** Opens search, for a shortcut outside the Journal; closing it shows the Journal's week. */
    fun openSearch()

    /** The user left the tab: its filter and search end with the visit (REQ-HIS-2 R7). */
    fun leave()
}

/** What a list row asks of the app shell. */
class JournalEntryActions(
    val onEdit: (recordId: String) -> Unit = {},
    val onLogAgain: (recordId: String) -> Unit = {},
    /** Deletes with Undo, or asks first when Undo could not repair it; [title] names the entry in the message. */
    val onDelete: (recordId: String, title: String) -> Unit = { _, _ -> },
)

interface HistoryFeatureEntry {
    /** The expense page while its record is still being read, so an opened link is never blank. */
    @Composable
    fun RecordLoading(
        onBack: () -> Unit,
        modifier: Modifier,
    )

    /** [calendarStart] is where the user's week and month start; the shown week follows a change of it. */
    @Composable
    fun rememberJournalTabState(calendarStart: CalendarStart): JournalTabState

    @Composable
    fun JournalTab(
        state: JournalTabState,
        selectedTab: HomeNavTab,
        onTabSelected: (HomeNavTab) -> Unit,
        onAddClick: () -> Unit,
        initialSelectedRowId: String?,
        entryActions: JournalEntryActions,
        categories: List<Category>,
        events: List<Plan>,
        loans: List<Loan>,
        sharedCosts: List<SharedCost>,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        onOpenLinkedEvent: (String) -> Unit = {},
        // Split/Loan-kind rows navigate straight to their own feature's detail screen instead of
        // the generic Journal Detail sheet — see ProRowKind.
        onOpenSplit: (String) -> Unit = {},
        onOpenLoan: (String) -> Unit = {},
        /** Add an entry on that day (REQ-UI-3 R3); month is 1–12. */
        onAddForDay: (year: Int, month: Int, dayOfMonth: Int) -> Unit = { _, _, _ -> },
        /** REQ-PRD-1 R4: Repeats on an expense's detail; null hides the row. */
        repeatControl: JournalRepeatControl? = null,
        partOfSlot: (@Composable (recordId: String) -> Unit)? = null,
        /** True for an expense that pays for a plan item: its note belongs to the item (REQ-HIS-3 R8). */
        isNoteLocked: (recordId: String) -> Boolean = { false },
    )

    /** One expense as its own screen, for any record Journal may or may not list (REQ-PLN-5 R13). */
    @Composable
    fun RecordDetail(
        record: FinanceRecord,
        categories: List<Category>,
        events: List<Plan>,
        onBack: () -> Unit,
        onEdit: () -> Unit,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        repeatControl: JournalRepeatControl? = null,
        partOfSlot: (@Composable () -> Unit)? = null,
        onLogAgain: () -> Unit = {},
        isNoteLocked: Boolean = false,
    )
}

internal class HistoryFeatureEntryImpl : HistoryFeatureEntry {
    @Composable
    override fun RecordLoading(
        onBack: () -> Unit,
        modifier: Modifier,
    ) = RecordDetailLoading(onBack, modifier)

    @Composable
    override fun RecordDetail(
        record: FinanceRecord,
        categories: List<Category>,
        events: List<Plan>,
        onBack: () -> Unit,
        onEdit: () -> Unit,
        modifier: Modifier,
        homeCurrencySymbol: String,
        repeatControl: JournalRepeatControl?,
        partOfSlot: (@Composable () -> Unit)?,
        onLogAgain: () -> Unit,
        isNoteLocked: Boolean,
    ) {
        val deleteRecord: DeleteRecordUseCase = koinInject()
        val updateNote: UpdateRecordNoteUseCase = koinInject()
        val scope = rememberCoroutineScope()
        val labels = remember(categories, events) { journalLinkLabels(categories, events) }
        RecordDetailFlow(
            state = detailStateFor(record.toRowModel(labels), labels.categoryNames),
            actions =
                RecordDetailActions(
                    onBack = onBack,
                    onEdit = onEdit,
                    onLogAgain = onLogAgain,
                    onSaveNote = { note, onResult ->
                        scope.launchToTheEnd(onResult) { updateNote(record.id.value, note) }
                    },
                    onDelete = { onResult -> scope.launchToTheEnd(onResult) { deleteRecord(record.id.value) } },
                ),
            noteEditable = !isNoteLocked,
            modifier = modifier,
            repeatControl = repeatControl,
            partOfSlot = partOfSlot,
        )
    }

    @Composable
    override fun rememberJournalTabState(calendarStart: CalendarStart): JournalTabState {
        val loader: JournalLoader = koinInject()
        val recentSearches: RecentSearchRepository = koinInject()
        val history: HistoryRepository = koinInject()
        val loans: LoanRepository = koinInject()
        val scope = rememberCoroutineScope()
        val state =
            remember {
                JournalTabStateImpl(
                    scope = scope,
                    holder = JournalStateHolder(scope, loader, recentSearches, calendarStart),
                    changes = listOf(history.observeChangeSignal(), loans.observeAll()),
                )
            }
        LaunchedEffect(state, calendarStart) { state.holder.calendarStartChanged(calendarStart) }
        return state
    }

    @Composable
    override fun JournalTab(
        state: JournalTabState,
        selectedTab: HomeNavTab,
        onTabSelected: (HomeNavTab) -> Unit,
        onAddClick: () -> Unit,
        initialSelectedRowId: String?,
        entryActions: JournalEntryActions,
        categories: List<Category>,
        events: List<Plan>,
        loans: List<Loan>,
        sharedCosts: List<SharedCost>,
        modifier: Modifier,
        homeCurrencySymbol: String,
        onOpenLinkedEvent: (String) -> Unit,
        onOpenSplit: (String) -> Unit,
        onOpenLoan: (String) -> Unit,
        onAddForDay: (year: Int, month: Int, dayOfMonth: Int) -> Unit,
        repeatControl: JournalRepeatControl?,
        partOfSlot: (@Composable (recordId: String) -> Unit)?,
        isNoteLocked: (recordId: String) -> Boolean,
    ) {
        state as JournalTabStateImpl
        val holder = state.holder
        val deleteRecord: DeleteRecordUseCase = koinInject()
        val updateNote: UpdateRecordNoteUseCase = koinInject()
        val history: HistoryRepository = koinInject()
        val records: FinanceRecordRepository = koinInject()
        val journal by holder.state.collectAsState()
        val recents by holder.recents.collectAsState(initial = emptyList())
        val revision by remember(history) { history.observeChangeSignal() }.collectAsState(initial = null)
        LaunchedEffect(state) { state.start() }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { holder.resume() }

        val labels =
            remember(categories, events, loans, sharedCosts) {
                journalLinkLabels(categories, events, loans, sharedCosts)
            }
        val categoryChoices =
            remember(categories, journal.hasUncategorized) { categoryChoices(categories, journal.hasUncategorized) }
        LaunchedEffect(categories) {
            holder.categoryLabels =
                categoryChoices(categories, withUncategorized = true).associate { it.id to it.label }
        }
        val resources = LocalContext.current.resources
        val configuration = LocalConfiguration.current
        val mapper =
            remember(configuration, labels, categoryChoices, homeCurrencySymbol) {
                JournalUiMapper(resources, labels, categoryChoices, homeCurrencySymbol)
            }
        val ui = remember(mapper, journal, recents) { mapper.map(journal, recents) }

        val addForDay: (LocalDate) -> Unit = { day -> onAddForDay(day.year, day.monthNumber, day.dayOfMonth) }
        JournalFlow(
            ui = ui,
            actions =
                JournalFlowActions(
                    onDay = holder::centreOn,
                    onToggleWeek = holder::toggleWeek,
                    onWeekShift = holder::stepWeek,
                    onThisWeek = holder::showThisWeek,
                    onGoToLatest = {
                        (journal.content as? JournalContent.Week)?.latestBefore?.let(holder::showWeekOf)
                    },
                    onStepBack = { holder.stepBack() },
                    onRange = { holder.applyRange(it.start, it.end) },
                    onFilter = holder::applyFilter,
                    countWith = holder::countWith,
                    onAddForDay = addForDay,
                    onHoldDay = { day ->
                        holder.centreOn(day)
                        addForDay(day)
                    },
                    onOpenSearch = holder::openSearch,
                    search = searchActions(holder),
                    onRetry = holder::retry,
                    onLoadMore = holder::loadMore,
                    onMessageShown = holder::messageShown,
                    onUpdateNote = { id, note -> state.scope.launch { updateNote(id, note) } },
                    onEdit = entryActions.onEdit,
                    onLogAgain = entryActions.onLogAgain,
                    onSwipeDelete = { row -> entryActions.onDelete(row.id, row.note) },
                    // The tab may be on its way out when an entry opened from Home is deleted.
                    onDelete = { id, onResult -> state.scope.launchToTheEnd(onResult) { deleteRecord(id) } },
                    onSaveNote = { id, note, onResult ->
                        state.scope.launchToTheEnd(onResult) { updateNote(id, note) }
                    },
                    onOpenLinkedEvent = onOpenLinkedEvent,
                    onOpenSplit = onOpenSplit,
                    onOpenLoan = onOpenLoan,
                ),
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            onAddClick = onAddClick,
            modifier = modifier,
            categoryNames = labels.categoryNames,
            initialSelectedRowId = initialSelectedRowId,
            rowFor = remember(records, labels) { { id -> records.rowFor(id, labels) } },
            revision = revision,
            repeatControl = repeatControl,
            partOfSlot = partOfSlot,
            isNoteLocked = isNoteLocked,
        )
    }
}

/** A save or delete that has begun is finished even when its page goes away, by back or by rotation. */
private fun CoroutineScope.launchToTheEnd(
    onResult: (Boolean) -> Unit,
    write: suspend () -> Result<Unit>,
) {
    launch { onResult(withContext(NonCancellable) { write() } is Result.Success) }
}

private fun searchActions(holder: JournalStateHolder) =
    JournalSearchActions(
        onQuery = holder::search,
        onSubmit = holder::rememberSearch,
        onCancel = holder::closeSearch,
        onRemoveRecent = holder::removeRecent,
        onClearRecents = holder::clearRecents,
        onAllDates = {
            holder.clearRange()
            holder.refresh()
        },
        onRetry = holder::retry,
        onLoadMore = holder::loadMore,
    )

private suspend fun FinanceRecordRepository.rowFor(
    recordId: String,
    labels: JournalLinkLabels,
) = (getById(RecordId(recordId)) as? Result.Success)?.data?.toRowModel(labels)

/** Uncategorized is never seeded as a real category (US-CAT-3), so it is offered only while it holds entries. */
private fun categoryChoices(
    categories: List<Category>,
    withUncategorized: Boolean,
): List<JournalFilterUi> =
    categories.sortedBy { it.sortOrder }.map { JournalFilterUi(it.id.value, it.name) } +
        listOfNotNull(
            JournalFilterUi(UNCATEGORIZED_CATEGORY_ID, expenseCategoryLabel(UNCATEGORIZED_CATEGORY_ID))
                .takeIf { withUncategorized },
        )

object HistoryFeatureUi : HistoryFeatureEntry by HistoryFeatureEntryImpl()

/** Lives above the tab-scoped composition, so the shown week survives switching tabs and back. */
private class JournalTabStateImpl(
    val scope: CoroutineScope,
    val holder: JournalStateHolder,
    private val changes: List<Flow<*>>,
) : JournalTabState {
    private var isStarted = false

    /** Nothing is read before the tab is first opened. */
    fun start() {
        if (isStarted) return
        isStarted = true
        holder.start(*changes.toTypedArray())
    }

    override fun showDay(
        year: Int,
        month: Int,
        dayOfMonth: Int,
    ) = holder.showDay(LocalDate(year, month, dayOfMonth))

    override fun showEntry(record: FinanceRecord) = holder.showEntry(record)

    override fun showThisWeek() = holder.showThisWeek()

    override fun openSearch() = holder.openSearch()

    override fun leave() = holder.leave()
}
