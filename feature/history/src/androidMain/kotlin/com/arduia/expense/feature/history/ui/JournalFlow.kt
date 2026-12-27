package com.arduia.expense.feature.history.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalDetailUiState
import com.arduia.expense.feature.history.ui.preview.JournalLinkedTagUi
import com.arduia.expense.feature.history.ui.preview.JournalQuickNoteUiState
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.ui.design.DateRangeKind
import com.arduia.expense.ui.design.DateRangePickerSheet
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.expenseCategoryLabel
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import kotlinx.datetime.LocalDate

/** What the Journal asks of whoever holds its state and the app's navigation. */
class JournalFlowActions(
    val onDay: (LocalDate) -> Unit = {},
    val onToggleWeek: () -> Unit = {},
    val onWeekShift: (Int) -> Unit = {},
    val onThisWeek: () -> Unit = {},
    val onGoToLatest: () -> Unit = {},
    val onStepBack: () -> Unit = {},
    val onRange: (DateSpan) -> Unit = {},
    val onFilter: (JournalFilter) -> Unit = {},
    val countWith: suspend (JournalFilter) -> Int? = { null },
    val onAddForDay: (LocalDate) -> Unit = {},
    /** A held day: choose it, then add an entry on it. */
    val onHoldDay: (LocalDate) -> Unit = {},
    val onOpenSearch: () -> Unit = {},
    val search: JournalSearchActions = JournalSearchActions(),
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onUpdateNote: (String, String) -> Unit = { _, _ -> },
    val onEdit: (String) -> Unit = {},
    val onLogAgain: (String) -> Unit = {},
    /** Deletes from a list row, with Undo. */
    val onSwipeDelete: (ProTransactionRowModel) -> Unit = {},
    /** From the entry's own screen, which has already asked; reports whether it worked. */
    val onDelete: (String, (Boolean) -> Unit) -> Unit = { _, onResult -> onResult(true) },
    val onSaveNote: (String, String, (Boolean) -> Unit) -> Unit = { _, _, onResult -> onResult(true) },
    val onOpenLinkedEvent: (String) -> Unit = {},
    // Split/Loan-kind rows open their own feature's detail screen instead of the entry screen.
    val onOpenSplit: (String) -> Unit = {},
    val onOpenLoan: (String) -> Unit = {},
)

private sealed interface JournalStep {
    val depth: Int

    data object List : JournalStep {
        override val depth = 0
    }

    data object Search : JournalStep {
        override val depth = 1
    }

    data class Detail(
        val rowId: String,
    ) : JournalStep {
        override val depth = 2
    }
}

private data class LoadedRow(
    val id: String,
    val row: ProTransactionRowModel?,
)

/**
 * The Journal tab: its week, search over it, and one entry. Its data lives with the caller; only the
 * opened entry and open sheets stay here.
 *
 * [rowFor] reads an entry the shown lists do not hold — opened from Home, or moved to another date —
 * and is asked again whenever [revision] changes.
 */
