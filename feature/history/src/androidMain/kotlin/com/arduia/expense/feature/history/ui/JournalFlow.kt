package com.arduia.expense.feature.history.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalDayUi
import com.arduia.expense.feature.history.ui.preview.JournalDetailUiState
import com.arduia.expense.feature.history.ui.preview.JournalFilterUi
import com.arduia.expense.feature.history.ui.preview.JournalLinkedTagUi
import com.arduia.expense.feature.history.ui.preview.JournalListUiState
import com.arduia.expense.feature.history.ui.preview.JournalQuickNoteUiState
import com.arduia.expense.feature.history.ui.preview.journalFilters
import com.arduia.expense.feature.history.ui.preview.previewJournalList
import com.arduia.expense.ui.design.DateRangeKind
import com.arduia.expense.ui.design.DateRangePickerSheet
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.DateZone
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.expenseCategoryLabel
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun JournalFlow(
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    days: List<JournalDayUi> = previewJournalList.days,
    filters: List<JournalFilterUi> = journalFilters,
    categoryNames: Map<String, String> = emptyMap(),
    initialSelectedRowId: String? = null,
    isLoading: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    query: String = "",
    onQueryChange: (String) -> Unit = {},
    selectedFilterId: String = "all",
    onFilterSelected: (String) -> Unit = {},
    dateRangeStart: Long? = null,
    dateRangeEnd: Long? = null,
    onDateRangeChange: (Long?, Long?) -> Unit = { _, _ -> },
    onDeleteRecord: (String) -> Unit = {},
    onUpdateNote: (String, String) -> Unit = { _, _ -> },
    onEditRecord: (String) -> Unit = {},
    onOpenLinkedEvent: (String) -> Unit = {},
    // Split/Debt-kind rows open their own feature's detail screen instead of the sheet below.
    onOpenSplit: (String) -> Unit = {},
    onOpenDebt: (String) -> Unit = {},
    onAddForDay: (year: Int, month: Int, dayOfMonth: Int) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
    repeatControl: JournalRepeatControl? = null,
    partOfSlot: (@Composable (recordId: String) -> Unit)? = null,
    today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
) {
    val colors = ProExpenseTheme.colors
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()

    // days/query/filter/date-range are hoisted to the caller (which owns the DB-backed pager) —
    // only transient sheet/dialog/detail-selection state stays local here.
    // Keyed on initialSelectedRowId so a fresh navigation intent from the caller (e.g. "See all"
    // clearing it to null) always wins over whatever this saveable slot restored from a prior
    // mount of this same call site.
    var selectedRowId by rememberSaveable(initialSelectedRowId) { mutableStateOf(initialSelectedRowId) }
    var quickNoteRow by remember { mutableStateOf<ProTransactionRowModel?>(null) }
    var quickNoteText by remember { mutableStateOf("") }
    var showActions by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDateRangeSheet by rememberSaveable { mutableStateOf(false) }
    var showRepeatsSheet by remember { mutableStateOf(false) }
    val repeatScope = rememberCoroutineScope()
    val selectedIsExpense =
        days.flatMap { it.rows }.firstOrNull { it.id == selectedRowId }?.rowKind == ProRowKind.EXPENSE
    // REQ-PRD-1 R4: the selected expense's Repeats; null while loading or when it can't repeat.
    val selectedRepeat by remember(selectedRowId, selectedIsExpense, repeatControl) {
        val id = selectedRowId
        if (id != null && selectedIsExpense && repeatControl != null) repeatControl.observe(id) else flowOf(null)
    }.collectAsState(initial = null)

    val searchActive = query.isNotBlank()
    val selectedDay = JournalWeek.selectedDay(dateRangeStart, dateRangeEnd)
    var weekStartEpochDays by rememberSaveable {
        mutableStateOf(JournalWeek.weekStart(selectedDay ?: today).toEpochDays())
    }
    val week =
        JournalWeekUi(
            weekStart = LocalDate.fromEpochDays(weekStartEpochDays),
            today = today,
            selectedDay = selectedDay,
            selectedDayLabel =
                selectedDay?.let {
                    PlatformDateFormatter.shortDateLabel(JournalWeek.utcMidnightMillis(it), DateZone.Utc, false)
                },
            onDayClick = { day ->
                val range = JournalWeek.toggle(day, selectedDay)
                onDateRangeChange(range?.first, range?.second)
            },
            onWeekShift = { weeks ->
                weekStartEpochDays =
                    JournalWeek
                        .stepWeek(LocalDate.fromEpochDays(weekStartEpochDays), weeks.coerceIn(-1, 1), today)
                        .toEpochDays()
            },
            onThisWeek = {
                weekStartEpochDays = JournalWeek.weekStart(today).toEpochDays()
                onDateRangeChange(JournalWeek.utcMidnightMillis(today), JournalWeek.utcMidnightMillis(today))
            },
            onAddForDay = { day ->
                val millis = JournalWeek.utcMidnightMillis(day)
                onDateRangeChange(millis, millis)
                onAddForDay(day.year, day.monthNumber, day.dayOfMonth)
            },
        )
    // The filter keeps UTC-midnight millis, not device-local instants — must be
    // read back with the same UTC calendar or the label/filter drift by a day off UTC.
    val dateRangeLabel =
        if (dateRangeStart != null && dateRangeEnd != null) {
            // Omitting the year is ambiguous once the range isn't entirely within the current
            // year (a past year, or one that crosses a year boundary) — show it on both ends
            // whenever that's the case so "Dec 20 – Jan 5" can't be misread as backwards.
            val currentYear = PlatformDateFormatter.yearOf(System.currentTimeMillis(), DateZone.Utc)
            val startYear = PlatformDateFormatter.yearOf(dateRangeStart, DateZone.Utc)
            val endYear = PlatformDateFormatter.yearOf(dateRangeEnd, DateZone.Utc)
            val withYear = startYear != currentYear || endYear != currentYear
            "${PlatformDateFormatter.shortDateLabel(dateRangeStart, DateZone.Utc, withYear)} – " +
                PlatformDateFormatter.shortDateLabel(dateRangeEnd, DateZone.Utc, withYear)
        } else {
            null
        }
    // Search/category/date-range filtering already happened in SQL for `days` — this state is
    // presentation only (search-active flag, chip selection, empty-state routing).
    val listState =
        JournalListUiState(
            query = query,
            selectedFilterId = selectedFilterId,
            days = days,
            filters = filters,
            searchActive = searchActive,
            isLoading = isLoading,
        )

    BackHandler(enabled = selectedRowId != null) {
        if (initialSelectedRowId != null && selectedRowId == initialSelectedRowId) {
            onTabSelected(HomeNavTab.Home)
        }
        selectedRowId = null
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper),
    ) {
        AnimatedContent(
            targetState = selectedRowId,
            transitionSpec = {
                motion.stepTransition(
                    fromIndex = if (initialState == null) 0 else 1,
                    toIndex = if (targetState == null) 0 else 1,
                    reduceMotion = reduceMotion,
                    rtl = rtl,
                )
            },
            label = "journalStep",
        ) { rowId ->
            if (rowId == null) {
                JournalListScreen(
                    state = listState,
                    onQueryChange = onQueryChange,
                    onFilterSelected = onFilterSelected,
                    onRowClick = { row ->
                        handleJournalRowClick(row, onOpenSplit, onOpenDebt) { selectedRowId = it }
                    },
                    onRowLongPress = { row ->
                        quickNoteRow = row
                        // Pre-fill with the existing note (US-HIS-4) — an empty text field would
                        // silently overwrite any note already on the record when saved.
                        quickNoteText = row.rawNote.orEmpty()
                    },
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    onAddClick = onAddClick,
                    dateRangeLabel = dateRangeLabel,
                    onDateRangeClick = { showDateRangeSheet = true },
                    onClearDateRange = { onDateRangeChange(null, null) },
                    isLoadingMore = isLoadingMore,
                    onLoadMore = onLoadMore,
                    week = week,
                )
            } else if (days.flatMap { it.rows }.none { it.id == rowId }) {
                // Records load asynchronously — a deep link straight into detail (e.g. from
                // Home) can compose before the Flow emits, and detailStateFor's "food"/blank
                // defaults would otherwise flash before the real row arrives one frame later.
                Box(modifier = Modifier.fillMaxSize().background(colors.paper))
            } else {
                val detail = detailStateFor(rowId, days, categoryNames)
                JournalDetailScreen(
                    state = detail,
                    onBack = {
                        if (initialSelectedRowId != null && rowId == initialSelectedRowId) {
                            onTabSelected(HomeNavTab.Home)
                        }
                        selectedRowId = null
                    },
                    onActions = { showActions = true },
                    onLinkedTagClick = {
                        detail.linkedTag?.eventId?.let(onOpenLinkedEvent)
                    },
                    onEdit = { onEditRecord(rowId) },
                    onDelete = { showDeleteConfirm = true },
                    partOfSlot =
                        partOfSlot?.takeIf { detail.linkedTag?.eventId != null }?.let { slot -> { slot(rowId) } },
                    repeatSlot =
                        selectedRepeat?.let { repeat ->
                            { JournalRepeatsCard(repeat = repeat, onClick = { showRepeatsSheet = true }) }
                        },
                )
            }
        }

        ProBottomSheetHost(
            visible = showRepeatsSheet && selectedRepeat != null,
            title = stringResource(R.string.journal_repeats_label),
            onClose = { showRepeatsSheet = false },
        ) {
            val repeat = selectedRepeat
            val id = selectedRowId
            if (repeat != null && id != null && repeatControl != null) {
                JournalRepeatsSheetContent(
                    repeat = repeat,
                    onSelect = { frequency -> repeatScope.launch { repeatControl.set(id, frequency) } },
                    onStop = {
                        showRepeatsSheet = false
                        repeatScope.launch { repeatControl.set(id, null) }
                    },
                )
            }
        }

        ProBottomSheetHost(
            visible = quickNoteRow != null,
            title = stringResource(R.string.journal_quick_note_title),
            onClose = { quickNoteRow = null },
        ) {
            val row = quickNoteRow
            if (row != null) {
                JournalQuickNoteSheetContent(
                    state = JournalQuickNoteUiState(row = row, note = quickNoteText),
                    onNoteChange = { quickNoteText = it },
                    onSave = {
                        onUpdateNote(row.id, quickNoteText)
                        quickNoteRow = null
                    },
                )
            }
        }

        ProBottomSheetHost(
            visible = showActions,
            title = null,
            onClose = { showActions = false },
        ) {
            JournalActionsSheetContent(
                onEdit = {
                    showActions = false
                    selectedRowId?.let(onEditRecord)
                },
                onDelete = {
                    showActions = false
                    showDeleteConfirm = true
                },
                onCancel = { showActions = false },
            )
        }

        ProAlertDialog(
            visible = showDeleteConfirm,
            icon = ProIconGlyph.Close,
            iconTint = colors.danger,
            iconBackground = colors.dangerTint,
            title = stringResource(R.string.journal_delete_title),
            body =
                buildAnnotatedString {
                    append(
                        stringResource(
                            if (selectedRepeat?.frequency != null) {
                                R.string.journal_delete_body_repeat
                            } else {
                                R.string.journal_delete_body
                            },
                        ),
                    )
                },
            confirmLabel = stringResource(R.string.journal_delete_action),
            onConfirm = {
                showDeleteConfirm = false
                selectedRowId?.let(onDeleteRecord)
                selectedRowId = null
            },
            dismissLabel = stringResource(R.string.journal_action_cancel),
            onDismiss = { showDeleteConfirm = false },
            confirmVariant = ProButtonVariant.Danger,
        )

        DateRangePickerSheet(
            visible = showDateRangeSheet,
            title = stringResource(R.string.journal_date_range_title),
            initial = journalSpan(dateRangeStart, dateRangeEnd),
            kind = DateRangeKind.History,
            onUse = {
                onDateRangeChange(JournalWeek.utcMidnightMillis(it.start), JournalWeek.utcMidnightMillis(it.end))
            },
            onClear = { onDateRangeChange(null, null) },
            onDismiss = { showDateRangeSheet = false },
        )
    }
}