@Composable
fun JournalFlow(
    ui: JournalFlowUi,
    actions: JournalFlowActions,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    categoryNames: Map<String, String> = emptyMap(),
    initialSelectedRowId: String? = null,
    rowFor: suspend (String) -> ProTransactionRowModel? = { null },
    revision: Any? = null,
    repeatControl: JournalRepeatControl? = null,
    partOfSlot: (@Composable (recordId: String) -> Unit)? = null,
    isNoteLocked: (recordId: String) -> Boolean = { false },
) {
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val focusManager = LocalFocusManager.current
    val listScroll = rememberLazyListState()
    val searchScroll = rememberLazyListState()
    // Keyed on initialSelectedRowId so a fresh navigation intent from the caller (e.g. "See all"
    // clearing it to null) always wins over whatever this saveable slot restored from a prior
    // mount of this same call site.
    var selectedRowId by rememberSaveable(initialSelectedRowId) { mutableStateOf(initialSelectedRowId) }
    var quickNoteRow by remember { mutableStateOf<ProTransactionRowModel?>(null) }
    var showDates by rememberSaveable { mutableStateOf(false) }
    var showFilter by rememberSaveable { mutableStateOf(false) }

    fun closeDetail() {
        if (initialSelectedRowId != null && selectedRowId == initialSelectedRowId) onTabSelected(HomeNavTab.Home)
        selectedRowId = null
    }

    BackHandler(enabled = selectedRowId != null || ui.search != null || ui.canStepBack) {
        when {
            selectedRowId != null -> closeDetail()
            ui.search != null -> actions.search.onCancel()
            else -> actions.onStepBack()
        }
    }

    val rowActions =
        JournalRowActions(
            onOpen = { row ->
                focusManager.clearFocus()
                // Opening a result is what makes a search worth remembering.
                if (ui.search != null) actions.search.onSubmit()
                openRow(row, actions) { selectedRowId = it }
            },
            onQuickNote = { quickNoteRow = it },
            onLogAgain = actions.onLogAgain,
            onEdit = actions.onEdit,
            onDelete = actions.onSwipeDelete,
        )
    val step =
        when {
            selectedRowId != null -> JournalStep.Detail(selectedRowId.orEmpty())
            ui.search != null -> JournalStep.Search
            else -> JournalStep.List
        }

    Box(modifier = modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                motion.stepTransition(
                    fromIndex = initialState.depth,
                    toIndex = targetState.depth,
                    reduceMotion = reduceMotion,
                    rtl = rtl,
                )
            },
            label = "journalStep",
        ) { shown ->
            when (shown) {
                JournalStep.List ->
                    JournalListScreen(
                        state = ui.list,
                        actions =
                            listActions(
                                actions,
                                ui,
                                onAddClick,
                                onDates = { showDates = true },
                                onFilter = { showFilter = true },
                            ),
                        rowActions = rowActions,
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        onAddClick = onAddClick,
                        listState = listScroll,
                    )
                JournalStep.Search ->
                    JournalSearchScreen(
                        // Closing search clears it at once; the page keeps what it showed while it leaves.
                        state = rememberLast(ui.search) ?: JournalSearchUi(),
                        actions = actions.search,
                        rowActions = rowActions,
                        listState = searchScroll,
                    )
                is JournalStep.Detail ->
                    JournalEntryStep(
                        rowId = shown.rowId,
                        ui = ui,
                        rowFor = rowFor,
                        revision = revision,
                        categoryNames = categoryNames,
                        actions = actions,
                        onBack = ::closeDetail,
                        // Deleting ends here too; whichever comes first closes the page, once.
                        onGone = { if (selectedRowId == shown.rowId) closeDetail() },
                        repeatControl = repeatControl,
                        partOfSlot = partOfSlot,
                        noteEditable = !isNoteLocked(shown.rowId),
                    )
            }
        }
        JournalSheets(
            ui = ui,
            actions = actions,
            quickNoteRow = quickNoteRow,
            onQuickNoteClose = { quickNoteRow = null },
            showDates = showDates,
            onDatesClose = { showDates = false },
            showFilter = showFilter,
            onFilterClose = { showFilter = false },
        )
        ReloadFailedToast(
            failed = ui.reloadFailed,
            onRetry = {
                actions.onMessageShown()
                actions.onRetry()
            },
            onDismiss = actions.onMessageShown,
        )
    }
}

/** The list stays; a failed second read is told by a toast with Try again. */
@Composable
private fun ReloadFailedToast(
    failed: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val currentOnRetry by rememberUpdatedState(onRetry)
    val text = stringResource(R.string.journal_error_title)
    val tryAgain = stringResource(R.string.journal_try_again)
    val toast =
        remember(failed) {
            val action = ProToastAction(tryAgain) { currentOnRetry() }
            if (failed) ProToastData(ProToastKind.Problem, text, action = action) else null
        }
    ProToastHost(toast = toast, onDismiss = onDismiss)
}

private fun listActions(
    actions: JournalFlowActions,
    ui: JournalFlowUi,
    onAddClick: () -> Unit,
    onDates: () -> Unit,
    onFilter: () -> Unit,
) = JournalListActions(
    onSearch = actions.onOpenSearch,
    onDates = onDates,
    onFilter = onFilter,
    onCategory = { id -> actions.onFilter(if (id == null) JournalFilter() else ui.list.filter.toggleOnly(id)) },
    onClearFilter = { actions.onFilter(JournalFilter()) },
    onClearRange = actions.onStepBack,
    onDay = actions.onDay,
    onToggleWeek = actions.onToggleWeek,
    onWeekShift = actions.onWeekShift,
    onThisWeek = actions.onThisWeek,
    onGoToLatest = actions.onGoToLatest,
    onAddForDay = actions.onAddForDay,
    onHoldDay = actions.onHoldDay,
    onAdd = onAddClick,
    onRetry = actions.onRetry,
    onLoadMore = actions.onLoadMore,
)

@Composable
private fun JournalEntryStep(
    rowId: String,
    ui: JournalFlowUi,
    rowFor: suspend (String) -> ProTransactionRowModel?,
    revision: Any?,
    categoryNames: Map<String, String>,
    actions: JournalFlowActions,
    onBack: () -> Unit,
    onGone: () -> Unit,
    repeatControl: JournalRepeatControl?,
    partOfSlot: (@Composable (recordId: String) -> Unit)?,
    noteEditable: Boolean,
) {
    val listed =
        remember(ui.list.days, ui.search?.results, rowId) {
            (
                ui.list.days +
                    ui.search
                        ?.results
                        ?.days
                        .orEmpty()
            ).firstNotNullOfOrNull { day -> day.rows.firstOrNull { it.id == rowId } }
        }
    val loaded by produceState<LoadedRow?>(null, rowId, revision, rowFor) { value = LoadedRow(rowId, rowFor(rowId)) }
    val isGone = listed == null && loaded?.id == rowId && loaded?.row == null
    LaunchedEffect(isGone) { if (isGone) onGone() }
    val row = rememberLast(listed ?: loaded?.row)
    if (row == null) {
        RecordDetailLoading(onBack = onBack)
        return
    }
    val detail = detailStateFor(row, categoryNames)
    RecordDetailFlow(
        state = detail,
        actions =
            RecordDetailActions(
                onBack = onBack,
                onEdit = { actions.onEdit(rowId) },
                onLogAgain = { actions.onLogAgain(rowId) },
                onSaveNote = { note, onResult -> actions.onSaveNote(rowId, note, onResult) },
                onDelete = { onResult -> actions.onDelete(rowId, onResult) },
                onLinkedTag = {
                    detail.linkedTag?.eventId?.let(actions.onOpenLinkedEvent)
                    detail.linkedTag?.loanId?.let(actions.onOpenLoan)
                },
            ),
        noteEditable = noteEditable,
        repeatControl = repeatControl,
        partOfSlot = partOfSlot?.takeIf { detail.linkedTag?.eventId != null }?.let { slot -> { slot(rowId) } },
        backContentDescription = stringResource(R.string.journal_detail_back),
    )
}

@Composable
private fun JournalSheets(
    ui: JournalFlowUi,
    actions: JournalFlowActions,
    quickNoteRow: ProTransactionRowModel?,
    onQuickNoteClose: () -> Unit,
    showDates: Boolean,
    onDatesClose: () -> Unit,
    showFilter: Boolean,
    onFilterClose: () -> Unit,
) {
    // Pre-filled with the note already there (US-HIS-4), so saving can't silently drop it.
    var note by remember(quickNoteRow?.id) { mutableStateOf(quickNoteRow?.rawNote.orEmpty()) }
    ProBottomSheetHost(
        visible = quickNoteRow != null,
        title = stringResource(R.string.journal_quick_note_title),
        onClose = onQuickNoteClose,
    ) {
        if (quickNoteRow != null) {
            JournalQuickNoteSheetContent(
                state = JournalQuickNoteUiState(row = quickNoteRow, note = note),
                onNoteChange = { note = it },
                onSave = {
                    actions.onUpdateNote(quickNoteRow.id, note)
                    onQuickNoteClose()
                },
            )
        }
    }
    JournalFilterSheet(ui = ui, actions = actions, visible = showFilter, onClose = onFilterClose)
    DateRangePickerSheet(
        visible = showDates,
        title = stringResource(R.string.journal_date_range_title),
        initial = ui.range,
        kind = DateRangeKind.History,
        onUse = actions.onRange,
        onClear = actions.onStepBack,
        onDismiss = onDatesClose,
    )
}