private fun journalSpan(
    startMillis: Long?,
    endMillis: Long?,
): DateSpan? =
    if (startMillis != null && endMillis != null) {
        DateSpan(JournalWeek.dateOfUtcMillis(startMillis), JournalWeek.dateOfUtcMillis(endMillis))
    } else {
        null
    }

private fun handleJournalRowClick(
    row: ProTransactionRowModel,
    onOpenSplit: (String) -> Unit,
    onOpenDebt: (String) -> Unit,
    onSelectRow: (String) -> Unit,
) {
    when (row.rowKind) {
        ProRowKind.SPLIT -> row.linkedId?.let(onOpenSplit) ?: onSelectRow(row.id)
        ProRowKind.DEBT_LENT, ProRowKind.DEBT_OWED -> row.linkedId?.let(onOpenDebt) ?: onSelectRow(row.id)
        ProRowKind.EXPENSE, ProRowKind.INCOME -> onSelectRow(row.id)
    }
}

internal fun detailStateFor(
    rowId: String,
    days: List<JournalDayUi>,
    categoryNames: Map<String, String>,
): JournalDetailUiState {
    val row = days.flatMap { it.rows }.firstOrNull { it.id == rowId }
    val categoryId = row?.categoryId ?: "food"
    return JournalDetailUiState(
        id = rowId,
        categoryId = categoryId,
        // Real category name for custom categories (US-HIS-5) — the raw id (e.g. a generated
        // "coffee-<timestamp>" slug) is not a label.
        categoryLabel = (categoryNames[categoryId] ?: expenseCategoryLabel(categoryId)).uppercase(),
        amountLabel = row?.amount.orEmpty(),
        dateTimeLabel = row?.detailDateTimeLabel.orEmpty(),
        note = row?.note.orEmpty(),
        linkedTag =
            row?.tag?.let { title ->
                JournalLinkedTagUi(title = title, meta = row.tagSubtitle.orEmpty(), eventId = row.linkedEventId)
            },
        isExpense = row?.rowKind == ProRowKind.EXPENSE,
    )
}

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
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}