@Composable
private fun JournalFilterSheet(
    ui: JournalFlowUi,
    actions: JournalFlowActions,
    visible: Boolean,
    onClose: () -> Unit,
) {
    // Nothing changes on the page until the button is pressed.
    var draft by remember(visible) { mutableStateOf(ui.list.filter) }
    // The last count stays until the next is known, so the button never blinks.
    var count by remember(visible) { mutableStateOf<Int?>(null) }
    LaunchedEffect(visible, draft) { if (visible) count = actions.countWith(draft) }
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(R.string.journal_filter_open),
        onClose = onClose,
        allowTall = true,
        headerAction = {
            if (draft.isActive) {
                ProTextAction(
                    text = stringResource(R.string.journal_date_range_clear),
                    onClick = { draft = JournalFilter() },
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = ProExpenseTheme.colors.primaryText,
                )
            }
        },
    ) {
        JournalFilterSheetContent(
            filter = draft,
            categories = ui.list.categories,
            currencies = ui.currencies,
            matchCount = count,
            inWeek = ui.list.range == null,
            onFilterChange = { draft = it },
            onShow = {
                val ignored = draft.kind?.ignoresCategories == true
                actions.onFilter(if (ignored) draft.copy(categoryIds = emptySet()) else draft)
                onClose()
            },
        )
    }
}

private fun openRow(
    row: ProTransactionRowModel,
    actions: JournalFlowActions,
    onSelectRow: (String) -> Unit,
) {
    when (row.rowKind) {
        ProRowKind.SPLIT -> row.linkedId?.let(actions.onOpenSplit) ?: onSelectRow(row.id)
        ProRowKind.LOAN_LENT, ProRowKind.LOAN_OWED -> row.linkedId?.let(actions.onOpenLoan) ?: onSelectRow(row.id)
        ProRowKind.EXPENSE, ProRowKind.INCOME -> onSelectRow(row.id)
    }
}

internal fun detailStateFor(
    row: ProTransactionRowModel,
    categoryNames: Map<String, String>,
) = JournalDetailUiState(
    id = row.id,
    categoryId = row.categoryId,
    // Real category name for custom categories (US-HIS-5) — the raw id (e.g. a generated
    // "coffee-<timestamp>" slug) is not a label.
    categoryLabel = categoryNames[row.categoryId] ?: expenseCategoryLabel(row.categoryId),
    amountLabel = row.amount,
    dateTimeLabel = row.detailDateTimeLabel.orEmpty(),
    // Never the list's title, which falls back to the category (REQ-HIS-3 R2).
    note = row.rawNote.orEmpty(),
    linkedTag =
        row.tag?.let { title ->
            JournalLinkedTagUi(title, row.tagSubtitle.orEmpty(), row.linkedEventId, row.linkedLoanId)
        },
    isExpense = row.rowKind == ProRowKind.EXPENSE,
    isIncome = row.rowKind == ProRowKind.INCOME,
    homeAmountLabel = row.homeAmountLabel,
    rateLabel = row.rateLabel,
    taxLabel = row.taxLabel,
)

@Preview(
    name = "Journal flow — list",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalFlowPreview() {
    ProExpenseTheme {
        JournalFlow(
            ui = JournalFlowUi(list = previewJournalWeek),
            actions = JournalFlowActions(),
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}
